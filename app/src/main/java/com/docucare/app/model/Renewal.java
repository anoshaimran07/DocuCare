package com.docucare.app.model;

import java.util.ArrayList;
import java.util.List;

/** FR8/FR9 — one renewal process; it OWNS its checklist items (composition). */
public class Renewal {

    public static final String IN_PROGRESS = "In Progress";
    public static final String COMPLETED = "Completed";

    /** Progress value meaning every checklist item is collected. */
    private static final int FULL_PERCENT = 100;

    private long renewalId;
    private long docId;
    private long startDate;
    private String status = IN_PROGRESS;
    private final List<RequiredItem> items = new ArrayList<>();

    public void addItem(RequiredItem item) {
        items.add(item);
    }

    /** Percentage of collected items, 0–100. Reuses getCollectedCount(). */
    public int getProgress() {
        if (items.isEmpty()) {
            return 0;
        }
        return getCollectedCount() * FULL_PERCENT / items.size();
    }

    /** Number of checklist items already collected (single counting loop). */
    public int getCollectedCount() {
        int collected = 0;
        for (RequiredItem item : items) {
            if (item.isCollected()) {
                collected++;
            }
        }
        return collected;
    }

    public boolean isComplete() {
        return !items.isEmpty() && getProgress() == FULL_PERCENT;
    }

    public long getRenewalId() { return renewalId; }
    public void setRenewalId(long renewalId) { this.renewalId = renewalId; }

    public long getDocId() { return docId; }
    public void setDocId(long docId) { this.docId = docId; }

    public long getStartDate() { return startDate; }
    public void setStartDate(long startDate) { this.startDate = startDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public List<RequiredItem> getItems() { return items; }
}