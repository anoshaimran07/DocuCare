# Refactoring Report (Phase C)

All refactorings were done after the feature freeze, one small change at a time. After each
change the app was run on the emulator and the related use case was repeated; each change has
its own `refactor:` commit. (Automated tests were added later in Phase B and all 46 pass on the
refactored code.)

## Static analysis (before)

| Tool | Setup |
|------|-------|
| Checkstyle | CheckStyle-IDEA, Google Checks |
| PMD 7.7.0 | Gradle task `pmdMain` (best practices, code style, design, error prone, performance) |
| SpotBugs 4.8.6 | Gradle plugin, task `spotbugsDebug` |

Reports: [`docs/quality/`](quality/).

## Code smells and refactorings

| # | Smell | File / method | Problem | Technique | Commit |
|---|-------|---------------|---------|-----------|--------|
| R1 | Duplicated code | `model/Renewal` – `getProgress()`, `getCollectedCount()` | Same counting loop in two methods; literal 100 | Remove duplication (reuse method) + named constant `FULL_PERCENT` | `1e9d375` |
| R2 | Magic numbers | `PrefsManager`, `LoginActivity`, `LoginController.changePin()` | 30, 9, 1000 and `"\\d{4}"` without names | Replace Magic Number with Symbolic Constant | `240782d` |
| R3 | Feature envy / layer violation | `ui/DocumentDetailActivity.showHistory()` | Screen read the database directly, skipping the controller (breaks ECB) | Move Method → `DocumentController.getHistory()` | `a82c64e` |
| R4 | Switch on type | `model/IdentityDocument.getRequiredItems()` | 30-line switch, repeated `items.add(...)` | Replace Conditional with Lookup Table (`Map`) | `a46553a` |
| R5 | Long method | `ui/SettingsActivity.onCreate()` (68 lines) | Four unrelated jobs in one method | Extract Method (`setupProfileSection()`, …) | `1265282` |
| R6 | Long method | `ui/AddEditDocumentActivity.submitForm()` (58 lines) | Validate, build and save mixed | Extract Method (`validateForm()`, `buildDocument()`, `onDocumentSaved()`) | `224b38a` |

### R1 – before / after

```java
// Before
public int getProgress() {
    if (items.isEmpty()) return 0;
    int collected = 0;
    for (RequiredItem i : items) { if (i.isCollected()) collected++; }
    return collected * 100 / items.size();
}
// After
public int getProgress() {
    if (items.isEmpty()) {
        return 0;
    }
    return getCollectedCount() * FULL_PERCENT / items.size();
}
```

### R2 – before / after

```java
// Before
public int getSoonWindow() { return sp.getInt(KEY_SOON_WINDOW, 30); }
// After
public static final int DEFAULT_SOON_WINDOW_DAYS = 30;
public int getSoonWindow() { return sp.getInt(KEY_SOON_WINDOW, DEFAULT_SOON_WINDOW_DAYS); }
```

### R3 – before / after

```java
// Before (DocumentDetailActivity)
List<HistoryRecord> history = DocuCareDatabase.getInstance(this).getHistory(docId);
// After
List<HistoryRecord> history = controller.getHistory(docId);   // DocumentController.getHistory()
```

### R4 – before / after

```java
// Before
switch (type) {
    case "CNIC": items.add(new RequiredItem("Original (old) CNIC")); ... break;
    case "Passport": ... break;
    ...
}
// After
List<String> names = CHECKLISTS.get(getType());
if (names == null) {
    names = DEFAULT_CHECKLIST;
}
for (String name : names) {
    items.add(new RequiredItem(name));
}
```

### R5 – before / after

```java
// Before: onCreate() = 68 lines (profile, security, reminders, appearance)
// After (11 lines)
setupProfileSection(savedInstanceState);
setupSecuritySection();
setupReminderSection();
setupAppearanceSection();
```

### R6 – before / after

```java
// Before: submitForm() = 58 lines
// After (10 lines)
private void submitForm() {
    if (!validateForm()) {
        return;
    }
    Document doc = buildDocument();
    int reminderDays = reminderValues[spReminder.getSelectedItemPosition()];
    if (controller.saveDocument(doc, reminderDays)) {
        onDocumentSaved();
    }
}
```

## Metrics before and after

| Metric | Before | After |
|--------|--------|-------|
| Checkstyle warnings (Google Checks) | 2,481 | 2,526 (all +45 are Indentation; without Indentation 457 → 449) |
| PMD violations | 790 | 793 (Code Style +4; Design −1: CognitiveComplexity 2→1, NPathComplexity 2→1) |
| SpotBugs findings | 22 (density 9.97) | 22 (density 9.76) |
| Longest method in project | 68 lines (`SettingsActivity.onCreate`) | 60 lines (`DocumentDetailActivity.showDocument`) |
| Refactored methods | `onCreate` 68, `submitForm` 58 | `onCreate` 11, `submitForm` 10 |
| Methods longer than 30 lines | 11 | 9 |
| Duplicated code blocks | 1 duplicated loop (CPD ≥ 100 tokens: 0) | 0 |
| Type switches / UI→DB calls | 1 / 1 | 0 / 0 |
| Test coverage | not measured (no tests yet) | 99 % lines of core logic (46 tests, Phase B) |

**Why Checkstyle and PMD totals rose slightly:** Extract Method creates more, smaller methods.
Google Checks expects 2-space indentation while Android Studio uses 4 spaces, so every new line
adds Indentation warnings; PMD's per-method style rules (OnlyOneReturn, "parameter could be
final") also count once per method. The complexity and brace warnings – the smells we targeted –
went down.
