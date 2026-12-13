# Design Patterns

DocuCare uses five patterns. Each one solves a real problem in the app.

| Pattern | Category | Classes involved | Problem it solves |
|---------|----------|------------------|-------------------|
| **Singleton** | Creational | `DocuCareDatabase.getInstance()` (`synchronized`) | Every screen and controller must share **one** SQLite connection. Opening a new helper per screen wastes memory and can cause "database is locked" errors. |
| **Factory Method** | Creational | `Document.newOfType(type)` → `IdentityDocument` or `Warranty` | The Add screen only knows the type the user picked in the spinner ("CNIC", "Warranty", …). The factory hides which subclass must be created. |
| **Adapter** | Structural | `DocumentAdapter`, `ChecklistAdapter` (extend `RecyclerView.Adapter`) | Android's `RecyclerView` cannot show a `List<Document>` or `List<RequiredItem>` directly. The adapters convert each model object into a row view. |
| **Observer** | Behavioral | `ChecklistAdapter.OnItemToggleListener`, `DocumentAdapter.OnDocumentClickListener`, `HolidayController.Callback`, `BroadcastReceiver`s | The view must react when the model changes: ticking an item updates `Renewal` and the progress bar refreshes; when the holiday list arrives from the background thread, the renewal screen is notified and redraws the card. |
| **Polymorphism instead of a type switch** (Strategy-like) | Behavioral | `Document.getRequiredItems()` overridden in `IdentityDocument` (lookup map) and `Warranty` | Each document type needs a different renewal checklist without `if/else` on the type in the controller. |

## MVC

| Layer | DocuCare |
|-------|----------|
| Model | `model/` entities + `data/` (SQLite, SharedPreferences, REST API) |
| View | Activities and XML layouts in `ui/` and `res/layout` |
| Controller | `controller/` classes; activities only collect input and call a controller |

Example of the Observer flow (renewal screen):

```java
adapter = new ChecklistAdapter(renewal.getItems(), (item, checked) -> {
    renewalController.collectItem(renewal, item, checked); // model + database change
    showProgress();                                         // view reacts
});
```

## Singleton example

```java
public static synchronized DocuCareDatabase getInstance(Context context) {
    if (instance == null) {
        instance = new DocuCareDatabase(context.getApplicationContext());
    }
    return instance;
}
```

`synchronized` makes the lazy creation thread-safe: the reminder receiver (background) and an
activity (UI thread) can never create two instances at the same time.
