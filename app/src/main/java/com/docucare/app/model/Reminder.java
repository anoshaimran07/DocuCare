package com.docucare.app.model;

import com.docucare.app.util.DateUtils;

/** FR6 — "remind me N days before expiry". */
public class Reminder {

    private long reminderId;
    private long docId;
    private int daysBefore;
    private long reminderDate;
    private boolean isSent;

    public Reminder() { }

    public Reminder(int daysBefore) {
        this.daysBefore = daysBefore;
    }

    /** reminderDate = expiryDate - daysBefore */
    public long calculateDate(long expiryDate) {
        reminderDate = DateUtils.addDays(expiryDate, -daysBefore);
        return reminderDate;
    }

    /** Due when today has reached the reminder date and it was not sent yet. */
    public boolean isDue() {
        return !isSent && DateUtils.today() >= reminderDate;
    }

    public long getReminderId() { return reminderId; }
    public void setReminderId(long reminderId) { this.reminderId = reminderId; }

    public long getDocId() { return docId; }
    public void setDocId(long docId) { this.docId = docId; }

    public int getDaysBefore() { return daysBefore; }
    public void setDaysBefore(int daysBefore) { this.daysBefore = daysBefore; }

    public long getReminderDate() { return reminderDate; }
    public void setReminderDate(long reminderDate) { this.reminderDate = reminderDate; }

    public boolean isSent() { return isSent; }
    public void setSent(boolean sent) { isSent = sent; }
}
