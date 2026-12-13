# Concurrency

## Concurrent feature: background download of upcoming holidays

Android does not allow network calls on the UI (main) thread – the app would freeze and
Android throws `NetworkOnMainThreadException`. `HolidayController` therefore runs the download
on a background worker:

1. The renewal screen calls `loadUpcoming(3, callback)` on the UI thread.
2. The work is queued on a **single-thread `ExecutorService`** (a worker queue).
3. On the worker thread: call the AlAdhan API, save the answer to `holidays_<year>.json`,
   or read that file when the phone is offline, then parse it.
4. The result is handed back with `Handler(Looper.getMainLooper()).post(...)`, so the callback
   always runs on the UI thread, the only thread allowed to touch views.

Other concurrent parts: `AlarmManager` fires `ReminderReceiver` once a day in the background,
and `BootReceiver` reschedules the alarm after a restart.

## How race conditions are avoided

| Shared data | Risk | Protection |
|-------------|------|-----------|
| Holiday JSON files | Two renewal screens opened quickly could write and read the same file at the same time | All file access is inside `synchronized (FILE_LOCK)`, one static lock object; the single-thread executor also runs one job at a time |
| Database connection | Receiver thread and UI thread could both create the helper | `DocuCareDatabase.getInstance()` is `synchronized` (thread-safe Singleton); SQLiteOpenHelper serialises writes |
| Views | Updating a view from a worker thread crashes the app | Results are posted to the main thread; the callback also checks `isFinishing()` |
| Result list | Worker builds the list while the UI could read it | The worker builds a new list and only passes a finished copy to the UI (no shared mutable list) |

```java
private void saveToFile(File file, String json) {
    synchronized (FILE_LOCK) {
        try (Writer out = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            out.write(json);
        } catch (IOException e) {
            LOG.log(Level.WARNING, "Could not save " + file.getName(), e);
        }
    }
}
```
