package com.docucare.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.docucare.app.model.Document;
import com.docucare.app.model.HistoryRecord;
import com.docucare.app.model.IdentityDocument;
import com.docucare.app.model.Reminder;
import com.docucare.app.model.Renewal;
import com.docucare.app.model.RequiredItem;
import com.docucare.app.model.Warranty;
import com.docucare.app.util.DateUtils;
import com.docucare.app.util.HolidayParser;

import org.junit.Test;

/** White-box tests: every if/else branch of the model and util classes is executed. */
public class ModelCoverageTest {

    @Test
    public void tc38_identitySubtitle_withAndWithoutDigits() {
        IdentityDocument d = (IdentityDocument) Document.newOfType("CNIC");
        assertEquals("CNIC", d.getSubtitle());                         // branch: no digits
        d.setLastFourDigits("1234");
        assertEquals("CNIC  •  ••••1234", d.getSubtitle());           // branch: digits
        assertEquals("1234", d.getLastFourDigits());
        assertEquals(Document.CATEGORY_IDENTITY, d.getCategory());
    }

    @Test
    public void tc39_warranty_subtitleAndChecklist_withAndWithoutShop() {
        Warranty w = (Warranty) Document.newOfType(Document.TYPE_WARRANTY);
        w.setProductName("HP Laptop");
        assertEquals("Warranty  •  HP Laptop", w.getSubtitle());          // branch: no shop
        assertEquals("Contact the shop", w.getRequiredItems().get(3).getName());
        w.setShopName("Saddar Mall");
        assertEquals("Warranty  •  HP Laptop  •  Saddar Mall", w.getSubtitle());
        assertEquals("Contact Saddar Mall", w.getRequiredItems().get(3).getName());
        assertEquals("HP Laptop", w.getProductName());
        assertEquals("Saddar Mall", w.getShopName());
        assertEquals(Document.CATEGORY_WARRANTY, w.getCategory());
        assertEquals(4, w.getRequiredItems().size());
    }

    @Test
    public void tc40_document_fieldsRemindersAndDaysLeft() {
        Document d = Document.newOfType("Passport");
        d.setDocId(7);
        d.setTitle("My passport");
        d.setNotes("blue cover");
        d.setFilePath("/scan.jpg");
        d.setIssueDate(DateUtils.fromYmd(2020, 0, 1));
        d.setExpiryDate(DateUtils.addDays(DateUtils.today(), 10));
        d.addReminder(new Reminder(30));
        assertEquals(7, d.getDocId());
        assertEquals("Passport", d.getType());
        assertEquals("My passport", d.getTitle());
        assertEquals("blue cover", d.getNotes());
        assertEquals("/scan.jpg", d.getFilePath());
        assertEquals(DateUtils.fromYmd(2020, 0, 1), d.getIssueDate());
        assertEquals(10, d.getDaysLeft());
        assertEquals(1, d.getReminders().size());
        assertFalse(d.isUnderRenewal());
        d.setStatus(Document.UNDER_RENEWAL);
        assertTrue(d.isUnderRenewal());
    }

    @Test
    public void tc41_historyRecord_detailsText() {
        HistoryRecord h = new HistoryRecord();
        h.setRecordId(1);
        h.setDocId(2);
        h.setOldExpiryDate(DateUtils.fromYmd(2027, 1, 10));
        h.setNewExpiryDate(DateUtils.fromYmd(2033, 10, 13));
        h.setRenewedOn(DateUtils.fromYmd(2026, 11, 12));
        assertEquals(1, h.getRecordId());
        assertEquals(2, h.getDocId());
        assertEquals(DateUtils.fromYmd(2026, 11, 12), h.getRenewedOn());
        assertTrue(h.getDetails().startsWith("Renewed on " + DateUtils.format(h.getRenewedOn())));
        assertTrue(h.getDetails().contains(DateUtils.format(h.getNewExpiryDate())));
    }

    @Test
    public void tc42_reminderAndItem_fields() {
        Reminder r = new Reminder();
        r.setReminderId(3);
        r.setDocId(4);
        r.setDaysBefore(15);
        assertEquals(3, r.getReminderId());
        assertEquals(4, r.getDocId());
        assertEquals(15, r.getDaysBefore());
        assertFalse(r.isSent());
        r.calculateDate(DateUtils.fromYmd(2027, 0, 31));
        assertEquals(DateUtils.fromYmd(2027, 0, 16), r.getReminderDate());

        RequiredItem item = new RequiredItem("Old passport");
        item.setItemId(5);
        item.setRenewalId(6);
        item.markCollected();
        assertEquals(5, item.getItemId());
        assertEquals(6, item.getRenewalId());
        assertEquals("Old passport", item.getName());
        assertTrue(item.isCollected());
        item.setName("New name");
        assertEquals("New name", item.getName());
    }

    @Test
    public void tc43_renewal_fields() {
        Renewal r = new Renewal();
        r.setRenewalId(8);
        r.setDocId(9);
        r.setStartDate(DateUtils.fromYmd(2026, 11, 1));
        r.setStatus(Renewal.COMPLETED);
        assertEquals(8, r.getRenewalId());
        assertEquals(9, r.getDocId());
        assertEquals(DateUtils.fromYmd(2026, 11, 1), r.getStartDate());
        assertEquals(Renewal.COMPLETED, r.getStatus());
        assertTrue(r.getItems().isEmpty());
    }

    @Test
    public void tc44_relative_everyBranch() {
        assertEquals("expires today", DateUtils.relative(0));
        assertEquals("expires tomorrow", DateUtils.relative(1));
        assertEquals("5 days left", DateUtils.relative(5));
        assertEquals("expired yesterday", DateUtils.relative(-1));
        assertEquals("expired 3 days ago", DateUtils.relative(-3));
    }

    @Test
    public void tc45_dateUtils_formatAndDaysBetween() {
        assertEquals("—", DateUtils.format(0));                        // branch: no date
        assertFalse(DateUtils.format(DateUtils.fromYmd(2027, 1, 10)).isEmpty());
        assertEquals(31, DateUtils.daysBetween(DateUtils.fromYmd(2027, 0, 1), DateUtils.fromYmd(2027, 1, 1)));
        assertEquals(-1, DateUtils.daysBetween(DateUtils.today(), DateUtils.addDays(DateUtils.today(), -1)));
        assertEquals(DateUtils.fromYmd(2027, 0, 1), DateUtils.startOfDay(DateUtils.fromYmd(2027, 0, 1) + 5000));
    }

    @Test
    public void tc46_approxHijriYear() {
        assertEquals(1447, HolidayParser.approxHijriYear(2026));
        assertEquals(1448, HolidayParser.approxHijriYear(2027));
    }
}