package com.docucare.app.ui;

import android.Manifest;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.docucare.app.R;
import com.docucare.app.controller.DocumentController;
import com.docucare.app.controller.Session;
import com.docucare.app.data.PrefsManager;
import com.docucare.app.model.Document;
import com.docucare.app.notify.NotificationService;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

/**
 * BOUNDARY "DocumentScreen" — the document LIST (FR5, FR10).
 * Uses RecyclerView, search box and status filter chips.
 */
public class MainActivity extends BaseActivity {

    private DocumentController controller;
    private DocumentAdapter adapter;

    private TextView tvGreeting, tvCountTotal, tvCountSoon, tvCountExpired;
    private TextView tvEmptyTitle, tvEmptyBody;
    private View emptyState;
    private RecyclerView recycler;
    private TextInputEditText etSearch;
    private ChipGroup chipGroup;

    /** Activity Result API: asks the user for the notification permission (Android 13+). */
    private final ActivityResultLauncher<String> notificationPermission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> { });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle(R.string.app_name);

        controller = new DocumentController(this);

        tvGreeting = findViewById(R.id.tvGreeting);
        tvCountTotal = findViewById(R.id.tvCountTotal);
        tvCountSoon = findViewById(R.id.tvCountSoon);
        tvCountExpired = findViewById(R.id.tvCountExpired);
        tvEmptyTitle = findViewById(R.id.tvEmptyTitle);
        tvEmptyBody = findViewById(R.id.tvEmptyBody);
        emptyState = findViewById(R.id.emptyState);
        recycler = findViewById(R.id.recyclerDocuments);
        etSearch = findViewById(R.id.etSearch);
        chipGroup = findViewById(R.id.chipGroup);

        // RecyclerView needs: a LayoutManager (how to arrange rows) + an Adapter (the data)
        adapter = new DocumentAdapter(this::openDetails);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        // FR10: search while typing
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { loadDocuments(); }
        });

        chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> loadDocuments());

        // Explicit Intent -> open the Add Document form
        findViewById(R.id.fabAdd).setOnClickListener(v ->
                startActivity(new Intent(this, AddEditDocumentActivity.class)));

        askNotificationPermission();
    }

    /**
     * LIFECYCLE: onResume runs every time we come back to this screen
     * (after adding, editing, deleting or renewing). So we reload here,
     * not only in onCreate — otherwise the list would show old data.
     */
    @Override
    protected void onResume() {
        super.onResume();
        tvGreeting.setText(getString(R.string.greeting, new PrefsManager(this).getUserName()));
        loadDocuments();
    }

    private void loadDocuments() {
        String text = etSearch.getText() == null ? "" : etSearch.getText().toString();
        List<Document> docs = controller.searchDocument(text, selectedStatus());
        adapter.submit(docs);

        int[] counts = controller.getCounts();
        tvCountTotal.setText(String.valueOf(counts[0]));
        tvCountSoon.setText(String.valueOf(counts[1]));
        tvCountExpired.setText(String.valueOf(counts[2]));

        boolean empty = docs.isEmpty();
        emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
        recycler.setVisibility(empty ? View.GONE : View.VISIBLE);
        if (empty) {
            boolean noDocsAtAll = counts[0] == 0;
            tvEmptyTitle.setText(noDocsAtAll ? R.string.empty_title : R.string.empty_search);
            tvEmptyBody.setVisibility(noDocsAtAll ? View.VISIBLE : View.GONE);
        }
    }

    /** Maps the checked chip to a status string (null = show all). */
    private String selectedStatus() {
        int id = chipGroup.getCheckedChipId();
        if (id == R.id.chipActive) return Document.ACTIVE;
        if (id == R.id.chipSoon) return Document.EXPIRING_SOON;
        if (id == R.id.chipExpired) return Document.EXPIRED;
        if (id == R.id.chipRenewal) return Document.UNDER_RENEWAL;
        return null;
    }

    private void openDetails(Document doc) {
        // Explicit Intent + "extra": we pass the id, the next screen loads the rest
        Intent i = new Intent(this, DocumentDetailActivity.class);
        i.putExtra(DocumentDetailActivity.EXTRA_DOC_ID, doc.getDocId());
        startActivity(i);
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && !NotificationService.canNotify(this)) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    // ---------------- Options menu (⋮) ----------------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        if (item.getItemId() == R.id.action_lock) {
            Session.unlocked = false;
            Intent lock = new Intent(this, LoginActivity.class);
            lock.putExtra(LoginActivity.EXTRA_UNLOCK_ONLY, true);
            startActivity(lock);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
