package com.docucare.app.model;
import com.docucare.app.exception.InvalidRenewalException;
import com.docucare.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * ENTITY (abstract) — straight from the DocuCare class diagram.
 * IdentityDocument and Warranty extend this class (inheritance).
 */
public abstract class Document {

    // FR5 — the four statuses
    public static final String ACTIVE = "Active";
    public static final String EXPIRING_SOON = "Expiring Soon";
    public static final String EXPIRED = "Expired";
    public static final String UNDER_RENEWAL = "Under Renewal";

    // Categories, saved in the database so we know which subclass to rebuild
    public static final String CATEGORY_IDENTITY = "IDENTITY";
    public static final String CATEGORY_WARRANTY = "WARRANTY";

    public static final String TYPE_WARRANTY = "Warranty";

    private long docId;
    private String type;          // "CNIC", "Passport", "Driving License", "Other ID", "Warranty"
    private String title;
    private long issueDate;       // stored as millis at midnight
    private long expiryDate;
    private String status = ACTIVE;
    private String filePath;      // scanned copy inside private storage (FR4), may be null
    private String notes;

    // Composition: a Document owns its Reminders (deleted together)
    private final List<Reminder> reminders = new ArrayList<>();

    /** Factory: creates the right subclass for a type picked in the Spinner. */
    public static Document newOfType(String type) {
        Document d = TYPE_WARRANTY.equals(type) ? new Warranty() : new IdentityDocument();
        d.setType(type);
        return d;
    }

    // ---------- methods from the class diagram ----------

    public int getDaysLeft() {
        return DateUtils.daysBetween(DateUtils.today(), expiryDate);
    }

    /**
     * Works out Active / Expiring Soon / Expired.
     * "Under Renewal" is only changed by RenewalController, so we keep it.
     * Precondition: soonWindowDays >= 0.
     * Postcondition: status is one of the four FR5 statuses.
     *
     * @param soonWindowDays how many days before expiry a document counts as "Expiring Soon"
     * @throws IllegalArgumentException if soonWindowDays is negative
     */
    public void updateStatus(int soonWindowDays) {
        if (soonWindowDays < 0) {                                        // precondition
            throw new IllegalArgumentException("soonWindowDays must not be negative");
        }
        if (UNDER_RENEWAL.equals(status)) return;
        int days = getDaysLeft();
        if (days < 0) status = EXPIRED;
        else if (days <= soonWindowDays) status = EXPIRING_SOON;
        else status = ACTIVE;
        assert ACTIVE.equals(status) || EXPIRING_SOON.equals(status)     // postcondition
                || EXPIRED.equals(status);
    }

    public void addReminder(Reminder r) {
        reminders.add(r);
    }

    /**
     * Moves the expiry date forward and returns a HistoryRecord of the old one.
     * Precondition: newExpiry is later than the current expiry date.
     * Postcondition: expiry date == newExpiry and status == Active.
     *
     * @throws InvalidRenewalException if the new expiry is not later than the old one
     */
    public HistoryRecord renew(long newExpiry) {
        if (newExpiry <= expiryDate) {                                   // precondition
            throw new InvalidRenewalException("New expiry must be after the current expiry");
        }
        HistoryRecord record = new HistoryRecord();
        record.setDocId(docId);
        record.setOldExpiryDate(expiryDate);
        record.setNewExpiryDate(newExpiry);
        record.setRenewedOn(DateUtils.today());
        expiryDate = newExpiry;
        status = ACTIVE;
        assert expiryDate == newExpiry && ACTIVE.equals(status);          // postcondition
        return record;
    }

    /** Each subclass knows what is needed to renew it (polymorphism). */
    public abstract List<RequiredItem> getRequiredItems();

    public abstract String getCategory();

    /** One line shown under the title in the list, e.g. "CNIC • ••••1234". */
    public abstract String getSubtitle();

    // ---------- getters / setters ----------

    public long getDocId() { return docId; }
    public void setDocId(long docId) { this.docId = docId; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public long getIssueDate() { return issueDate; }
    public void setIssueDate(long issueDate) { this.issueDate = issueDate; }

    public long getExpiryDate() { return expiryDate; }
    public void setExpiryDate(long expiryDate) { this.expiryDate = expiryDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String path) { this.filePath = path; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public List<Reminder> getReminders() { return reminders; }

    public boolean isUnderRenewal() { return UNDER_RENEWAL.equals(status); }
}
