package com.docucare.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.docucare.app.model.Reminder;
import com.docucare.app.model.Renewal;
import com.docucare.app.model.RequiredItem;
import com.docucare.app.util.DateUtils;

import org.junit.Test;

/** FR6 reminders and FR9 renewal progress. */
public class RenewalReminderTest {

    private Renewal renewalWith(int total, int collected) {
        Renewal r = new Renewal();
        for (int i = 0; i < total; i++) {
            RequiredItem item = new RequiredItem("Item " + i);
            item.setCollected(i < collected);
            r.addItem(item);
        }
        return r;
    }

    @Test
    public void tc11_progress_noItems_isZeroAndNotComplete() {   // boundary: empty list
        Renewal r = renewalWith(0, 0);
        assertEquals(0, r.getProgress());
        assertFalse(r.isComplete());
    }

    @Test
    public void tc12_progress_twoOfFour_is50() {
        Renewal r = renewalWith(4, 2);
        assertEquals(50, r.getProgress());
        assertEquals(2, r.getCollectedCount());
        assertFalse(r.isComplete());
    }

    @Test
    public void tc13_progress_allCollected_is100AndComplete() {
        Renewal r = renewalWith(4, 4);
        assertEquals(100, r.getProgress());
        assertTrue(r.isComplete());
    }

    @Test
    public void tc14_reminder_date_is30DaysBeforeExpiry() {
        long expiry = DateUtils.fromYmd(2027, 1, 10);            // 10 Feb 2027
        Reminder r = new Reminder(30);
        assertEquals(DateUtils.fromYmd(2027, 0, 11), r.calculateDate(expiry)); // 11 Jan 2027
    }

    @Test
    public void tc15_reminder_dueToday_notSent_isDue() {
        Reminder r = new Reminder(30);
        r.setReminderDate(DateUtils.today());
        assertTrue(r.isDue());
    }

    @Test
    public void tc16_reminder_alreadySent_isNotDue() {
        Reminder r = new Reminder(30);
        r.setReminderDate(DateUtils.today());
        r.setSent(true);
        assertFalse(r.isDue());
    }

    @Test
    public void tc17_reminder_futureDate_isNotDue() {
        Reminder r = new Reminder(30);
        r.setReminderDate(DateUtils.addDays(DateUtils.today(), 1));
        assertFalse(r.isDue());
    }
}