package com.docucare.app.controller;

import android.content.Context;

import com.docucare.app.data.DocuCareDatabase;
import com.docucare.app.data.PrefsManager;
import com.docucare.app.model.Document;
import com.docucare.app.model.HistoryRecord;
import com.docucare.app.notify.NotificationService;
import com.docucare.app.util.FileUtils;

import java.util.ArrayList;
import java.util.List;

/** CONTROL class for DocumentScreen (FR2, FR3, FR5, FR10). */
public class DocumentController {

    private final Context context;
    private final DocuCareDatabase db;
    private final PrefsManager prefs;
    private final ReminderController reminderController;

    public DocumentController(Context context) {
        this.context = context.getApplicationContext();
        db = DocuCareDatabase.getInstance(context);
        prefs = new PrefsManager(context);
        reminderController = new ReminderController(context);
    }

    /** FR3: both dates picked and expiry strictly after issue. */
    public boolean validate(long issueDate, long expiryDate) {
        return issueDate > 0 && expiryDate > 0 && expiryDate > issueDate;
    }

    /** FR2 + FR6: saves (insert or update) and sets its reminder. */
    public boolean saveDocument(Document doc, int reminderDays) {
        if (!validate(doc.getIssueDate(), doc.getExpiryDate())) return false;
        doc.updateStatus(prefs.getSoonWindow());
        db.saveDocument(doc);
        reminderController.setReminder(doc, reminderDays);
        return true;
    }

    public Document getDocument(long docId) {
        Document d = db.getDocument(docId);
        if (d != null) refreshStatus(d);
        return d;
    }

    /**
     * FR10 search + FR5 status filter.
     * @param statusFilter null = all statuses
     */
    public List<Document> searchDocument(String text, String statusFilter) {
        List<Document> all = db.searchDocuments(text);
        List<Document> result = new ArrayList<>();
        for (Document d : all) {
            refreshStatus(d);
            if (statusFilter == null || statusFilter.equals(d.getStatus())) {
                result.add(d);
            }
        }
        return result;
    }

    /** Status depends on TODAY's date, so we re-check it whenever we load. */
    private void refreshStatus(Document d) {
        String before = d.getStatus();
        d.updateStatus(prefs.getSoonWindow());
        if (!d.getStatus().equals(before)) {
            db.updateStatus(d.getDocId(), d.getStatus());
        }
    }

    public void deleteDocument(Document doc) {
        FileUtils.deleteQuietly(doc.getFilePath());
        NotificationService.cancel(context, doc.getDocId());
        db.deleteDocument(doc.getDocId());
    }

    /** [total, expiringSoon, expired] for the summary boxes on the main screen. */
    public int[] getCounts() {
        int[] counts = new int[3];
        for (Document d : searchDocument(null, null)) {
            counts[0]++;
            if (Document.EXPIRING_SOON.equals(d.getStatus())) counts[1]++;
            if (Document.EXPIRED.equals(d.getStatus())) counts[2]++;
        }
        return counts;
    }

    /** FR10: renewal history of one document. The UI asks the controller, not the database. */
    public List<HistoryRecord> getHistory(long docId) {
        return db.getHistory(docId);
    }
}