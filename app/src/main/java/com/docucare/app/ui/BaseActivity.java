package com.docucare.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.docucare.app.controller.Session;
import com.docucare.app.data.PrefsManager;

/**
 * Every DocuCare screen extends this class. It does two jobs:
 *
 * 1) ACTIVITY LIFECYCLE LOGGING
 *    Each callback prints to Logcat with tag "Lifecycle". Open Logcat, filter
 *    by "Lifecycle", rotate the phone or press Home and watch the order:
 *    onCreate -> onStart -> onResume -> onPause -> onStop -> onDestroy.
 *
 * 2) AUTO-LOCK (FR1 / NFR1) built on the lifecycle
 *    onStart  = an Activity became visible  -> count + 1
 *    onStop   = an Activity is hidden       -> count - 1
 *    When the count reaches 0 the whole app is in the background, so we note the time.
 *    When it comes back after more than 30 s, we show the PIN screen again.
 */
public abstract class BaseActivity extends AppCompatActivity {

    private static final String TAG = "Lifecycle";

    /** LoginActivity returns false. Every other screen is protected. */
    protected boolean requiresPin() {
        return true;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, name() + " onCreate  (restoring state: " + (savedInstanceState != null) + ")");
        if (getSupportActionBar() != null && requiresPin() && !(this instanceof MainActivity)) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true); // ← back arrow
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        Log.d(TAG, name() + " onStart");

        if (Session.startedActivities == 0 && requiresPin()) {
            boolean timedOut = new PrefsManager(this).isAutoLock()
                    && Session.backgroundSince > 0
                    && System.currentTimeMillis() - Session.backgroundSince > Session.AUTO_LOCK_MS;
            if (timedOut) Session.unlocked = false;

            if (!Session.unlocked) {
                Intent lock = new Intent(this, LoginActivity.class);
                lock.putExtra(LoginActivity.EXTRA_UNLOCK_ONLY, true);
                startActivity(lock);
            }
        }
        Session.startedActivities++;
    }

    @Override
    protected void onResume() {
        super.onResume();
        Log.d(TAG, name() + " onResume");
    }

    @Override
    protected void onPause() {
        super.onPause();
        Log.d(TAG, name() + " onPause");
    }

    @Override
    protected void onStop() {
        super.onStop();
        Log.d(TAG, name() + " onStop");
        Session.startedActivities--;
        if (Session.startedActivities <= 0) {
            Session.startedActivities = 0;
            Session.backgroundSince = System.currentTimeMillis();
        }
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d(TAG, name() + " onRestart");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Log.d(TAG, name() + " onDestroy");
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        Log.d(TAG, name() + " onSaveInstanceState");
    }

    /** Back arrow in the action bar simply closes this screen. */
    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }

    private String name() {
        return getClass().getSimpleName();
    }
}
