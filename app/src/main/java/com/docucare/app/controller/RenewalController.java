package com.docucare.app.controller;

import android.content.Context;

import com.docucare.app.data.DocuCareDatabase;
import com.docucare.app.data.PrefsManager;
import com.docucare.app.exception.InvalidRenewalException;
import com.docucare.app.model.Document;
import com.docucare.app.model.HistoryRecord;
import com.docucare.app.model.Renewal;
import com.docucare.app.model.RequiredItem;
import com.docucare.app.notify.NotificationService;
import com.docucare.app.util.DateUtils;

import java.util.logging.Level;
import java.util.logging.Logger;

/** CONTROL class for RenewalScreen (FR8, FR9). */
public class RenewalController {

    private static final Logger LOG = Logger.getLogger(RenewalController.class.getName());

    private final Context context;
    private final DocuCareDatabase db;
    private final PrefsManager prefs;
    private final ReminderController reminderController;

    public RenewalController(Context context) {
        this.context = context.getApplicationContext();
        db = DocuCareDatabase.getInstance(context);
        prefs = new PrefsManager(context);
        reminderController = new ReminderController(context);
    }

    /** Starts a renewal (or returns the one already running). Status -> Under Renewal. */
    public Renewal startRenewal(Document doc) {
        Renewal existing = db.getActiveRenewal(doc.getDocId());
        if (existing != null) return existing;

        Renewal r = new Renewal();
        r.setDocId(doc.getDocId());
        r.setStartDate(DateUtils.today());
        for (RequiredItem item : doc.getRequiredItems()) {
            r.addItem(item);
        }
        db.insertRenewal(r);

        doc.setStatus(Document.UNDER_RENEWAL);
        db.updateStatus(doc.getDocId(), Document.UNDER_RENEWAL);
        return r;
    }

    public Renewal getActiveRenewal(long docId) {
        return db.getActiveRenewal(docId);
    }

    /** FR9: tick / untick an item. Returns the new progress %. */
    public int collectItem(Renewal r, RequiredItem item, boolean collected) {
        item.setCollected(collected);
        db.setItemCollected(item.getItemId(), collected);
        return r.getProgress();
    }

    public RequiredItem addCustomItem(Renewal r, String name) {
        RequiredItem item = new RequiredItem(name);
        item.setRenewalId(r.getRenewalId());
        db.insertItem(item);
        r.addItem(item);
        return item;
    }

    /** New expiry must be later than both the old expiry and today. */
    public boolean isValidNewExpiry(Document doc, long newExpiry) {
        return newExpiry > doc.getExpiryDate() && newExpiry > DateUtils.today();
    }

    /** Under Renewal -> Active. Saves a HistoryRecord and resets the reminder. */
    public boolean completeRenewal(Document doc, Renewal r, long newExpiry) {
        if (!isValidNewExpiry(doc, newExpiry)) {
            LOG.warning("Renewal rejected: new expiry is not after the old expiry and today");
            return false;
        }

        int reminderDays = reminderController.getReminderDays(doc.getDocId());

        HistoryRecord record;
        try {
            record = doc.renew(newExpiry);   // status becomes Active
        } catch (InvalidRenewalException e) {
            LOG.log(Level.WARNING, "Renewal rejected for document " + doc.getDocId(), e);
            return false;
        }
        db.insertHistory(record);
        doc.updateStatus(prefs.getSoonWindow());
        db.saveDocument(doc);
        db.setRenewalStatus(r.getRenewalId(), Renewal.COMPLETED);

        reminderController.setReminder(doc, reminderDays);
        NotificationService.cancel(context, doc.getDocId());
        LOG.info("Renewal completed for document " + doc.getDocId());
        return true;
    }

    public void cancelRenewal(Document doc, Renewal r) {
        db.deleteRenewal(r.getRenewalId());
        doc.setStatus(Document.ACTIVE);
        doc.updateStatus(prefs.getSoonWindow());
        db.updateStatus(doc.getDocId(), doc.getStatus());
    }
}