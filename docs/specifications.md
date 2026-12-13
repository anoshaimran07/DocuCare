# Specifications: Preconditions, Postconditions and Invariants

Checks are written in code: a broken **precondition** throws an exception; **postconditions**
and **invariants** are checked with `assert` (assertions are enabled when the JUnit tests run).

| # | Method | Precondition (checked) | Postcondition / invariant | Test |
|---|--------|------------------------|---------------------------|------|
| 1 | `Document.renew(newExpiry)` | `newExpiry > expiryDate`, otherwise `InvalidRenewalException` | `expiryDate == newExpiry` and `status == Active` | TC09, TC32, TC33 |
| 2 | `Document.updateStatus(soonWindowDays)` | `soonWindowDays >= 0`, otherwise `IllegalArgumentException` | status is one of Active / Expiring Soon / Expired (Under Renewal is kept) | TC01–TC07, TC31 |
| 3 | `Renewal.addItem(item)` / `getProgress()` / `getCollectedCount()` | `item != null` | **Invariant:** `0 ≤ progress ≤ 100` and `collected ≤ items.size()` | TC11–TC13, TC34, TC35 |
| 4 | `RequiredItem(name)` | name not null or blank (added test-first) | name is stored trimmed | TC36 |
| 5 | `HolidayController.loadUpcoming(limit, cb)` | `limit > 0` | callback always runs on the UI thread | manual M12, M13 |
| 6 | `LoginController.changePin(old, new)` | old PIN correct, new PIN matches `PIN_PATTERN` (`\d{4}`) | only a salted hash is stored | TC18–TC22 |

## Example

```java
public HistoryRecord renew(long newExpiry) {
    if (newExpiry <= expiryDate) {                                   // precondition
        throw new InvalidRenewalException("New expiry must be after the current expiry");
    }
    HistoryRecord record = new HistoryRecord();
    ...
    expiryDate = newExpiry;
    status = ACTIVE;
    assert expiryDate == newExpiry && ACTIVE.equals(status);          // postcondition
    return record;
}
```

```java
public int getProgress() {
    if (items.isEmpty()) {
        return 0;
    }
    int progress = getCollectedCount() * FULL_PERCENT / items.size();
    assert progress >= 0 && progress <= FULL_PERCENT;                // invariant
    return progress;
}
```
