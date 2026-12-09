package com.docucare.app.notify;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.app.TaskStackBuilder;
import androidx.core.content.ContextCompat;

import com.docucare.app.R;
import com.docucare.app.data.PrefsManager;
import com.docucare.app.model.Document;
import com.docucare.app.ui.DocumentDetailActivity;
import com.docucare.app.util.DateUtils;

import java.util.Calendar;

/**
 * BOUNDARY "NotificationService" (FR7).
 *
 * How reminders work:
 *  1. AlarmManager wakes ReminderReceiver once a day at the user's chosen time.
 *  2. ReminderReceiver calls ReminderController.checkReminders().
 *  3. For every due reminder we show a notification. Tapping it opens the document.
 */
public final class NotificationService {

    public static final String CHANNEL_ID = "docucare_reminders";
    private static final int DAILY_ALARM_CODE = 1000;
    private static final int TEST_ID = 999_999;

    private NotificationService() { }

    /** Android 8+ needs a channel before any notification can be shown. */
    public static void createChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                    context.getString(R.string.channel_name),
                    NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(context.getString(R.string.channel_desc));
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    /** schedule(): repeating alarm, once a day. Calling it again replaces the old alarm. */
    public static boolean schedule(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return false;

        PrefsManager prefs = new PrefsManager(context);
        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, prefs.getReminderHour());
        next.set(Calendar.MINUTE, prefs.getReminderMinute());
        next.set(Calendar.SECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) {
            next.add(Calendar.DAY_OF_YEAR, 1); // time already passed today -> start tomorrow
        }

        // Explicit Intent: we name the exact class that should receive it
        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(context, DAILY_ALARM_CODE, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY, pi);
        return true;
    }

    public static boolean canNotify(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** sendNotification(): one notification per document (id = docId). */
    public static boolean sendNotification(Context context, Document doc) {
        int days = doc.getDaysLeft();
        String text = days >= 0
                ? "Your " + doc.getType() + " expires on " + DateUtils.format(doc.getExpiryDate())
                  + " (" + DateUtils.relative(days) + "). Tap to start renewal."
                : "Your " + doc.getType() + " has expired. Tap to start renewal.";
        return show(context, (int) doc.getDocId(), "⏰ " + doc.getTitle(), text, doc.getDocId());
    }

    public static boolean sendTest(Context context) {
        return show(context, TEST_ID, "DocuCare test",
                "Notifications are working! You will be reminded before documents expire.", -1);
    }

    @SuppressLint("MissingPermission") // we check canNotify() on the first line
    private static boolean show(Context context, int id, String title, String text, long docId) {
        if (!canNotify(context)) return false;

        NotificationCompat.Builder b = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setColor(ContextCompat.getColor(context, R.color.brand))
                .setAutoCancel(true);

        if (docId > 0) {
            // Tap -> DocumentDetailActivity. TaskStackBuilder adds MainActivity
            // underneath, so pressing Back goes to the list (parentActivityName in manifest).
            Intent open = new Intent(context, DocumentDetailActivity.class);
            open.putExtra(DocumentDetailActivity.EXTRA_DOC_ID, docId);
            PendingIntent pi = TaskStackBuilder.create(context)
                    .addNextIntentWithParentStack(open)
                    .getPendingIntent((int) docId,
                            PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.setContentIntent(pi);
        }

        try {
            NotificationManagerCompat.from(context).notify(id, b.build());
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    public static void cancel(Context context, long docId) {
        NotificationManagerCompat.from(context).cancel((int) docId);
    }
}
