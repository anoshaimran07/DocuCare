package com.docucare.app.ui;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.docucare.app.R;
import com.docucare.app.model.Document;

/** FR5: one colour per status, used by the list, the detail screen and the badges. */
public final class StatusStyle {

    private StatusStyle() { }

    public static int colorFor(Context c, String status) {
        int res;
        if (Document.EXPIRED.equals(status)) res = R.color.status_expired;
        else if (Document.EXPIRING_SOON.equals(status)) res = R.color.status_soon;
        else if (Document.UNDER_RENEWAL.equals(status)) res = R.color.status_renewal;
        else res = R.color.status_active;
        return ContextCompat.getColor(c, res);
    }

    /** Rounded "pill" background, drawn in code instead of an XML drawable. */
    public static void paintPill(View view, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(100f);
        bg.setColor(color);
        view.setBackground(bg);
    }

    public static void paintCircle(View view, int color) {
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);
        bg.setColor(color);
        view.setBackground(bg);
    }
}
