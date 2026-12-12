package com.docucare.app.ui;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.docucare.app.R;
import com.docucare.app.controller.DocumentController;
import com.docucare.app.controller.HolidayController;
import com.docucare.app.controller.RenewalController;
import com.docucare.app.model.Document;
import com.docucare.app.model.Holiday;
import com.docucare.app.model.Renewal;
import com.docucare.app.util.DateUtils;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Calendar;
import java.util.List;

/**
 * BOUNDARY "RenewalScreen" (FR8, FR9).
 * Each tick is saved to the database IMMEDIATELY, so rotating the phone or closing
 * the app never loses progress — no onSaveInstanceState needed here.
 */
public class RenewalActivity extends BaseActivity {

    public static final String EXTRA_DOC_ID = "doc_id";
    /** How many upcoming holidays the card shows. */
    private static final int MAX_HOLIDAYS = 3;

    private RenewalController renewalController;
    private Document doc;
    private Renewal renewal;
    private ChecklistAdapter adapter;

    private TextView tvProgress, tvPercent;
    private LinearProgressIndicator progressBar;
    private TextInputEditText etNewItem;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_renewal);

        renewalController = new RenewalController(this);
        long docId = getIntent().getLongExtra(EXTRA_DOC_ID, 0);
        doc = new DocumentController(this).getDocument(docId);
        if (doc == null) {
            finish();
            return;
        }
        renewal = renewalController.startRenewal(doc); // Active/Expired -> Under Renewal

        ((TextView) findViewById(R.id.tvDocTitle)).setText("Renewing: " + doc.getTitle());
        tvProgress = findViewById(R.id.tvProgress);
        tvPercent = findViewById(R.id.tvPercent);
        progressBar = findViewById(R.id.progressBar);
        etNewItem = findViewById(R.id.etNewItem);

        RecyclerView recycler = findViewById(R.id.recyclerItems);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ChecklistAdapter(renewal.getItems(), (item, checked) -> {
            renewalController.collectItem(renewal, item, checked); // tickItem(itemId)
            showProgress();
        });
        recycler.setAdapter(adapter);

        findViewById(R.id.btnAddItem).setOnClickListener(v -> addItem());
        findViewById(R.id.btnComplete).setOnClickListener(v -> onCompleteClicked());

        showProgress();
        loadHolidays();
    }

    /** API feature: upcoming Islamic holidays from AlAdhan, so the user can plan the office visit. */
    private void loadHolidays() {
        TextView tvHolidays = findViewById(R.id.tvHolidays);
        tvHolidays.setText(R.string.holidays_loading);
        new HolidayController(this).loadUpcoming(MAX_HOLIDAYS, new HolidayController.Callback() {
            @Override
            public void onHolidays(List<Holiday> holidays, boolean fromCache) {
                if (isFinishing()) {
                    return;
                }
                StringBuilder text = new StringBuilder(getString(R.string.holidays_title));
                if (holidays.isEmpty()) {
                    text.append('\n').append(getString(R.string.holidays_none));
                }
                for (Holiday h : holidays) {
                    text.append("\n• ").append(DateUtils.format(h.getDate()))
                            .append("  –  ").append(h.getName());
                }
                if (fromCache) {
                    text.append('\n').append(getString(R.string.holidays_offline));
                }
                tvHolidays.setText(text);
            }

            @Override
            public void onError() {
                if (!isFinishing()) {
                    tvHolidays.setText(R.string.holidays_error);
                }
            }
        });
    }

    /** showProgress(percent) from the class diagram. */
    private void showProgress() {
        int percent = renewal.getProgress();
        tvProgress.setText(renewal.getCollectedCount() + " of " + renewal.getItems().size() + " items collected");
        tvPercent.setText(percent + "%");
        progressBar.setProgressCompat(percent, true);
    }

    private void addItem() {
        String name = etNewItem.getText() == null ? "" : etNewItem.getText().toString().trim();
        if (name.isEmpty()) return;
        renewalController.addCustomItem(renewal, name);
        adapter.notifyItemInserted(renewal.getItems().size() - 1);
        etNewItem.setText("");
        showProgress();
    }

    private void onCompleteClicked() {
        if (renewal.isComplete()) {
            pickNewExpiry();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.renewal_incomplete_title)
                    .setMessage(R.string.renewal_incomplete_body)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.yes_continue, (d, w) -> pickNewExpiry())
                    .show();
        }
    }

    private void pickNewExpiry() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.YEAR, 1);
        DatePickerDialog dialog = new DatePickerDialog(this, (view, y, m, d) -> {
            long newExpiry = DateUtils.fromYmd(y, m, d);
            if (renewalController.completeRenewal(doc, renewal, newExpiry)) {
                Toast.makeText(this, R.string.renewal_done, Toast.LENGTH_LONG).show();
                finish();
            } else {
                Toast.makeText(this, R.string.err_new_expiry, Toast.LENGTH_LONG).show();
            }
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        dialog.setTitle(R.string.pick_new_expiry);
        dialog.show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_renewal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_cancel_renewal) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.cancel_renewal)
                    .setMessage("The checklist will be deleted and the status goes back to normal.")
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.cancel_renewal, (d, w) -> {
                        renewalController.cancelRenewal(doc, renewal);
                        finish();
                    })
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}