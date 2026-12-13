# Changelog

All notable changes to DocuCare. The project follows [Semantic Versioning](https://semver.org/).

## [1.0.0] – 2026-12-13

First stable release.

### Added
- PIN login with lock after 3 wrong attempts and auto-lock in the background (FR1).
- Add / edit / delete ID documents and warranties with validation (FR2, FR3).
- Scanned copy attachment stored in private storage (FR4).
- Automatic status: Active, Expiring Soon, Expired, Under Renewal (FR5).
- Reminders, daily check and notifications; reminders survive a phone restart (FR6, FR7).
- Renewal checklist per document type with progress and renewal history (FR8, FR9, FR10).
- Search and status filter chips (FR10).
- Upcoming Islamic holidays on the renewal screen from the AlAdhan REST API, cached as JSON for offline use.
- Custom exceptions (`InvalidRenewalException`, `HolidayApiException`) and `java.util.logging`.
- Preconditions, postconditions and invariants in `Document`, `Renewal`, `RequiredItem`, `HolidayController`.
- 46 JUnit tests, JaCoCo coverage report (core logic 99 % lines), GitHub Actions CI.

### Changed (refactoring, no behaviour change)
- Removed duplicated counting loop in `Renewal`.
- Replaced magic numbers with named constants.
- Moved `getHistory()` from `DocumentDetailActivity` to `DocumentController`.
- Replaced the type `switch` in `IdentityDocument` with a lookup map.
- Extracted methods from `SettingsActivity.onCreate()` and `AddEditDocumentActivity.submitForm()`.
- Search and summary counts use Java streams.

### Fixed
- DEF-01: impossible dates such as 31-02-2027 were accepted by the holiday parser.
- DEF-03: on Android 15+ the action bar covered the top of every screen.
- DEF-04: a checklist item with a blank name could be created.
- DEF-05: one day without a holiday list made the whole holiday year unreadable.

### Known issues
- DEF-02: in dark mode the "Add Document", "Share" and "Add to calendar" button labels are hard to read.

### How to run
Download `DocuCare-1.0.0.apk` from the GitHub Release and install it on Android 7.0 or newer,
or open the project in Android Studio and press Run.
