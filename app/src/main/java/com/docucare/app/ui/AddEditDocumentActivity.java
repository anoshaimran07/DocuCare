package com.docucare.app.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.docucare.app.R;
import com.docucare.app.controller.DocumentController;
import com.docucare.app.controller.ReminderController;
import com.docucare.app.data.PrefsManager;
import com.docucare.app.model.Document;
import com.docucare.app.model.IdentityDocument;
import com.docucare.app.model.Warranty;
import com.docucare.app.util.DateUtils;
import com.docucare.app.util.FileUtils;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.File;
import java.util.Calendar;

/**
 * BOUNDARY "DocumentScreen" — the ADD / EDIT form (FR2, FR3, FR4, FR6).
 *
 * This screen can be opened in 3 ways (3 kinds of Intent):
 *   1. From the + button          -> explicit Intent, empty form
 *   2. From Edit on detail screen -> explicit Intent with EXTRA_DOC_ID
 *   3. From another app's Share   -> IMPLICIT Intent ACTION_SEND, matched by
 *                                    the intent-filter in AndroidManifest.xml
 *
 * Lifecycle data management here:
 *   - onSaveInstanceState / savedInstanceState: keep picked dates + attachment on rotation
 *     (EditTexts and Spinners with an id save their own text/selection automatically)
 *   - onPause: save an unsaved DRAFT into SharedPreferences, so even if Android kills
 *     the app, the form comes back next time.
 */
public class AddEditDocumentActivity extends BaseActivity {

    public static final String EXTRA_DOC_ID = "doc_id";

    private static final String STATE_ISSUE = "issue";
    private static final String STATE_EXPIRY = "expiry";
    private static final String STATE_FILE = "file";
    private static final int DEFAULT_REMINDER_POS = 2; // "30 days before"
    /** Optional "last four digits" field must be exactly 4 digits. */
    private static final String LAST_FOUR_PATTERN = "\\d{4}";

    private DocumentController controller;
    private ReminderController reminderController;
    private PrefsManager prefs;

    private long editingDocId = 0;     // 0 = adding a new document
    private String originalStatus;     // keep "Under Renewal" when editing
    private String originalFilePath;
    private long issueDate = 0, expiryDate = 0;
    private String filePath;
    private boolean saved = false;

    private Spinner spType, spReminder;
    private TextInputLayout tilTitle, tilLastFour, tilProduct;
    private TextInputEditText etTitle, etLastFour, etProduct, etShop, etNotes;
    private View groupIdentity, groupWarranty;
    private Button btnIssue, btnExpiry, btnRemoveScan, btnAttach;
    private TextView tvDateError, tvAttachment;
    private ImageView ivPreview;

    private String[] types;
    private int[] reminderValues;

    /**
     * Activity Result API + IMPLICIT intent (ACTION_OPEN_DOCUMENT under the hood):
     * we don't name an app, Android shows Files / Gallery / Drive and the user picks.
     */
    private final ActivityResultLauncher<String[]> pickScan =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) attachFrom(uri);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit_document);

        controller = new DocumentController(this);
        reminderController = new ReminderController(this);
        prefs = new PrefsManager(this);
        types = getResources().getStringArray(R.array.doc_types);
        reminderValues = getResources().getIntArray(R.array.reminder_values);

        bindViews();
        setListeners();

        editingDocId = getIntent().getLongExtra(EXTRA_DOC_ID, 0);
        if (editingDocId != 0) setTitle(R.string.title_edit_document);

        if (savedInstanceState != null) {
            // Coming back after rotation: restore what Android doesn't restore for us
            issueDate = savedInstanceState.getLong(STATE_ISSUE);
            expiryDate = savedInstanceState.getLong(STATE_EXPIRY);
            filePath = savedInstanceState.getString(STATE_FILE);
            if (editingDocId != 0) loadOriginalInfo();
        } else if (editingDocId != 0) {
            fillFromDocument();
        } else if (Intent.ACTION_SEND.equals(getIntent().getAction())) {
            handleSharedFile();
        } else {
            spReminder.setSelection(DEFAULT_REMINDER_POS);
            restoreDraftIfAny();
        }

        showFieldsForType();
        updateDateButtons();
        updateAttachmentUi();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_ISSUE, issueDate);
        outState.putLong(STATE_EXPIRY, expiryDate);
        outState.putString(STATE_FILE, filePath);
    }

    /** LIFECYCLE: the user is leaving this screen (Home, Back, phone call…). */
    @Override
    protected void onPause() {
        super.onPause();
        if (editingDocId == 0 && !saved && formHasContent()) {
            prefs.saveDraft(readDraft());
        }
    }

    // ------------------------------------------------------------------
    // Setup
    // ------------------------------------------------------------------

    private void bindViews() {
        spType = findViewById(R.id.spType);
        spReminder = findViewById(R.id.spReminder);
        tilTitle = findViewById(R.id.tilTitle);
        tilLastFour = findViewById(R.id.tilLastFour);
        tilProduct = findViewById(R.id.tilProduct);
        etTitle = findViewById(R.id.etTitle);
        etLastFour = findViewById(R.id.etLastFour);
        etProduct = findViewById(R.id.etProduct);
        etShop = findViewById(R.id.etShop);
        etNotes = findViewById(R.id.etNotes);
        groupIdentity = findViewById(R.id.groupIdentity);
        groupWarranty = findViewById(R.id.groupWarranty);
        btnIssue = findViewById(R.id.btnIssueDate);
        btnExpiry = findViewById(R.id.btnExpiryDate);
        btnAttach = findViewById(R.id.btnAttach);
        btnRemoveScan = findViewById(R.id.btnRemoveScan);
        tvDateError = findViewById(R.id.tvDateError);
        tvAttachment = findViewById(R.id.tvAttachment);
        ivPreview = findViewById(R.id.ivPreview);
    }

    private void setListeners() {
        spType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showFieldsForType();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        btnIssue.setOnClickListener(v -> pickDate(true));
        btnExpiry.setOnClickListener(v -> pickDate(false));
        btnAttach.setOnClickListener(v -> pickScan.launch(new String[]{"image/*", "application/pdf"}));
        btnRemoveScan.setOnClickListener(v -> {
            if (filePath != null && !filePath.equals(originalFilePath)) FileUtils.deleteQuietly(filePath);
            filePath = null;
            updateAttachmentUi();
        });
        findViewById(R.id.btnSave).setOnClickListener(v -> submitForm());
    }

    private boolean isWarranty() {
        return Document.TYPE_WARRANTY.equals(types[spType.getSelectedItemPosition()]);
    }

    /** VIEW visibility: show the fields that belong to the chosen type. */
    private void showFieldsForType() {
        boolean warranty = isWarranty();
        groupWarranty.setVisibility(warranty ? View.VISIBLE : View.GONE);
        groupIdentity.setVisibility(warranty ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------
    // Filling the form
    // ------------------------------------------------------------------

    private void loadOriginalInfo() {
        Document d = controller.getDocument(editingDocId);
        if (d != null) {
            originalStatus = d.getStatus();
            originalFilePath = d.getFilePath();
        }
    }

    private void fillFromDocument() {
        Document d = controller.getDocument(editingDocId);
        if (d == null) {
            finish();
            return;
        }
        originalStatus = d.getStatus();
        originalFilePath = d.getFilePath();

        spType.setSelection(indexOfType(d.getType()));
        etTitle.setText(d.getTitle());
        if (d instanceof IdentityDocument) {
            etLastFour.setText(((IdentityDocument) d).getLastFourDigits());
        } else if (d instanceof Warranty) {
            etProduct.setText(((Warranty) d).getProductName());
            etShop.setText(((Warranty) d).getShopName());
        }
        etNotes.setText(d.getNotes());
        issueDate = d.getIssueDate();
        expiryDate = d.getExpiryDate();
        filePath = d.getFilePath();
        spReminder.setSelection(indexOfReminder(reminderController.getReminderDays(editingDocId)));
    }

    /** IMPLICIT intent received: another app shared an image/PDF with us. */
    @SuppressWarnings("deprecation")
    private void handleSharedFile() {
        spReminder.setSelection(DEFAULT_REMINDER_POS);
        Uri uri = getIntent().getParcelableExtra(Intent.EXTRA_STREAM);
        if (uri != null) {
            attachFrom(uri);
            Toast.makeText(this, R.string.file_attached_shared, Toast.LENGTH_SHORT).show();
        }
    }

    private void restoreDraftIfAny() {
        PrefsManager.Draft d = prefs.loadDraft();
        if (d == null) return;
        spType.setSelection(d.typePosition);
        etTitle.setText(d.title);
        etLastFour.setText(d.lastFour);
        etProduct.setText(d.product);
        etShop.setText(d.shop);
        etNotes.setText(d.notes);
        issueDate = d.issueDate;
        expiryDate = d.expiryDate;
        spReminder.setSelection(d.reminderPosition);
        filePath = (d.filePath != null && new File(d.filePath).exists()) ? d.filePath : null;

        Snackbar.make(findViewById(R.id.rootScroll), R.string.draft_restored, Snackbar.LENGTH_LONG)
                .setAction(R.string.discard, v -> clearForm())
                .show();
    }

    private void clearForm() {
        prefs.clearDraft();
        FileUtils.deleteQuietly(filePath);
        spType.setSelection(0);
        etTitle.setText("");
        etLastFour.setText("");
        etProduct.setText("");
        etShop.setText("");
        etNotes.setText("");
        spReminder.setSelection(DEFAULT_REMINDER_POS);
        issueDate = expiryDate = 0;
        filePath = null;
        updateDateButtons();
        updateAttachmentUi();
    }

    private PrefsManager.Draft readDraft() {
        PrefsManager.Draft d = new PrefsManager.Draft();
        d.typePosition = spType.getSelectedItemPosition();
        d.title = text(etTitle);
        d.lastFour = text(etLastFour);
        d.product = text(etProduct);
        d.shop = text(etShop);
        d.notes = text(etNotes);
        d.issueDate = issueDate;
        d.expiryDate = expiryDate;
        d.reminderPosition = spReminder.getSelectedItemPosition();
        d.filePath = filePath;
        return d;
    }

    private boolean formHasContent() {
        return !text(etTitle).isEmpty() || !text(etProduct).isEmpty()
                || issueDate > 0 || expiryDate > 0 || filePath != null;
    }

    // ------------------------------------------------------------------
    // Dates + attachment
    // ------------------------------------------------------------------

    private void pickDate(boolean isIssue) {
        Calendar c = Calendar.getInstance();
        long current = isIssue ? issueDate : expiryDate;
        if (current > 0) c.setTimeInMillis(current);

        new DatePickerDialog(this, (view, year, month, day) -> {
            long picked = DateUtils.fromYmd(year, month, day);
            if (isIssue) issueDate = picked;
            else expiryDate = picked;
            updateDateButtons();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateDateButtons() {
        btnIssue.setText(issueDate > 0 ? DateUtils.format(issueDate) : getString(R.string.pick_date));
        btnExpiry.setText(expiryDate > 0 ? DateUtils.format(expiryDate) : getString(R.string.pick_date));
        tvDateError.setVisibility(View.GONE);
    }

    private void attachFrom(Uri uri) {
        String copy = FileUtils.copyToPrivateStorage(this, uri);
        if (copy == null) {
            Toast.makeText(this, R.string.file_copy_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        if (filePath != null && !filePath.equals(originalFilePath)) FileUtils.deleteQuietly(filePath);
        filePath = copy;
        updateAttachmentUi();
    }

    private void updateAttachmentUi() {
        boolean has = filePath != null;
        tvAttachment.setText(has ? new File(filePath).getName() : getString(R.string.no_scan));
        btnAttach.setText(has ? R.string.change_scan : R.string.attach_scan);
        btnRemoveScan.setVisibility(has ? View.VISIBLE : View.GONE);
        Bitmap thumb = has && FileUtils.isImage(filePath) ? loadThumbnail(filePath, 200) : null;
        if (thumb != null) ivPreview.setImageBitmap(thumb);
        else ivPreview.setImageResource(R.drawable.ic_file);
    }

    /** Decodes a SMALL version of the photo so a 12 MP scan doesn't eat all memory. */
    static Bitmap loadThumbnail(String path, int targetPx) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, o);
        int sample = 1;
        while (o.outWidth / (sample * 2) >= targetPx && o.outHeight / (sample * 2) >= targetPx) {
            sample *= 2;
        }
        o.inJustDecodeBounds = false;
        o.inSampleSize = sample;
        return BitmapFactory.decodeFile(path, o);
    }

    // ------------------------------------------------------------------
    // Save
    // ------------------------------------------------------------------


    /** submitForm() from the class diagram: validate -> build Document -> save. */
    private void submitForm() {
        if (!validateForm()) {
            return;
        }
        Document doc = buildDocument();
        int reminderDays = reminderValues[spReminder.getSelectedItemPosition()];
        if (controller.saveDocument(doc, reminderDays)) {
            onDocumentSaved();
        }
    }

    /** Checks every field and shows all errors at once. True only if the form is valid. */
    private boolean validateForm() {
        clearFieldErrors();
        boolean ok = validateTitle();
        ok &= isWarranty() ? validateWarrantyFields() : validateIdentityFields();
        ok &= validateDates();
        return ok;
    }

    private void clearFieldErrors() {
        tilTitle.setError(null);
        tilLastFour.setError(null);
        tilProduct.setError(null);
    }

    private boolean validateTitle() {
        if (text(etTitle).isEmpty()) {
            tilTitle.setError(getString(R.string.err_title));
            return false;
        }
        return true;
    }

    private boolean validateWarrantyFields() {
        if (text(etProduct).isEmpty()) {
            tilProduct.setError(getString(R.string.err_product));
            return false;
        }
        return true;
    }

    private boolean validateIdentityFields() {
        String last4 = text(etLastFour);
        if (!last4.isEmpty() && !last4.matches(LAST_FOUR_PATTERN)) {
            tilLastFour.setError(getString(R.string.err_last_four));
            return false;
        }
        return true;
    }

    /** FR3: both dates picked and expiry after issue. */
    private boolean validateDates() {
        if (issueDate == 0 || expiryDate == 0) {
            showDateError(R.string.err_dates_missing);
            return false;
        }
        if (!controller.validate(issueDate, expiryDate)) {
            showDateError(R.string.err_dates_order);
            return false;
        }
        return true;
    }

    /** Copies the form fields into the right Document subclass (Factory). */
    private Document buildDocument() {
        Document doc = Document.newOfType(types[spType.getSelectedItemPosition()]);
        doc.setDocId(editingDocId);
        doc.setTitle(text(etTitle));
        doc.setIssueDate(issueDate);
        doc.setExpiryDate(expiryDate);
        doc.setNotes(text(etNotes));
        doc.setFilePath(filePath);
        if (Document.UNDER_RENEWAL.equals(originalStatus)) doc.setStatus(Document.UNDER_RENEWAL);
        if (doc instanceof IdentityDocument) {
            ((IdentityDocument) doc).setLastFourDigits(text(etLastFour));
        } else {
            ((Warranty) doc).setProductName(text(etProduct));
            ((Warranty) doc).setShopName(text(etShop));
        }
        return doc;
    }

    private void onDocumentSaved() {
        if (originalFilePath != null && !originalFilePath.equals(filePath)) {
            FileUtils.deleteQuietly(originalFilePath); // old scan replaced or removed
        }
        saved = true;
        prefs.clearDraft();
        Toast.makeText(this, R.string.saved, Toast.LENGTH_SHORT).show();
        finish();
    }

    private void showDateError(int msg) {
        tvDateError.setText(msg);
        tvDateError.setVisibility(View.VISIBLE);
    }

    private int indexOfType(String type) {
        for (int i = 0; i < types.length; i++) if (types[i].equals(type)) return i;
        return 0;
    }

    private int indexOfReminder(int days) {
        for (int i = 0; i < reminderValues.length; i++) if (reminderValues[i] == days) return i;
        return reminderValues.length - 1; // "No reminder"
    }

    private static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
