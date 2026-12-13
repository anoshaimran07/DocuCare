package com.docucare.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.docucare.app.model.Document;
import com.docucare.app.model.HistoryRecord;
import com.docucare.app.model.IdentityDocument;
import com.docucare.app.model.Warranty;
import com.docucare.app.util.DateUtils;

import org.junit.Test;

/**
 * FR5 – document status. Boundary Value Analysis around the
 * "expiring soon" window (default 30 days) and around 0 (expiry day).
 */
public class DocumentStatusTest {

    private static final int WINDOW = 30;

    /** Helper: a CNIC that expires 'daysFromToday' days from today. */
    private Document docExpiringIn(int daysFromToday) {
        Document d = Document.newOfType("CNIC");
        d.setIssueDate(DateUtils.addDays(DateUtils.today(), -3650));
        d.setExpiryDate(DateUtils.addDays(DateUtils.today(), daysFromToday));
        return d;
    }

    @Test
    public void tc01_status_31DaysLeft_isActive() {          // just above the window
        Document d = docExpiringIn(31);
        d.updateStatus(WINDOW);
        assertEquals(Document.ACTIVE, d.getStatus());
    }

    @Test
    public void tc02_status_30DaysLeft_isExpiringSoon() {    // on the boundary
        Document d = docExpiringIn(30);
        d.updateStatus(WINDOW);
        assertEquals(Document.EXPIRING_SOON, d.getStatus());
    }

    @Test
    public void tc03_status_29DaysLeft_isExpiringSoon() {    // just inside
        Document d = docExpiringIn(29);
        d.updateStatus(WINDOW);
        assertEquals(Document.EXPIRING_SOON, d.getStatus());
    }

    @Test
    public void tc04_status_expiresToday_isExpiringSoon() {  // lower boundary 0
        Document d = docExpiringIn(0);
        d.updateStatus(WINDOW);
        assertEquals(Document.EXPIRING_SOON, d.getStatus());
    }

    @Test
    public void tc05_status_expiredYesterday_isExpired() {   // just below 0
        Document d = docExpiringIn(-1);
        d.updateStatus(WINDOW);
        assertEquals(Document.EXPIRED, d.getStatus());
    }

    @Test
    public void tc06_status_underRenewal_isKeptEvenIfExpired() {
        Document d = docExpiringIn(-10);
        d.setStatus(Document.UNDER_RENEWAL);
        d.updateStatus(WINDOW);
        assertEquals(Document.UNDER_RENEWAL, d.getStatus());
    }

    @Test
    public void tc07_status_customWindow7_8DaysLeft_isActive() {
        Document d = docExpiringIn(8);
        d.updateStatus(7);
        assertEquals(Document.ACTIVE, d.getStatus());
    }

    @Test
    public void tc08_factory_warrantyType_createsWarranty() {
        assertTrue(Document.newOfType("Warranty") instanceof Warranty);
        assertTrue(Document.newOfType("Passport") instanceof IdentityDocument);
    }

    @Test
    public void tc09_renew_movesExpiryAndRecordsHistory() {
        Document d = docExpiringIn(-5);
        long oldExpiry = d.getExpiryDate();
        long newExpiry = DateUtils.addDays(DateUtils.today(), 3650);
        HistoryRecord r = d.renew(newExpiry);
        assertEquals(newExpiry, d.getExpiryDate());
        assertEquals(Document.ACTIVE, d.getStatus());
        assertEquals(oldExpiry, r.getOldExpiryDate());
        assertEquals(newExpiry, r.getNewExpiryDate());
    }

    @Test
    public void tc10_checklist_dependsOnIdType() {
        assertEquals(4, Document.newOfType("CNIC").getRequiredItems().size());
        assertEquals(5, Document.newOfType("Driving License").getRequiredItems().size());
        assertEquals(3, Document.newOfType("Other ID").getRequiredItems().size()); // default list
    }
}