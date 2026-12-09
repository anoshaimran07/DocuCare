package com.docucare.app.notify;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.docucare.app.controller.ReminderController;

/** Woken by AlarmManager once a day. */
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        new ReminderController(context).checkReminders();
    }
}
