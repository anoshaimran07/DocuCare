package com.docucare.app.model;

/** One line of the renewal checklist. */
public class RequiredItem {

    private long itemId;
    private long renewalId;
    private String name;
    private boolean isCollected;

    public RequiredItem() { }

    public RequiredItem(String name) {
        this.name = name;
    }

    public void markCollected() {
        isCollected = true;
    }

    public long getItemId() { return itemId; }
    public void setItemId(long itemId) { this.itemId = itemId; }

    public long getRenewalId() { return renewalId; }
    public void setRenewalId(long renewalId) { this.renewalId = renewalId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public boolean isCollected() { return isCollected; }
    public void setCollected(boolean collected) { isCollected = collected; }
}
