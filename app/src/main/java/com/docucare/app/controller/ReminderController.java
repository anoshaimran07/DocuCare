package com.docucare.app.controller;

import android.content.Context;

import com.docucare.app.data.DocuCareDatabase;
import com.docucare.app.model.Document;
import com.docucare.app.model.Reminder;
import com.docucare.app.notify.NotificationService;

/** CONTROL class for ReminderScreen + NotificationService (FR6, FR7). */
public class ReminderController {

    private final Context context;
    private final DocuCareDatabase db;

    public ReminderController(Context context) {
        this.context = context.getApplicationContext();
        db = DocuCareDatabase.getInstance(context);
    }

    /** @param days 0 means "no reminder" */
    public boolean setReminder(Document doc, int days) {
        if (days <= 0) {
            db.replaceReminder(doc.getDocId(), null);
            return true;
        }
        Reminder r = new Reminder(days);
        r.calculateDate(doc.getExpiryDate());
        db.replaceReminder(doc.getDocId(), r);
        return true;
    }

    /** Days-before of the document's current reminder, or 0 if none. */
    public int getReminderDays(long docId) {
        for (Reminder r : db.getReminders(docId)) return r.getDaysBefore();
        return 0;
    }

    /**
     * Called once a day by ReminderReceiver (and by "Check now" in Settings).
     * @return how many notifications were sent
     */
    public int checkReminders() {
        int sent = 0;
        for (Reminder r : db.getUnsentReminders()) {
            if (!r.isDue()) continue;
            Document doc = db.getDocument(r.getDocId());
            if (doc == null || doc.isUnderRenewal()) continue; // already being handled
            if (NotificationService.sendNotification(context, doc)) {
                db.markReminderSent(r.getReminderId());
                sent++;
            }
        }
        return sent;
    }
}
