# Error Handling and Logging

## Custom exceptions (`com.docucare.app.exception`)

| Exception | Type | Thrown by | Handled by |
|-----------|------|-----------|------------|
| `InvalidRenewalException` | unchecked (extends `IllegalArgumentException`) | `Document.renew()` when the new expiry is not later than the old one | `RenewalController.completeRenewal()` catches it, logs a WARNING and returns `false`; the screen shows "New expiry must be after the old one" |
| `HolidayApiException` | checked | `HolidayApi.fetchHolidays()` when there is no connection or the API answers with an HTTP error (wraps the `IOException`) | `HolidayController` catches it, logs a WARNING and loads the saved JSON file instead (offline mode) |

## No empty catch blocks

Every `catch` either handles the problem, logs it or rethrows it:

| Where | What happens |
|-------|--------------|
| `HolidayController` | API error → WARNING + read cache; bad JSON → SEVERE + skip that year; file error → WARNING |
| `RenewalController.completeRenewal` | `InvalidRenewalException` → WARNING, return `false` |
| `SettingsActivity.openNotificationSettings` | `ActivityNotFoundException` → WARNING + toast (was an empty catch before) |
| `FileUtils.copyToPrivateStorage` | `IOException`/`SecurityException` → WARNING, return `null` |
| `DocumentDetailActivity.startSafely` | `ActivityNotFoundException` → toast "No app found" |
| `PrefsManager` (SHA-256 PIN hashing) | hashing error → rethrown as `IllegalStateException` |

## Logging

`java.util.logging.Logger` is used (on Android its output appears in Logcat). `System.out.println` is not used.

| Level | Example |
|-------|---------|
| INFO | `Holidays downloaded for Hijri year 1448`, `Renewal completed for document 3` |
| WARNING | `API not available, using saved file for 1448`, `Renewal rejected for document 3` |
| SEVERE | `Holiday data for 1448 could not be read` |

```java
private static final Logger LOG = Logger.getLogger(HolidayController.class.getName());
...
} catch (HolidayApiException e) {
    LOG.log(Level.WARNING, "API not available, using saved file for " + y, e);
    json = loadFromFile(file);
    fromCache = true;
}
```
