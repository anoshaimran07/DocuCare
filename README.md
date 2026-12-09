# DocuCare — Android (Java)

Offline document expiry manager. MAD semester project, BSSE Air University, Fall 2026.

## How to open and run
1. Unzip, then in Android Studio: **File → Open** → select the `DocuCare` folder (the one with `settings.gradle.kts`).
2. Wait for **Gradle sync** (first time downloads libraries, needs internet). If Android Studio offers to upgrade the Android Gradle Plugin, you can accept.
3. Pick an emulator or phone (Android 7.0 / API 24 or newer) → press ▶ Run.
4. First launch: type your name, create a 4-digit PIN, confirm it.

Package: `com.docucare.app` · minSdk 24 · targetSdk 35 · no extra libraries beyond AndroidX + Material.

## Folder map (ECB from the class diagram)
```
app/src/main/java/com/docucare/app/
├── DocuCareApp.java          Application: theme, notification channel, daily alarm
├── model/      ENTITY        Document (abstract), IdentityDocument, Warranty, Reminder,
│                             Renewal, RequiredItem, HistoryRecord, User
├── controller/ CONTROL       LoginController, DocumentController, ReminderController,
│                             RenewalController, Session (lock state)
├── data/                     DocuCareDatabase (SQLite = "Database" boundary), PrefsManager (SharedPreferences)
├── notify/                   NotificationService, ReminderReceiver, BootReceiver
├── ui/         BOUNDARY      BaseActivity, LoginActivity, MainActivity, AddEditDocumentActivity,
│                             DocumentDetailActivity, RenewalActivity, SettingsActivity,
│                             DocumentAdapter, ChecklistAdapter, StatusStyle
└── util/                     DateUtils, FileUtils
```

## Where each MAD topic is used
| Topic | Where |
|---|---|
| Hello world / first layout, setContentView | every Activity's `onCreate` |
| Views & ViewGroups | TextView, Button, EditText, Spinner, CheckBox, ImageView inside LinearLayout/ConstraintLayout etc. History rows are Views **created in Java** (`DocumentDetailActivity.showHistory`) |
| LinearLayout (vertical + horizontal + weights) | `activity_add_edit_document.xml`, summary boxes in `activity_main.xml` |
| RelativeLayout | root of `activity_main.xml` (FAB pinned bottom-end, list `layout_below`) |
| ConstraintLayout | `activity_login.xml`, `activity_renewal.xml`, `item_document.xml` |
| FrameLayout | list + empty-state stacked in `activity_main.xml` |
| GridLayout | PIN keypad in `activity_login.xml` |
| TableLayout | details table in `activity_document_detail.xml` |
| ScrollView | form, detail, settings |
| Activity lifecycle | `BaseActivity` logs every callback (Logcat tag **Lifecycle**) and implements auto-lock using onStart/onStop; `MainActivity.onResume` reloads data; `LoginActivity` starts/cancels its timer in onResume/onPause |
| Data management in lifecycle | `onSaveInstanceState` in LoginActivity + AddEditDocumentActivity (rotation); `onPause` saves form **draft** to SharedPreferences (survives app being killed) |
| Multiple activities | 6 Activities, all registered in `AndroidManifest.xml` |
| Explicit intents + extras | List → Detail (`EXTRA_DOC_ID`), Detail → Edit / Renewal, Login → Main |
| Implicit intents | Pick scan (`OpenDocument` = ACTION_OPEN_DOCUMENT), open scan (ACTION_VIEW), Share (ACTION_SEND + chooser), Add to calendar (ACTION_INSERT), open phone notification settings |
| Intent filters | LAUNCHER (LoginActivity); **ACTION_SEND image/\*, application/pdf** → "Save to DocuCare" appears in Gallery's share sheet; BOOT_COMPLETED receiver |
| SharedPreferences | `PrefsManager`: name, hashed PIN, failed attempts, lock time, settings, draft |
| Extra: SQLite | `DocuCareDatabase` (5 tables, foreign keys, cascade delete) |
| Extra: RecyclerView | document list, renewal checklist |
| Extra: Notifications + AlarmManager + BroadcastReceiver | daily reminder check, notification opens the document |
| Extra: runtime permission | POST_NOTIFICATIONS (Android 13+) via Activity Result API |
| Extra: FileProvider | sharing / opening privately stored scans |

## Demo script (viva)
1. Create PIN → add a CNIC expiring in ~20 days with "30 days before" reminder → status **Expiring Soon**.
2. Settings → **Check reminders now** → notification appears → tap it → opens the document.
3. Start renewal → tick items → progress bar → Complete → pick new expiry → status **Active**, history row added.
4. Wrong PIN 3× → 30 s lock. Rotate on the form → dates stay. Press Home mid-form, kill app, reopen + → draft restored.
5. Open Gallery → share a photo → **Save to DocuCare** → form opens with the scan attached.
6. Logcat filter `Lifecycle` while rotating / pressing Home.
