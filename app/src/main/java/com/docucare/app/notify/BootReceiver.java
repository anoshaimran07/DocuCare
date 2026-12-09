package com.docucare.app.notify;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Alarms are wiped when the phone restarts.
 * The BOOT_COMPLETED intent filter (manifest) lets us schedule it again.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            NotificationService.schedule(context);
        }
    }
}
