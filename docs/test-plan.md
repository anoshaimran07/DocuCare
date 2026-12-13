# Test Plan

## Approach

| Item | Value |
|------|-------|
| Framework | JUnit 4.13.2, tests in `app/src/test/java` (same package structure as the main code) |
| Run | `./gradlew :app:testDebugUnitTest` or Android Studio → Run 'Tests in com.docucare.app' |
| Result | **46 tests, 46 passed** |
| Coverage | JaCoCo, `./gradlew :app:jacocoCoreReport` → `docs/coverage/index.html`: **core logic 99 % lines, 88 % branches** (target 70 %) |
| Core logic | `model` and `util` packages. GUI classes (`ui`), Android-only classes (`User`, `FileUtils`) and database/controller classes are excluded and were checked by manual tests on the emulator |
| Naming | `tcNN_method_condition_expectedResult`, e.g. `tc32_renew_newExpiryNotLater_throwsInvalidRenewalException` |

| Test class | Tests | Focus |
|------------|-------|-------|
| `DocumentStatusTest` | 10 | status boundaries, factory, renew, checklists |
| `RenewalReminderTest` | 7 | progress %, reminder dates |
| `PinValidationTest` | 5 | PIN partitions |
| `HolidayParserTest` | 8 | API JSON parsing, invalid input |
| `SpecificationTest` | 7 | exceptions and preconditions (incl. test-first TC36, TC37) |
| `ModelCoverageTest` | 9 | white-box: every if/else branch of model and util |

## Partitions and boundary values

| Input | Valid partition | Invalid partition | Boundary values tested |
|-------|-----------------|-------------------|------------------------|
| Days left vs. soon window 30 | > 30 Active; 0–30 Expiring Soon; < 0 Expired | – | 31, 30, 29, 0, −1 (TC01–TC05) |
| Soon window | ≥ 0 | negative | −1 throws (TC31); 7 vs 8 days (TC07) |
| PIN | exactly 4 digits | 3 digits, 5 digits, letters/space, empty | "123", "1234", "12345" (TC18–TC22) |
| Renewal new expiry | later than old expiry | same day or earlier | same day rejected (TC32), +1 day accepted (TC33) |
| Checklist size / progress | 0..n items | null item | 0 items → 0 % (TC11), 1 of 3 → 33 % (TC35), 4 of 4 → 100 % (TC13) |
| Checklist item name | non-blank text | null, "   " | "   " rejected (TC36) |
| Holiday JSON | code 200 with data list | error code, non-JSON text, day without list | 400 (TC25), HTML (TC26), missing list skipped (TC37) |
| Holiday date text | "dd-MM-yyyy", real date | other format, impossible date | "2026/06/25" (TC29), "31-02-2027" (TC30) |

## Black-box tests (from the requirements)

| Requirement | Input | Expected | Test |
|-------------|-------|----------|------|
| FR5 status | expiry in 30 days | Expiring Soon | TC02 |
| FR1 PIN format | "12a4" | invalid | TC21 |
| FR8 checklist depends on ID type | Driving License | 5 items | TC10 |
| FR9 renewal must move expiry forward | same date | InvalidRenewalException | TC32 |
| API: past holidays not shown | today = 12 Dec 2026 | Ashura (Jun 2026) removed | TC24 |

## White-box tests

`ModelCoverageTest` was written by reading the code so that every branch runs at least once,
for example both branches of `IdentityDocument.getSubtitle()` (with / without digits), both
branches of `Warranty.getSubtitle()` and of its checklist (with / without shop), and all five
branches of `DateUtils.relative()`. Result: core-logic branch coverage 88 % (`DateUtils` and
`HolidayParser` 96–100 %).

## Test-first (TDD) evidence

| # | Test written first (red) | Red commit | Fix (green) | Green commit |
|---|--------------------------|------------|-------------|--------------|
| 1 | TC30 – 31-02-2027 must be rejected | `test: add JUnit suite; TC30 fails …` | strict (non-lenient) `Calendar` in `HolidayParser.parseDate` | `d52220f` |
| 2 | TC36 – blank checklist item name must be rejected | `1424b57` | precondition in `RequiredItem(String)` | `049ff33` |
| 3 | TC37 – a day without a holiday list must be skipped | `1424b57` | `optJSONObject` / `optJSONArray` + `continue` | `c778067` |

## Manual tests

UI flows that need Android (database, screens, notifications) were tested on the emulator:
login and lock, add / validate / save a document, filter, renewal reject and complete with
history, notification, holiday card online and offline, dark mode (see the SQE test report for
all 14 manual cases and screenshots).
