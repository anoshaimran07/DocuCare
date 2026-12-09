package com.docucare.app.model;

import com.docucare.app.util.DateUtils;

/** FR10 — one past renewal. */
public class HistoryRecord {

    private long recordId;
    private long docId;
    private long oldExpiryDate;
    private long newExpiryDate;
    private long renewedOn;

    public String getDetails() {
        return "Renewed on " + DateUtils.format(renewedOn)
                + "\nExpiry: " + DateUtils.format(oldExpiryDate)
                + "  →  " + DateUtils.format(newExpiryDate);
    }

    public long getRecordId() { return recordId; }
    public void setRecordId(long recordId) { this.recordId = recordId; }

    public long getDocId() { return docId; }
    public void setDocId(long docId) { this.docId = docId; }

    public long getOldExpiryDate() { return oldExpiryDate; }
    public void setOldExpiryDate(long oldExpiryDate) { this.oldExpiryDate = oldExpiryDate; }

    public long getNewExpiryDate() { return newExpiryDate; }
    public void setNewExpiryDate(long newExpiryDate) { this.newExpiryDate = newExpiryDate; }

    public long getRenewedOn() { return renewedOn; }
    public void setRenewedOn(long renewedOn) { this.renewedOn = renewedOn; }
}
