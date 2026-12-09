package com.docucare.app.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Small helpers for dates.
 * We store every date as a long (milliseconds since 1970) set to MIDNIGHT,
 * because SQLite has no Date type and comparing two longs is easy.
 */
public final class DateUtils {

    public static final long DAY_MS = 24L * 60 * 60 * 1000;
    private static final String PATTERN = "dd MMM yyyy";

    private DateUtils() { }

    /** Returns the same day but at 00:00:00. */
    public static long startOfDay(long millis) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    public static long today() {
        return startOfDay(System.currentTimeMillis());
    }

    public static long fromYmd(int year, int month, int day) {
        Calendar c = Calendar.getInstance();
        c.set(year, month, day, 0, 0, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** Whole days from 'from' to 'to'. Negative if 'to' is in the past. */
    public static int daysBetween(long from, long to) {
        long diff = startOfDay(to) - startOfDay(from);
        return (int) Math.round(diff / (double) DAY_MS);
    }

    public static long addDays(long millis, int days) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        c.add(Calendar.DAY_OF_YEAR, days);
        return startOfDay(c.getTimeInMillis());
    }

    public static String format(long millis) {
        if (millis <= 0) return "—";
        return new SimpleDateFormat(PATTERN, Locale.getDefault()).format(millis);
    }

    /** "in 12 days", "today", "3 days ago" */
    public static String relative(int daysLeft) {
        if (daysLeft == 0) return "expires today";
        if (daysLeft == 1) return "expires tomorrow";
        if (daysLeft > 1) return daysLeft + " days left";
        if (daysLeft == -1) return "expired yesterday";
        return "expired " + (-daysLeft) + " days ago";
    }
}
