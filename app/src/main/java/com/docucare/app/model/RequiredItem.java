package com.docucare.app.model;

/** One line of the renewal checklist. */
public class RequiredItem {

    private long itemId;
    private long renewalId;
    private String name;
    private boolean isCollected;

    public RequiredItem() { }

    /**
     * Creates a checklist item.
     * Precondition: name is not null or blank.
     *
     * @throws IllegalArgumentException if the name is null or blank
     */
    public RequiredItem(String name) {
        if (name == null || name.trim().isEmpty()) {                     // precondition
            throw new IllegalArgumentException("A checklist item needs a name");
        }
        this.name = name.trim();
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