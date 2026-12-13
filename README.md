# DocuCare – Personal Document Expiry Manager

![Build](https://github.com/anoshaimran07/DocuCare/actions/workflows/build.yml/badge.svg)

DocuCare is an Android app (Java) that keeps track of personal documents such as CNIC,
passport, driving licence and product warranties. It shows whether each document is
**Active, Expiring Soon, Expired or Under Renewal**, reminds the user before a document
expires and guides the renewal with a checklist. It also shows upcoming Islamic holidays
(AlAdhan REST API) so that the user does not plan an office visit on a closed day.

SE 321 Software Construction & Development – Semester Project, Fall 2026, Air University, Islamabad.

## Team

| Name | Roll No. |
|------|----------|
| Hafsa Amin | 242183 |
| Anosha Imran | 242229 |
| Maryam Mehak | 242269 |

## Features

| Req. | Feature |
|------|---------|
| FR1 | 4-digit PIN login; app locks for 30 s after 3 wrong PINs; auto-lock after 30 s in background |
| FR2 | Add / edit ID documents (CNIC, Passport, Driving License, Other ID) and warranties |
| FR3 | Validation: expiry after issue date, last 4 digits exactly 4 digits, title required |
| FR4 | Attach a scanned copy (stored in the app's private folder) |
| FR5 | Status: Active / Expiring Soon (30 days by default) / Expired / Under Renewal |
| FR6, FR7 | Reminder N days before expiry, daily check and notification |
| FR8, FR9 | Renewal checklist per document type with progress % |
| FR10 | Search, status filter chips and renewal history |
| API | Upcoming Islamic holidays from api.aladhan.com, cached as a JSON file for offline use |

## How to run

**Install the APK (users)**
1. Open the latest [GitHub Release](https://github.com/anoshaimran07/DocuCare/releases) and download `DocuCare-1.0.0.apk`.
2. On an Android 7.0+ phone allow "Install unknown apps" for your browser / file manager and open the APK.
3. First launch: type your name, create a 4-digit PIN and confirm it.

**Build from source (developers)**
1. Android Studio (Ladybug or newer) → **File → Open** → select this folder.
2. Settings → Build Tools → Gradle → **Gradle JDK: 21 (JetBrains Runtime)**.
3. Wait for Gradle sync, pick an emulator (API 24+) and press **Run ▶**.

## Tests and quality

| Command | What it does |
|---------|--------------|
| `./gradlew :app:testDebugUnitTest` | 46 JUnit 4 tests (src/test/java) |
| `./gradlew :app:jacocoCoreReport` | JaCoCo HTML report of the core logic → `docs/coverage/index.html` |
| `./gradlew :app:pmdMain` | PMD report → `pmd-report.html` |
| `./gradlew :app:spotbugsDebug` | SpotBugs report → `spotbugsDebug.html` |
| `./gradlew :app:assembleDebug` | Builds the APK → `app/build/outputs/apk/debug/` |

GitHub Actions (`.github/workflows/build.yml`) runs the tests, the coverage report and the APK
build on every push and pull request to `main`. The build fails if any test fails.

## Data storage (persistence)

All data stays on the phone (no account, no server).

| Store | Format | Contents |
|-------|--------|----------|
| SQLite database `docucare.db` | Tables `documents`, `reminders`, `renewals`, `required_items`, `history` | All documents, reminders, renewal checklists and renewal history. Dates are stored as `INTEGER` milliseconds at midnight. Child tables use `ON DELETE CASCADE`. |
| SharedPreferences `docucare_prefs` (XML) | key/value | User name, salted SHA-256 PIN hash and salt, failed attempts, lock time, settings (soon window, reminder time, dark mode, auto-lock) |
| `files/holidays_<hijriYear>.json` | JSON (AlAdhan answer) | Last downloaded holiday list, read again when the phone is offline |
| `files/scans/` | image / PDF | Scanned copies attached to documents |

## Project structure

```
app/src/main/java/com/docucare/app/
├── model/       ENTITY   Document (abstract), IdentityDocument, Warranty, Reminder, Renewal,
│                         RequiredItem, HistoryRecord, Holiday, User
├── controller/  CONTROL  LoginController, DocumentController, ReminderController,
│                         RenewalController, HolidayController, Session
├── data/        BOUNDARY DocuCareDatabase (SQLite, Singleton), PrefsManager, HolidayApi (REST)
├── exception/            InvalidRenewalException, HolidayApiException
├── notify/               NotificationService, ReminderReceiver, BootReceiver
├── ui/          BOUNDARY Activities (MVC views) and RecyclerView adapters
└── util/                 DateUtils, HolidayParser, FileUtils
app/src/test/java/        JUnit tests
docs/                     patterns, specifications, error handling, concurrency, test plan,
                          defects, refactoring report, coverage report, quality reports, user guide
```

## Documentation

- [Design patterns](docs/patterns.md) · [Specifications](docs/specifications.md) · [Error handling and logging](docs/error-handling.md) · [Concurrency](docs/concurrency.md)
- [Test plan](docs/test-plan.md) · [Defect log](docs/defects.md) · [Coverage report](docs/coverage/index.html)
- [Refactoring report](docs/refactoring-report.md) · [Quality reports](docs/quality/)
- [User guide](docs/user-guide.md) · [Changelog](CHANGELOG.md)
