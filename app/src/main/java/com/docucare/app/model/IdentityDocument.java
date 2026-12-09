package com.docucare.app.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** CNIC, Passport, Driving License, Other ID. Only the LAST 4 digits are kept (privacy). */
public class IdentityDocument extends Document {

    /** FR8 lookup table: ID type -> renewal checklist (replaces the old switch). */
    private static final Map<String, List<String>> CHECKLISTS = buildChecklists();

    /** Checklist used for any ID type that is not in the table. */
    private static final List<String> DEFAULT_CHECKLIST = Arrays.asList(
            "Original document",
            "CNIC copy",
            "Renewal fee");

    private String lastFourDigits;

    private static Map<String, List<String>> buildChecklists() {
        Map<String, List<String>> map = new HashMap<>();
        map.put("CNIC", Arrays.asList(
                "Original (old) CNIC",
                "Renewal fee (NADRA / Pak-ID app)",
                "Visit NADRA centre or apply on Pak-ID",
                "Biometric verification"));
        map.put("Passport", Arrays.asList(
                "Original CNIC",
                "Old passport",
                "Fee paid (bank / online)",
                "Visit passport office for photo & biometrics"));
        map.put("Driving License", Arrays.asList(
                "Original driving license",
                "CNIC copy",
                "Medical certificate (if required)",
                "Renewal fee",
                "Passport-size photos"));
        return Collections.unmodifiableMap(map);
    }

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
        List<String> names = CHECKLISTS.get(getType());
        if (names == null) {
            names = DEFAULT_CHECKLIST;
        }
        List<RequiredItem> items = new ArrayList<>();
        for (String name : names) {
            items.add(new RequiredItem(name));
        }
        return items;
    }

    public String getLastFourDigits() { return lastFourDigits; }
    public void setLastFourDigits(String lastFourDigits) { this.lastFourDigits = lastFourDigits; }
}