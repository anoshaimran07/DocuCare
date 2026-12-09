package com.docucare.app.ui;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.CheckBox;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.docucare.app.R;
import com.docucare.app.model.RequiredItem;

import java.util.List;

/** RecyclerView adapter for the renewal checklist (FR9). */
public class ChecklistAdapter extends RecyclerView.Adapter<ChecklistAdapter.ItemHolder> {

    public interface OnItemToggleListener {
        void onToggle(RequiredItem item, boolean checked);
    }

    private final List<RequiredItem> items;
    private final OnItemToggleListener listener;

    public ChecklistAdapter(List<RequiredItem> items, OnItemToggleListener listener) {
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        CheckBox cb = (CheckBox) LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_required, parent, false);
        return new ItemHolder(cb);
    }

    @Override
    public void onBindViewHolder(@NonNull ItemHolder h, int position) {
        RequiredItem item = items.get(position);
        // Remove the old listener first: rows are RECYCLED, and setChecked() would
        // otherwise fire the listener of whatever item this row showed before.
        h.cb.setOnCheckedChangeListener(null);
        h.cb.setText(item.getName());
        h.cb.setChecked(item.isCollected());
        strike(h.cb, item.isCollected());
        h.cb.setOnCheckedChangeListener((button, checked) -> {
            strike(h.cb, checked);
            listener.onToggle(item, checked);
        });
    }

    private static void strike(CheckBox cb, boolean on) {
        int flags = cb.getPaintFlags();
        cb.setPaintFlags(on ? flags | Paint.STRIKE_THRU_TEXT_FLAG : flags & ~Paint.STRIKE_THRU_TEXT_FLAG);
        cb.setAlpha(on ? 0.6f : 1f);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ItemHolder extends RecyclerView.ViewHolder {
        final CheckBox cb;

        ItemHolder(@NonNull CheckBox cb) {
            super(cb);
            this.cb = cb;
        }
    }
}
