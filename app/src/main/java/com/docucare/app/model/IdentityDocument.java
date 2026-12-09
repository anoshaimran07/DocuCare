package com.docucare.app.model;

import java.util.ArrayList;
import java.util.List;

/** CNIC, Passport, Driving License, Other ID. Only the LAST 4 digits are kept (privacy). */
public class IdentityDocument extends Document {

    private String lastFourDigits;

    @Override
    public String getCategory() {
        return CATEGORY_IDENTITY;
    }

    @Override
    public String getSubtitle() {
        if (lastFourDigits == null || lastFourDigits.isEmpty()) return getType();
        return getType() + "  •  ••••" + lastFourDigits;
    }

    /** FR8 — the renewal checklist depends on the kind of ID. */
    @Override
    public List<RequiredItem> getRequiredItems() {
        List<RequiredItem> items = new ArrayList<>();
        String type = getType() == null ? "" : getType();
        switch (type) {
            case "CNIC":
                items.add(new RequiredItem("Original (old) CNIC"));
                items.add(new RequiredItem("Renewal fee (NADRA / Pak-ID app)"));
                items.add(new RequiredItem("Visit NADRA centre or apply on Pak-ID"));
                items.add(new RequiredItem("Biometric verification"));
                break;
            case "Passport":
                items.add(new RequiredItem("Original CNIC"));
                items.add(new RequiredItem("Old passport"));
                items.add(new RequiredItem("Fee paid (bank / online)"));
                items.add(new RequiredItem("Visit passport office for photo & biometrics"));
                break;
            case "Driving License":
                items.add(new RequiredItem("Original driving license"));
                items.add(new RequiredItem("CNIC copy"));
                items.add(new RequiredItem("Medical certificate (if required)"));
                items.add(new RequiredItem("Renewal fee"));
                items.add(new RequiredItem("Passport-size photos"));
                break;
            default:
                items.add(new RequiredItem("Original document"));
                items.add(new RequiredItem("CNIC copy"));
                items.add(new RequiredItem("Renewal fee"));
        }
        return items;
    }

    public String getLastFourDigits() { return lastFourDigits; }
    public void setLastFourDigits(String lastFourDigits) { this.lastFourDigits = lastFourDigits; }
}
