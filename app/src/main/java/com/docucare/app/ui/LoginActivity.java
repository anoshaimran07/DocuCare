package com.docucare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;

import com.docucare.app.R;
import com.docucare.app.controller.LoginController;
import com.docucare.app.controller.Session;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * BOUNDARY "LoginScreen" (FR1).
 *
 * Three modes:
 *   SETUP_ENTER   first launch: type name + new PIN
 *   SETUP_CONFIRM type the PIN again
 *   LOGIN         normal: type PIN (3 wrong = locked for 30 s)
 *
 * Lifecycle lessons in this class:
 *   - onSaveInstanceState keeps the mode and typed digits when the screen rotates
 *   - the lock countdown timer starts in onResume and is cancelled in onPause
 */
public class LoginActivity extends BaseActivity {

    /** true = opened by auto-lock; just close after unlocking instead of opening the list. */
    public static final String EXTRA_UNLOCK_ONLY = "unlock_only";

    private static final int PIN_LENGTH = 4;
    private static final int MODE_SETUP_ENTER = 0;
    private static final int MODE_SETUP_CONFIRM = 1;
    private static final int MODE_LOGIN = 2;

    private static final String STATE_MODE = "mode";
    private static final String STATE_ENTERED = "entered";
    private static final String STATE_FIRST_PIN = "first_pin";
    /** Milliseconds in one second (countdown tick + seconds conversion). */
    private static final long MS_PER_SECOND = 1000L;

    private LoginController controller;
    private boolean unlockOnly;

    private int mode;
    private final StringBuilder entered = new StringBuilder();
    private String firstPin = "";

    private TextView tvPrompt, tvDots, tvMessage;
    private TextInputLayout tilName;
    private TextInputEditText etName;
    private GridLayout keypad;
    private CountDownTimer lockTimer;

    @Override
    protected boolean requiresPin() {
        return false; // this IS the PIN screen
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        controller = new LoginController(this);
        unlockOnly = getIntent().getBooleanExtra(EXTRA_UNLOCK_ONLY, false);

        if (unlockOnly && Session.unlocked) { // already unlocked by another copy of this screen
            finish();
            return;
        }

        tvPrompt = findViewById(R.id.tvPrompt);
        tvDots = findViewById(R.id.tvDots);
        tvMessage = findViewById(R.id.tvMessage);
        tilName = findViewById(R.id.tilName);
        etName = findViewById(R.id.etName);
        keypad = findViewById(R.id.keypad);

        setupKeypad();

        // Restore after rotation, otherwise decide the starting mode
        if (savedInstanceState != null) {
            mode = savedInstanceState.getInt(STATE_MODE);
            entered.append(savedInstanceState.getString(STATE_ENTERED, ""));
            firstPin = savedInstanceState.getString(STATE_FIRST_PIN, "");
        } else {
            mode = controller.isFirstTime() ? MODE_SETUP_ENTER : MODE_LOGIN;
        }
        updateUi();

        // Back on the lock screen must NOT reveal the app behind it -> close the app
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finishAffinity();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_MODE, mode);
        outState.putString(STATE_ENTERED, entered.toString());
        outState.putString(STATE_FIRST_PIN, firstPin);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mode == MODE_LOGIN && controller.isLocked()) startLockCountdown();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (lockTimer != null) lockTimer.cancel(); // don't run a timer for a hidden screen
    }

    // ------------------------------------------------------------------

    private void setupKeypad() {
        int[] digitIds = {R.id.key0, R.id.key1, R.id.key2, R.id.key3, R.id.key4,
                R.id.key5, R.id.key6, R.id.key7, R.id.key8, R.id.key9};
        for (int id : digitIds) {
            Button b = findViewById(id);
            b.setOnClickListener(v -> enterPin(((Button) v).getText().toString()));
        }
        findViewById(R.id.keyDelete).setOnClickListener(v -> {
            if (entered.length() > 0) entered.deleteCharAt(entered.length() - 1);
            updateDots();
        });
        findViewById(R.id.keyClear).setOnClickListener(v -> {
            entered.setLength(0);
            updateDots();
        });
    }

    /** enterPin(pin) from the class diagram — called for each key press. */
    private void enterPin(String digit) {
        if (entered.length() >= PIN_LENGTH) return;
        entered.append(digit);
        updateDots();
        if (entered.length() == PIN_LENGTH) submit(entered.toString());
    }

    private void submit(String pin) {
        entered.setLength(0);
        switch (mode) {
            case MODE_SETUP_ENTER:
                String name = etName.getText() == null ? "" : etName.getText().toString().trim();
                if (name.isEmpty()) {
                    tilName.setError(getString(R.string.name_required));
                    break;
                }
                tilName.setError(null);
                firstPin = pin;
                mode = MODE_SETUP_CONFIRM;
                showMessage("");
                break;

            case MODE_SETUP_CONFIRM:
                if (pin.equals(firstPin)) {
                    controller.createAccount(etName.getText().toString().trim(), pin);
                    onUnlocked();
                    return;
                }
                firstPin = "";
                mode = MODE_SETUP_ENTER;
                showMessage(getString(R.string.pin_mismatch));
                break;

            case MODE_LOGIN:
                LoginController.Result result = controller.login(pin);
                if (result == LoginController.Result.SUCCESS) {
                    onUnlocked();
                    return;
                } else if (result == LoginController.Result.WRONG) {
                    showMessage(getString(R.string.pin_wrong, controller.attemptsLeft()));
                    tvDots.animate().translationX(20).setDuration(50)
                            .withEndAction(() -> tvDots.animate().translationX(0).setDuration(50));
                } else {
                    startLockCountdown();
                }
                break;
        }
        updateUi();
    }

    private void onUnlocked() {
        if (!unlockOnly) {
            // Explicit Intent: go to the document list
            startActivity(new Intent(this, MainActivity.class));
        }
        finish();
    }

    private void startLockCountdown() {
        setKeypadEnabled(false);
        if (lockTimer != null) lockTimer.cancel();
        lockTimer = new CountDownTimer(controller.lockMillisLeft(), MS_PER_SECOND) {
            @Override
            public void onTick(long millisLeft) {
                showMessage(getString(R.string.pin_locked, (int) (millisLeft / MS_PER_SECOND) + 1));
            }

            @Override
            public void onFinish() {
                showMessage("");
                setKeypadEnabled(true);
            }
        }.start();
    }

    private void setKeypadEnabled(boolean enabled) {
        for (int i = 0; i < keypad.getChildCount(); i++) {
            keypad.getChildAt(i).setEnabled(enabled);
        }
    }

    private void updateUi() {
        boolean setup = mode != MODE_LOGIN;
        tilName.setVisibility(mode == MODE_SETUP_ENTER ? View.VISIBLE : View.GONE);
        if (mode == MODE_SETUP_ENTER) tvPrompt.setText(R.string.pin_create);
        else if (mode == MODE_SETUP_CONFIRM) tvPrompt.setText(R.string.pin_confirm);
        else tvPrompt.setText(getString(R.string.greeting, controller.getUserName())
                + "\n" + getString(R.string.pin_enter));
        tvPrompt.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
        if (!setup && !controller.isLocked()) setKeypadEnabled(true);
        updateDots();
    }

    private void updateDots() {
        StringBuilder dots = new StringBuilder();
        for (int i = 0; i < PIN_LENGTH; i++) dots.append(i < entered.length() ? "●" : "○");
        tvDots.setText(dots.toString());
    }

    /** showMessage(msg) from the class diagram. */
    private void showMessage(String msg) {
        tvMessage.setText(msg);
    }
}
