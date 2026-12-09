package com.docucare.app.model;

import com.docucare.app.data.PrefsManager;

/**
 * The single app user. Their name and (hashed) PIN live in SharedPreferences,
 * not in the database, because there is only ever one user.
 */
public class User {

    private final PrefsManager prefs;

    public User(PrefsManager prefs) {
        this.prefs = prefs;
    }

    public String getName() {
        return prefs.getUserName();
    }

    public boolean verifyPin(String pin) {
        return prefs.checkPin(pin);
    }
}
