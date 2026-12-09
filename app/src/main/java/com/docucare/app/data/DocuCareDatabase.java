package com.docucare.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.docucare.app.model.Document;
import com.docucare.app.model.HistoryRecord;
import com.docucare.app.model.IdentityDocument;
import com.docucare.app.model.Reminder;
import com.docucare.app.model.Renewal;
import com.docucare.app.model.RequiredItem;
import com.docucare.app.model.Warranty;

import java.util.ArrayList;
import java.util.List;

/**
 * BOUNDARY "Database" from the class diagram.
 *
 * SQLiteOpenHelper creates the database file the first time (onCreate)
 * and gives us getReadableDatabase() / getWritableDatabase().
 * All data stays on the phone (NFR2, NFR5).
 *
 * Tables: documents, reminders, renewals, required_items, history
 */
public class DocuCareDatabase extends SQLiteOpenHelper {

    private static final String DB_NAME = "docucare.db";
    private static final int DB_VERSION = 1;

    // ---- table + column names ----
    private static final String T_DOCS = "documents";
    private static final String T_REMINDERS = "reminders";
    private static final String T_RENEWALS = "renewals";
    private static final String T_ITEMS = "required_items";
    private static final String T_HISTORY = "history";

    private static DocuCareDatabase instance;

    /** Singleton: the whole app shares ONE database helper. */
    public static synchronized DocuCareDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new DocuCareDatabase(context.getApplicationContext());
        }
        return instance;
    }

    private DocuCareDatabase(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        // Needed so ON DELETE CASCADE works (composition: delete doc -> delete its reminders)
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_DOCS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "category TEXT NOT NULL,"
                + "type TEXT NOT NULL,"
                + "title TEXT NOT NULL,"
                + "issue_date INTEGER,"
                + "expiry_date INTEGER NOT NULL,"
                + "status TEXT,"
                + "file_path TEXT,"
                + "notes TEXT,"
                + "last_four TEXT,"
                + "product_name TEXT,"
                + "shop_name TEXT)");

        db.execSQL("CREATE TABLE " + T_REMINDERS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "doc_id INTEGER NOT NULL REFERENCES " + T_DOCS + "(id) ON DELETE CASCADE,"
                + "days_before INTEGER,"
                + "reminder_date INTEGER,"
                + "is_sent INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_RENEWALS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "doc_id INTEGER NOT NULL REFERENCES " + T_DOCS + "(id) ON DELETE CASCADE,"
                + "start_date INTEGER,"
                + "status TEXT)");

        db.execSQL("CREATE TABLE " + T_ITEMS + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "renewal_id INTEGER NOT NULL REFERENCES " + T_RENEWALS + "(id) ON DELETE CASCADE,"
                + "name TEXT,"
                + "is_collected INTEGER DEFAULT 0)");

        db.execSQL("CREATE TABLE " + T_HISTORY + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "doc_id INTEGER NOT NULL REFERENCES " + T_DOCS + "(id) ON DELETE CASCADE,"
                + "old_expiry INTEGER,"
                + "new_expiry INTEGER,"
                + "renewed_on INTEGER)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 1 only. If you add a column later, bump DB_VERSION and migrate here.
        db.execSQL("DROP TABLE IF EXISTS " + T_HISTORY);
        db.execSQL("DROP TABLE IF EXISTS " + T_ITEMS);
        db.execSQL("DROP TABLE IF EXISTS " + T_RENEWALS);
        db.execSQL("DROP TABLE IF EXISTS " + T_REMINDERS);
        db.execSQL("DROP TABLE IF EXISTS " + T_DOCS);
        onCreate(db);
    }

    // =====================================================================
    // DOCUMENTS
    // =====================================================================

    /** Insert if docId == 0, otherwise update. Returns the document id. */
    public long saveDocument(Document doc) {
        ContentValues v = new ContentValues();
        v.put("category", doc.getCategory());
        v.put("type", doc.getType());
        v.put("title", doc.getTitle());
        v.put("issue_date", doc.getIssueDate());
        v.put("expiry_date", doc.getExpiryDate());
        v.put("status", doc.getStatus());
        v.put("file_path", doc.getFilePath());
        v.put("notes", doc.getNotes());
        if (doc instanceof IdentityDocument) {
            v.put("last_four", ((IdentityDocument) doc).getLastFourDigits());
        } else if (doc instanceof Warranty) {
            v.put("product_name", ((Warranty) doc).getProductName());
            v.put("shop_name", ((Warranty) doc).getShopName());
        }

        SQLiteDatabase db = getWritableDatabase();
        if (doc.getDocId() == 0) {
            long id = db.insert(T_DOCS, null, v);
            doc.setDocId(id);
            return id;
        } else {
            db.update(T_DOCS, v, "id = ?", new String[]{String.valueOf(doc.getDocId())});
            return doc.getDocId();
        }
    }

    public Document getDocument(long docId) {
        Cursor c = getReadableDatabase().query(T_DOCS, null, "id = ?",
                new String[]{String.valueOf(docId)}, null, null, null);
        Document d = null;
        if (c.moveToFirst()) {
            d = readDocument(c);
            for (Reminder r : getReminders(docId)) d.addReminder(r);
        }
        c.close();
        return d;
    }

    /** All documents, soonest expiry first. */
    public List<Document> getAllDocuments() {
        return queryDocuments(null, null);
    }

    /** FR10 search: matches title, type, product or shop name. */
    public List<Document> searchDocuments(String text) {
        if (text == null || text.trim().isEmpty()) return getAllDocuments();
        String like = "%" + text.trim() + "%";
        return queryDocuments(
                "title LIKE ? OR type LIKE ? OR product_name LIKE ? OR shop_name LIKE ?",
                new String[]{like, like, like, like});
    }

    private List<Document> queryDocuments(String where, String[] args) {
        List<Document> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_DOCS, null, where, args,
                null, null, "expiry_date ASC");
        while (c.moveToNext()) {
            list.add(readDocument(c));
        }
        c.close();
        return list;
    }

    /** Turns one row of the cursor into the right Document subclass. */
    private Document readDocument(Cursor c) {
        String category = c.getString(c.getColumnIndexOrThrow("category"));
        Document d;
        if (Document.CATEGORY_WARRANTY.equals(category)) {
            Warranty w = new Warranty();
            w.setProductName(c.getString(c.getColumnIndexOrThrow("product_name")));
            w.setShopName(c.getString(c.getColumnIndexOrThrow("shop_name")));
            d = w;
        } else {
            IdentityDocument id = new IdentityDocument();
            id.setLastFourDigits(c.getString(c.getColumnIndexOrThrow("last_four")));
            d = id;
        }
        d.setDocId(c.getLong(c.getColumnIndexOrThrow("id")));
        d.setType(c.getString(c.getColumnIndexOrThrow("type")));
        d.setTitle(c.getString(c.getColumnIndexOrThrow("title")));
        d.setIssueDate(c.getLong(c.getColumnIndexOrThrow("issue_date")));
        d.setExpiryDate(c.getLong(c.getColumnIndexOrThrow("expiry_date")));
        d.setStatus(c.getString(c.getColumnIndexOrThrow("status")));
        d.setFilePath(c.getString(c.getColumnIndexOrThrow("file_path")));
        d.setNotes(c.getString(c.getColumnIndexOrThrow("notes")));
        return d;
    }

    public void updateStatus(long docId, String status) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        getWritableDatabase().update(T_DOCS, v, "id = ?", new String[]{String.valueOf(docId)});
    }

    public void deleteDocument(long docId) {
        // CASCADE removes reminders, renewals, items and history too
        getWritableDatabase().delete(T_DOCS, "id = ?", new String[]{String.valueOf(docId)});
    }

    // =====================================================================
    // REMINDERS
    // =====================================================================

    /** One reminder per document in this version: delete old ones, insert the new one. */
    public void replaceReminder(long docId, Reminder r) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(T_REMINDERS, "doc_id = ?", new String[]{String.valueOf(docId)});
        if (r == null) return;
        ContentValues v = new ContentValues();
        v.put("doc_id", docId);
        v.put("days_before", r.getDaysBefore());
        v.put("reminder_date", r.getReminderDate());
        v.put("is_sent", r.isSent() ? 1 : 0);
        r.setReminderId(db.insert(T_REMINDERS, null, v));
        r.setDocId(docId);
    }

    public List<Reminder> getReminders(long docId) {
        return queryReminders("doc_id = ?", new String[]{String.valueOf(docId)});
    }

    public List<Reminder> getUnsentReminders() {
        return queryReminders("is_sent = 0", null);
    }

    private List<Reminder> queryReminders(String where, String[] args) {
        List<Reminder> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_REMINDERS, null, where, args, null, null, null);
        while (c.moveToNext()) {
            Reminder r = new Reminder();
            r.setReminderId(c.getLong(c.getColumnIndexOrThrow("id")));
            r.setDocId(c.getLong(c.getColumnIndexOrThrow("doc_id")));
            r.setDaysBefore(c.getInt(c.getColumnIndexOrThrow("days_before")));
            r.setReminderDate(c.getLong(c.getColumnIndexOrThrow("reminder_date")));
            r.setSent(c.getInt(c.getColumnIndexOrThrow("is_sent")) == 1);
            list.add(r);
        }
        c.close();
        return list;
    }

    public void markReminderSent(long reminderId) {
        ContentValues v = new ContentValues();
        v.put("is_sent", 1);
        getWritableDatabase().update(T_REMINDERS, v, "id = ?", new String[]{String.valueOf(reminderId)});
    }

    // =====================================================================
    // RENEWALS + REQUIRED ITEMS
    // =====================================================================

    public long insertRenewal(Renewal r) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues v = new ContentValues();
        v.put("doc_id", r.getDocId());
        v.put("start_date", r.getStartDate());
        v.put("status", r.getStatus());
        long id = db.insert(T_RENEWALS, null, v);
        r.setRenewalId(id);
        for (RequiredItem item : r.getItems()) {
            item.setRenewalId(id);
            insertItem(item);
        }
        return id;
    }

    public long insertItem(RequiredItem item) {
        ContentValues v = new ContentValues();
        v.put("renewal_id", item.getRenewalId());
        v.put("name", item.getName());
        v.put("is_collected", item.isCollected() ? 1 : 0);
        long id = getWritableDatabase().insert(T_ITEMS, null, v);
        item.setItemId(id);
        return id;
    }

    /** The renewal that is still "In Progress" for this document, or null. */
    public Renewal getActiveRenewal(long docId) {
        Cursor c = getReadableDatabase().query(T_RENEWALS, null,
                "doc_id = ? AND status = ?",
                new String[]{String.valueOf(docId), Renewal.IN_PROGRESS},
                null, null, "id DESC", "1");
        Renewal r = null;
        if (c.moveToFirst()) {
            r = new Renewal();
            r.setRenewalId(c.getLong(c.getColumnIndexOrThrow("id")));
            r.setDocId(docId);
            r.setStartDate(c.getLong(c.getColumnIndexOrThrow("start_date")));
            r.setStatus(c.getString(c.getColumnIndexOrThrow("status")));
        }
        c.close();
        if (r != null) {
            Cursor ic = getReadableDatabase().query(T_ITEMS, null, "renewal_id = ?",
                    new String[]{String.valueOf(r.getRenewalId())}, null, null, "id ASC");
            while (ic.moveToNext()) {
                RequiredItem item = new RequiredItem();
                item.setItemId(ic.getLong(ic.getColumnIndexOrThrow("id")));
                item.setRenewalId(r.getRenewalId());
                item.setName(ic.getString(ic.getColumnIndexOrThrow("name")));
                item.setCollected(ic.getInt(ic.getColumnIndexOrThrow("is_collected")) == 1);
                r.addItem(item);
            }
            ic.close();
        }
        return r;
    }

    public void setItemCollected(long itemId, boolean collected) {
        ContentValues v = new ContentValues();
        v.put("is_collected", collected ? 1 : 0);
        getWritableDatabase().update(T_ITEMS, v, "id = ?", new String[]{String.valueOf(itemId)});
    }

    public void setRenewalStatus(long renewalId, String status) {
        ContentValues v = new ContentValues();
        v.put("status", status);
        getWritableDatabase().update(T_RENEWALS, v, "id = ?", new String[]{String.valueOf(renewalId)});
    }

    public void deleteRenewal(long renewalId) {
        getWritableDatabase().delete(T_RENEWALS, "id = ?", new String[]{String.valueOf(renewalId)});
    }

    // =====================================================================
    // HISTORY
    // =====================================================================

    public void insertHistory(HistoryRecord h) {
        ContentValues v = new ContentValues();
        v.put("doc_id", h.getDocId());
        v.put("old_expiry", h.getOldExpiryDate());
        v.put("new_expiry", h.getNewExpiryDate());
        v.put("renewed_on", h.getRenewedOn());
        h.setRecordId(getWritableDatabase().insert(T_HISTORY, null, v));
    }

    public List<HistoryRecord> getHistory(long docId) {
        List<HistoryRecord> list = new ArrayList<>();
        Cursor c = getReadableDatabase().query(T_HISTORY, null, "doc_id = ?",
                new String[]{String.valueOf(docId)}, null, null, "renewed_on DESC, id DESC");
        while (c.moveToNext()) {
            HistoryRecord h = new HistoryRecord();
            h.setRecordId(c.getLong(c.getColumnIndexOrThrow("id")));
            h.setDocId(docId);
            h.setOldExpiryDate(c.getLong(c.getColumnIndexOrThrow("old_expiry")));
            h.setNewExpiryDate(c.getLong(c.getColumnIndexOrThrow("new_expiry")));
            h.setRenewedOn(c.getLong(c.getColumnIndexOrThrow("renewed_on")));
            list.add(h);
        }
        c.close();
        return list;
    }
}
