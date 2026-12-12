package com.docucare.app.ui;

import android.app.TimePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;

import com.docucare.app.R;
import com.docucare.app.controller.LoginController;
import com.docucare.app.controller.ReminderController;
import com.docucare.app.data.PrefsManager;
import com.docucare.app.notify.NotificationService;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Settings = the SharedPreferences showcase.
 * Every control reads its value from PrefsManager when the screen opens
 * and writes it back the moment the user changes it.
 */
public class SettingsActivity extends BaseActivity {

    private static final Logger LOG = Logger.getLogger(SettingsActivity.class.getName());

    private PrefsManager prefs;
    private Button btnReminderTime;
    private int[] windowValues;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        prefs = new PrefsManager(this);
        windowValues = getResources().getIntArray(R.array.window_values);

        setupProfileSection(savedInstanceState);
        setupSecuritySection();
        setupReminderSection();
        setupAppearanceSection();
    }

    // ---------------- Profile ----------------
    private void setupProfileSection(Bundle savedInstanceState) {
        TextInputEditText etName = findViewById(R.id.etName);
        if (savedInstanceState == null) etName.setText(prefs.getUserName());
        findViewById(R.id.btnSaveName).setOnClickListener(v -> {
            String name = etName.getText() == null ? "" : etName.getText().toString().trim();
            if (name.isEmpty()) return;
            prefs.setUserName(name);
            toast(getString(R.string.name_saved));
        });
    }

    // ---------------- Security ----------------
    private void setupSecuritySection() {
        findViewById(R.id.btnChangePin).setOnClickListener(v -> showChangePinDialog());

        MaterialSwitch swAutoLock = findViewById(R.id.swAutoLock);
        swAutoLock.setChecked(prefs.isAutoLock());
        swAutoLock.setOnCheckedChangeListener((b, on) -> prefs.setAutoLock(on));
    }

    // ---------------- Reminders ----------------
    private void setupReminderSection() {
        setupSoonWindowSpinner();
        setupReminderTimeButton();
        setupReminderButtons();
    }

    private void setupSoonWindowSpinner() {
        Spinner spWindow = findViewById(R.id.spWindow);
        spWindow.setSelection(indexOf(windowValues, prefs.getSoonWindow()), false);
        spWindow.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                prefs.setSoonWindow(windowValues[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private void setupReminderTimeButton() {
        btnReminderTime = findViewById(R.id.btnReminderTime);
        showReminderTime();
        btnReminderTime.setOnClickListener(v -> new TimePickerDialog(this, (view, hour, minute) -> {
            prefs.setReminderTime(hour, minute);
            NotificationService.schedule(this); // replace the daily alarm with the new time
            showReminderTime();
        }, prefs.getReminderHour(), prefs.getReminderMinute(), false).show());
    }

    private void setupReminderButtons() {
        findViewById(R.id.btnCheckNow).setOnClickListener(v -> {
            if (!NotificationService.canNotify(this)) {
                openNotificationSettings();
                return;
            }
            int sent = new ReminderController(this).checkReminders();
            toast(getString(R.string.reminders_checked, sent));
        });

        findViewById(R.id.btnTestNotification).setOnClickListener(v -> {
            if (!NotificationService.sendTest(this)) openNotificationSettings();
        });
    }

    // ---------------- Appearance ----------------
    private void setupAppearanceSection() {
        MaterialSwitch swDark = findViewById(R.id.swDark);
        swDark.setChecked(prefs.isDarkMode());
        swDark.setOnCheckedChangeListener((b, on) -> {
            prefs.setDarkMode(on);
            // Changing the theme RECREATES every open Activity (watch Logcat: onDestroy -> onCreate)
            AppCompatDelegate.setDefaultNightMode(on
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : AppCompatDelegate.MODE_NIGHT_NO);
        });
    }

    private void showReminderTime() {
        int h = prefs.getReminderHour();
        int m = prefs.getReminderMinute();
        String amPm = h < 12 ? "AM" : "PM";
        int h12 = h % 12 == 0 ? 12 : h % 12;
        btnReminderTime.setText(String.format(Locale.getDefault(), "%d:%02d %s", h12, m, amPm));
    }

    private void showChangePinDialog() {
        View form = getLayoutInflater().inflate(R.layout.dialog_change_pin, null);
        TextInputEditText etOld = form.findViewById(R.id.etOldPin);
        TextInputEditText etNew = form.findViewById(R.id.etNewPin);

        new AlertDialog.Builder(this)
                .setTitle(R.string.change_pin)
                .setView(form)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save_short, (d, w) -> {
                    String oldPin = etOld.getText() == null ? "" : etOld.getText().toString();
                    String newPin = etNew.getText() == null ? "" : etNew.getText().toString();
                    boolean ok = new LoginController(this).changePin(oldPin, newPin);
                    toast(getString(ok ? R.string.pin_changed : R.string.pin_change_failed));
                })
                .show();
    }

    /** Implicit intent into the phone's own Settings app. */
    private void openNotificationSettings() {
        toast("Please allow notifications for DocuCare");
        Intent i;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(android.net.Uri.fromParts("package", getPackageName(), null));
        }
        try {
            startActivity(i);
        } catch (ActivityNotFoundException e) {
            LOG.log(Level.WARNING, "No settings screen found for notifications", e);
            toast(getString(R.string.no_app_found));
        }
    }

    private static int indexOf(int[] arr, int value) {
        for (int i = 0; i < arr.length; i++) if (arr[i] == value) return i;
        return 1;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}