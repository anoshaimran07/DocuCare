# Defect Log

| ID | Defect | How found | Severity | Fix | Status |
|----|--------|-----------|----------|-----|--------|
| DEF-01 | `HolidayParser.parseDate("31-02-2027")` silently returned 03 Mar 2027 (lenient `Calendar`) | Test TC30 (test-first) | Low | Non-lenient `Calendar`, throw `IllegalArgumentException` – commit `d52220f` | Fixed |
| DEF-02 | Dark mode: "Add Document", "Share" and "Add to calendar" labels unreadable | Manual test M14 | Medium | Take text colours from theme attributes / add `values-night` colours | Open (known issue in v1.0.0) |
| DEF-03 | Android 15+: action bar covered the top of every screen; "Document type" could not be selected, so warranties could not be added | Manual check before M-tests | High | `windowOptOutEdgeToEdgeEnforcement` in the theme – commit `474df40` | Fixed |
| DEF-04 | A checklist item with a blank name could be created | Test TC36 (test-first) | Low | Precondition in `RequiredItem(String)` – commit `049ff33` | Fixed |
| DEF-05 | One day without a `holidays` list in the API answer threw `JSONException`, so the whole year of holidays was lost | Test TC37 (test-first) | Medium | Skip that day with `optJSONArray` – commit `c778067` | Fixed |
