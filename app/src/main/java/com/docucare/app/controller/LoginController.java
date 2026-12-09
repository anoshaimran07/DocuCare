package com.docucare.app.controller;

import android.content.Context;

import com.docucare.app.data.PrefsManager;
import com.docucare.app.model.User;

/**
 * CONTROL class for LoginScreen (FR1).
 * The failed-attempt counter is stored in SharedPreferences, so closing and
 * re-opening the app does NOT reset it (otherwise the lock would be useless).
 */
public class LoginController {

    public enum Result { SUCCESS, WRONG, LOCKED }

    public static final int MAX_ATTEMPTS = 3;
    private static final long LOCK_MS = 30_000; // 30 seconds
    /** A valid PIN is exactly four digits. */
    public static final String PIN_PATTERN = "\\d{4}";

    private final PrefsManager prefs;
    private final User user;

    public LoginController(Context context) {
        prefs = new PrefsManager(context);
        user = new User(prefs);
    }

    public boolean isFirstTime() {
        return !prefs.hasPin();
    }

    public void createAccount(String name, String pin) {
        prefs.setUserName(name);
        prefs.savePin(pin);
        prefs.setFailedAttempts(0);
        Session.unlocked = true;
    }

    public Result login(String pin) {
        if (isLocked()) return Result.LOCKED;

        if (user.verifyPin(pin)) {
            prefs.setFailedAttempts(0);
            Session.unlocked = true;
            return Result.SUCCESS;
        }

        int failed = prefs.getFailedAttempts() + 1;
        prefs.setFailedAttempts(failed);
        if (failed >= MAX_ATTEMPTS) {
            lockApp();
            return Result.LOCKED;
        }
        return Result.WRONG;
    }

    /** FR1: after 3 wrong PINs nobody can try again for 30 seconds. */
    public void lockApp() {
        prefs.setLockUntil(System.currentTimeMillis() + LOCK_MS);
        prefs.setFailedAttempts(0);
    }

    public boolean isLocked() {
        return System.currentTimeMillis() < prefs.getLockUntil();
    }

    public long lockMillisLeft() {
        return Math.max(0, prefs.getLockUntil() - System.currentTimeMillis());
    }

    public int attemptsLeft() {
        return MAX_ATTEMPTS - prefs.getFailedAttempts();
    }

    public boolean changePin(String oldPin, String newPin) {
        if (!user.verifyPin(oldPin) || newPin == null || !newPin.matches(PIN_PATTERN)) {
            return false;
        }
        prefs.savePin(newPin);
        return true;
    }

    public String getUserName() {
        return user.getName();
    }
}
