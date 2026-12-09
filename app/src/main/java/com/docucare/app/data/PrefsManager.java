package com.docucare.app.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Everything DocuCare keeps in SHARED PREFERENCES.
 *
 * SharedPreferences = a small key/value file (like a HashMap saved on disk).
 * Perfect for settings and small values. NOT for lists of documents — that is
 * what the SQLite database is for.
 *
 * Stored here:
 *  - user name, PIN hash + salt (FR1, NFR1)
 *  - failed attempt counter and lock time (FR1: lock after 3 wrong attempts)
 *  - settings: auto-lock, "expiring soon" window, reminder time, dark mode
 *  - an unsaved draft of the Add Document form (lifecycle: survives app being killed)
 */
public class PrefsManager {

    private static final String FILE_NAME = "docucare_prefs";

    private static final String KEY_NAME = "user_name";
    private static final String KEY_PIN_HASH = "pin_hash";
    private static final String KEY_PIN_SALT = "pin_salt";
    private static final String KEY_FAILED = "failed_attempts";
    private static final String KEY_LOCK_UNTIL = "lock_until";
    private static final String KEY_AUTO_LOCK = "auto_lock";
    private static final String KEY_SOON_WINDOW = "soon_window";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MIN = "reminder_minute";
    private static final String KEY_DARK = "dark_mode";

    /** Default "expiring soon" window shown before the user changes it. */
    public static final int DEFAULT_SOON_WINDOW_DAYS = 30;
    /** Default hour (24h clock) for the daily reminder check. */
    public static final int DEFAULT_REMINDER_HOUR = 9;

    // Draft keys
    private static final String D_EXISTS = "draft_exists";
    private static final String D_TYPE = "draft_type";
    private static final String D_TITLE = "draft_title";
    private static final String D_LAST4 = "draft_last4";
    private static final String D_PRODUCT = "draft_product";
    private static final String D_SHOP = "draft_shop";
    private static final String D_ISSUE = "draft_issue";
    private static final String D_EXPIRY = "draft_expiry";
    private static final String D_REMINDER = "draft_reminder";
    private static final String D_NOTES = "draft_notes";
    private static final String D_FILE = "draft_file";

    private final SharedPreferences sp;

    public PrefsManager(Context context) {
        // MODE_PRIVATE: only DocuCare can read this file
        sp = context.getApplicationContext().getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    // ---------------- User + PIN ----------------

    public boolean hasPin() {
        return sp.contains(KEY_PIN_HASH);
    }

    public String getUserName() {
        return sp.getString(KEY_NAME, "there");
    }

    public void setUserName(String name) {
        sp.edit().putString(KEY_NAME, name).apply();
    }

    /** We never save the real PIN. We save SHA-256(salt + PIN). */
    public void savePin(String pin) {
        byte[] saltBytes = new byte[16];
        new SecureRandom().nextBytes(saltBytes);
        String salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP);
        sp.edit()
                .putString(KEY_PIN_SALT, salt)
                .putString(KEY_PIN_HASH, hash(salt + pin))
                .apply();
    }

    public boolean checkPin(String pin) {
        String salt = sp.getString(KEY_PIN_SALT, "");
        String saved = sp.getString(KEY_PIN_HASH, null);
        return saved != null && saved.equals(hash(salt + pin));
    }

    private static String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(text.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(bytes, Base64.NO_WRAP);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    // ---------------- Lock after 3 attempts ----------------

    public int getFailedAttempts() { return sp.getInt(KEY_FAILED, 0); }
    public void setFailedAttempts(int n) { sp.edit().putInt(KEY_FAILED, n).apply(); }

    public long getLockUntil() { return sp.getLong(KEY_LOCK_UNTIL, 0); }
    public void setLockUntil(long time) { sp.edit().putLong(KEY_LOCK_UNTIL, time).apply(); }

    // ---------------- Settings ----------------

    public boolean isAutoLock() { return sp.getBoolean(KEY_AUTO_LOCK, true); }
    public void setAutoLock(boolean on) { sp.edit().putBoolean(KEY_AUTO_LOCK, on).apply(); }

    public int getSoonWindow() { return sp.getInt(KEY_SOON_WINDOW, DEFAULT_SOON_WINDOW_DAYS); }
    public void setSoonWindow(int days) { sp.edit().putInt(KEY_SOON_WINDOW, days).apply(); }

    public int getReminderHour() { return sp.getInt(KEY_REMINDER_HOUR, DEFAULT_REMINDER_HOUR); }
    public int getReminderMinute() { return sp.getInt(KEY_REMINDER_MIN, 0); }
    public void setReminderTime(int hour, int minute) {
        sp.edit().putInt(KEY_REMINDER_HOUR, hour).putInt(KEY_REMINDER_MIN, minute).apply();
    }

    public boolean isDarkMode() { return sp.getBoolean(KEY_DARK, false); }
    public void setDarkMode(boolean on) { sp.edit().putBoolean(KEY_DARK, on).apply(); }

    // ---------------- Form draft ----------------

    /** A plain holder for the unsaved Add Document form. */
    public static class Draft {
        public int typePosition;
        public String title = "", lastFour = "", product = "", shop = "", notes = "";
        public long issueDate, expiryDate;
        public int reminderPosition;
        public String filePath;
    }

    public void saveDraft(Draft d) {
        sp.edit()
                .putBoolean(D_EXISTS, true)
                .putInt(D_TYPE, d.typePosition)
                .putString(D_TITLE, d.title)
                .putString(D_LAST4, d.lastFour)
                .putString(D_PRODUCT, d.product)
                .putString(D_SHOP, d.shop)
                .putLong(D_ISSUE, d.issueDate)
                .putLong(D_EXPIRY, d.expiryDate)
                .putInt(D_REMINDER, d.reminderPosition)
                .putString(D_NOTES, d.notes)
                .putString(D_FILE, d.filePath)
                .apply();
    }

    /** @return the saved draft, or null if there is none. */
    public Draft loadDraft() {
        if (!sp.getBoolean(D_EXISTS, false)) return null;
        Draft d = new Draft();
        d.typePosition = sp.getInt(D_TYPE, 0);
        d.title = sp.getString(D_TITLE, "");
        d.lastFour = sp.getString(D_LAST4, "");
        d.product = sp.getString(D_PRODUCT, "");
        d.shop = sp.getString(D_SHOP, "");
        d.issueDate = sp.getLong(D_ISSUE, 0);
        d.expiryDate = sp.getLong(D_EXPIRY, 0);
        d.reminderPosition = sp.getInt(D_REMINDER, 2);
        d.notes = sp.getString(D_NOTES, "");
        d.filePath = sp.getString(D_FILE, null);
        return d;
    }

    public void clearDraft() {
        sp.edit()
                .remove(D_EXISTS).remove(D_TYPE).remove(D_TITLE).remove(D_LAST4)
                .remove(D_PRODUCT).remove(D_SHOP).remove(D_ISSUE).remove(D_EXPIRY)
                .remove(D_REMINDER).remove(D_NOTES).remove(D_FILE)
                .apply();
    }
}
