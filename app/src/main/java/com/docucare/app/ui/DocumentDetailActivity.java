package com.docucare.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.docucare.app.R;
import com.docucare.app.controller.DocumentController;
import com.docucare.app.data.DocuCareDatabase;
import com.docucare.app.model.Document;
import com.docucare.app.model.HistoryRecord;
import com.docucare.app.model.IdentityDocument;
import com.docucare.app.model.Reminder;
import com.docucare.app.model.Warranty;
import com.docucare.app.util.DateUtils;
import com.docucare.app.util.FileUtils;

import java.util.List;

/**
 * Shows ONE document. This screen is the "Intents showcase":
 *   - Explicit intents:  Edit form, Renewal screen
 *   - Implicit intents:  ACTION_VIEW (open scan in a viewer app),
 *                        ACTION_SEND (share), ACTION_INSERT (calendar app)
 */
public class DocumentDetailActivity extends BaseActivity {

    public static final String EXTRA_DOC_ID = "doc_id";

    private DocumentController controller;
    private long docId;
    private Document doc;

    private TextView tvType, tvTitle, tvStatus, tvDaysLeft, tvIssue, tvExpiry;
    private TextView tvExtra1Label, tvExtra1, tvExtra2, tvReminder, tvNotes;
    private View rowExtra1, rowExtra2, rowNotes, scanSection;
    private ImageView ivScan;
    private Button btnRenewal;
    private LinearLayout historyContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_document_detail);

        controller = new DocumentController(this);
        docId = getIntent().getLongExtra(EXTRA_DOC_ID, 0);

        tvType = findViewById(R.id.tvType);
        tvTitle = findViewById(R.id.tvTitle);
        tvStatus = findViewById(R.id.tvStatus);
        tvDaysLeft = findViewById(R.id.tvDaysLeft);
        tvIssue = findViewById(R.id.tvIssue);
        tvExpiry = findViewById(R.id.tvExpiry);
        tvExtra1Label = findViewById(R.id.tvExtra1Label);
        tvExtra1 = findViewById(R.id.tvExtra1);
        tvExtra2 = findViewById(R.id.tvExtra2);
        tvReminder = findViewById(R.id.tvReminder);
        tvNotes = findViewById(R.id.tvNotes);
        rowExtra1 = findViewById(R.id.rowExtra1);
        rowExtra2 = findViewById(R.id.rowExtra2);
        rowNotes = findViewById(R.id.rowNotes);
        scanSection = findViewById(R.id.scanSection);
        ivScan = findViewById(R.id.ivScan);
        btnRenewal = findViewById(R.id.btnRenewal);
        historyContainer = findViewById(R.id.historyContainer);

        btnRenewal.setOnClickListener(v -> {
            Intent i = new Intent(this, RenewalActivity.class);
            i.putExtra(RenewalActivity.EXTRA_DOC_ID, docId);
            startActivity(i);
        });
        findViewById(R.id.btnOpenScan).setOnClickListener(v -> openScan());
        ivScan.setOnClickListener(v -> openScan());
        findViewById(R.id.btnShare).setOnClickListener(v -> share());
        findViewById(R.id.btnCalendar).setOnClickListener(v -> addToCalendar());
    }

    /** Reload in onResume: the document may have been edited or renewed meanwhile. */
    @Override
    protected void onResume() {
        super.onResume();
        doc = controller.getDocument(docId);
        if (doc == null) {
            finish();
            return;
        }
        showDocument();
    }

    private void showDocument() {
        int color = StatusStyle.colorFor(this, doc.getStatus());

        tvType.setText(doc.getType());
        tvTitle.setText(doc.getTitle());
        tvStatus.setText(doc.getStatus());
        StatusStyle.paintPill(tvStatus, color);
        tvDaysLeft.setText(DateUtils.relative(doc.getDaysLeft()));
        tvDaysLeft.setTextColor(color);
        tvIssue.setText(DateUtils.format(doc.getIssueDate()));
        tvExpiry.setText(DateUtils.format(doc.getExpiryDate()));

        if (doc instanceof IdentityDocument) {
            String last4 = ((IdentityDocument) doc).getLastFourDigits();
            rowExtra1.setVisibility(last4 == null || last4.isEmpty() ? View.GONE : View.VISIBLE);
            tvExtra1Label.setText("Number");
            tvExtra1.setText("••••" + last4);
            rowExtra2.setVisibility(View.GONE);
        } else {
            Warranty w = (Warranty) doc;
            rowExtra1.setVisibility(View.VISIBLE);
            tvExtra1Label.setText(R.string.product_name);
            tvExtra1.setText(w.getProductName());
            boolean hasShop = w.getShopName() != null && !w.getShopName().isEmpty();
            rowExtra2.setVisibility(hasShop ? View.VISIBLE : View.GONE);
            tvExtra2.setText(w.getShopName());
        }

        List<Reminder> reminders = doc.getReminders();
        if (reminders.isEmpty()) {
            tvReminder.setText("Off");
        } else {
            Reminder r = reminders.get(0);
            tvReminder.setText(r.getDaysBefore() + " days before (" + DateUtils.format(r.getReminderDate())
                    + (r.isSent() ? ", sent" : "") + ")");
        }

        boolean hasNotes = doc.getNotes() != null && !doc.getNotes().isEmpty();
        rowNotes.setVisibility(hasNotes ? View.VISIBLE : View.GONE);
        tvNotes.setText(doc.getNotes());

        // Scan preview
        if (doc.getFilePath() == null) {
            scanSection.setVisibility(View.GONE);
        } else {
            scanSection.setVisibility(View.VISIBLE);
            Bitmap bmp = FileUtils.isImage(doc.getFilePath())
                    ? AddEditDocumentActivity.loadThumbnail(doc.getFilePath(), 600) : null;
            if (bmp != null) {
                ivScan.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ivScan.setImageBitmap(bmp);
            } else {
                ivScan.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                ivScan.setImageResource(R.drawable.ic_file);
            }
        }

        btnRenewal.setText(doc.isUnderRenewal() ? R.string.continue_renewal : R.string.start_renewal);
        showHistory();
    }

    /** FR10 renewal history — TextViews created in code and added to a LinearLayout. */
    private void showHistory() {
        historyContainer.removeAllViews();
        List<HistoryRecord> history = DocuCareDatabase.getInstance(this).getHistory(docId);
        if (history.isEmpty()) {
            TextView none = new TextView(this);
            none.setText(R.string.no_history);
            historyContainer.addView(none);
            return;
        }
        int pad = (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10,
                getResources().getDisplayMetrics());
        for (HistoryRecord h : history) {
            TextView row = new TextView(this);
            row.setText("✔  " + h.getDetails());
            row.setPadding(pad, pad, pad, pad);
            row.setBackgroundResource(R.drawable.bg_rounded_light);
            row.setTextColor(getColor(R.color.brand_dark));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = pad / 2;
            historyContainer.addView(row, lp);
        }
    }

    // ---------------- Implicit intents ----------------

    /** ACTION_VIEW: "open this file with any app that can show it". */
    private void openScan() {
        Uri uri = FileUtils.shareableUri(this, doc.getFilePath());
        Intent view = new Intent(Intent.ACTION_VIEW);
        view.setDataAndType(uri, FileUtils.mimeOf(doc.getFilePath()));
        view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); // temporary permission for that app
        startSafely(view);
    }

    /** ACTION_SEND: share a short summary (only last 4 digits — privacy). */
    private void share() {
        String text = "📄 " + doc.getTitle() + " (" + doc.getSubtitle() + ")\n"
                + "Expires: " + DateUtils.format(doc.getExpiryDate()) + " — " + doc.getStatus()
                + "\nShared from DocuCare";

        Intent send = new Intent(Intent.ACTION_SEND);
        send.putExtra(Intent.EXTRA_SUBJECT, doc.getTitle());
        send.putExtra(Intent.EXTRA_TEXT, text);
        if (doc.getFilePath() != null) {
            send.setType(FileUtils.mimeOf(doc.getFilePath()));
            send.putExtra(Intent.EXTRA_STREAM, FileUtils.shareableUri(this, doc.getFilePath()));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } else {
            send.setType("text/plain");
        }
        // createChooser always shows the app picker ("Share via…")
        startSafely(Intent.createChooser(send, getString(R.string.share)));
    }

    /** ACTION_INSERT into the Calendar app: an all-day event on the expiry date. */
    private void addToCalendar() {
        Intent cal = new Intent(Intent.ACTION_INSERT)
                .setData(CalendarContract.Events.CONTENT_URI)
                .putExtra(CalendarContract.Events.TITLE, doc.getTitle() + " expires")
                .putExtra(CalendarContract.Events.DESCRIPTION, "Reminder from DocuCare")
                .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, doc.getExpiryDate())
                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, doc.getExpiryDate() + DateUtils.DAY_MS);
        startSafely(cal);
    }

    /** If no app on the phone matches an implicit intent, startActivity throws. */
    private void startSafely(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_app_found, Toast.LENGTH_SHORT).show();
        }
    }

    // ---------------- Menu: Edit / Delete ----------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_detail, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_edit) {
            Intent edit = new Intent(this, AddEditDocumentActivity.class);
            edit.putExtra(AddEditDocumentActivity.EXTRA_DOC_ID, docId);
            startActivity(edit);
            return true;
        }
        if (item.getItemId() == R.id.action_delete) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.delete_confirm_title)
                    .setMessage(R.string.delete_confirm_body)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete, (d, w) -> {
                        controller.deleteDocument(doc);
                        Toast.makeText(this, R.string.deleted, Toast.LENGTH_SHORT).show();
                        finish();
                    })
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
