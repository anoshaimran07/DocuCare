package com.docucare.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.docucare.app.data.PrefsManager;
import com.docucare.app.notify.NotificationService;

/**
 * Runs ONCE when the app process starts, before any Activity.
 * (Registered with android:name=".DocuCareApp" in the manifest.)
 */
public class DocuCareApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        PrefsManager prefs = new PrefsManager(this);

        // Dark mode setting is read from SharedPreferences
        AppCompatDelegate.setDefaultNightMode(prefs.isDarkMode()
                ? AppCompatDelegate.MODE_NIGHT_YES
                : AppCompatDelegate.MODE_NIGHT_NO);

        NotificationService.createChannel(this);
        NotificationService.schedule(this);
    }
}
