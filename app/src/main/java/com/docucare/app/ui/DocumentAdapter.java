package com.docucare.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.docucare.app.R;
import com.docucare.app.model.Document;
import com.docucare.app.util.DateUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView ADAPTER = the bridge between our List<Document> and the rows on screen.
 *  - onCreateViewHolder: inflate item_document.xml (only a few times, rows get recycled)
 *  - onBindViewHolder:   put one Document's data into a row
 *  - getItemCount:       how many rows
 */
public class DocumentAdapter extends RecyclerView.Adapter<DocumentAdapter.DocViewHolder> {

    public interface OnDocumentClickListener {
        void onDocumentClick(Document doc);
    }

    private final List<Document> documents = new ArrayList<>();
    private final OnDocumentClickListener listener;

    public DocumentAdapter(OnDocumentClickListener listener) {
        this.listener = listener;
    }

    /** showDocuments(list) — replace everything and redraw. */
    public void submit(List<Document> newList) {
        documents.clear();
        documents.addAll(newList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DocViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View row = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_document, parent, false);
        return new DocViewHolder(row);
    }

    @Override
    public void onBindViewHolder(@NonNull DocViewHolder h, int position) {
        Document d = documents.get(position);
        int color = StatusStyle.colorFor(h.itemView.getContext(), d.getStatus());

        h.tvTitle.setText(d.getTitle());
        h.tvSubtitle.setText(d.getSubtitle());
        h.tvExpiry.setText("Expires " + DateUtils.format(d.getExpiryDate()));
        h.tvDaysLeft.setText(DateUtils.relative(d.getDaysLeft()));
        h.tvDaysLeft.setTextColor(color);
        h.tvStatus.setText(d.getStatus());
        StatusStyle.paintPill(h.tvStatus, color);

        String type = d.getType() == null ? "?" : d.getType();
        h.tvAvatar.setText(type.substring(0, 1));
        StatusStyle.paintCircle(h.tvAvatar, color);

        h.tvAttachment.setVisibility(d.getFilePath() != null ? View.VISIBLE : View.GONE);
        h.itemView.setOnClickListener(v -> listener.onDocumentClick(d));
    }

    @Override
    public int getItemCount() {
        return documents.size();
    }

    /** Holds the views of ONE row so we don't call findViewById again and again. */
    static class DocViewHolder extends RecyclerView.ViewHolder {
        final TextView tvAvatar, tvTitle, tvSubtitle, tvExpiry, tvDaysLeft, tvStatus, tvAttachment;

        DocViewHolder(@NonNull View v) {
            super(v);
            tvAvatar = v.findViewById(R.id.tvAvatar);
            tvTitle = v.findViewById(R.id.tvTitle);
            tvSubtitle = v.findViewById(R.id.tvSubtitle);
            tvExpiry = v.findViewById(R.id.tvExpiry);
            tvDaysLeft = v.findViewById(R.id.tvDaysLeft);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvAttachment = v.findViewById(R.id.tvAttachment);
        }
    }
}
