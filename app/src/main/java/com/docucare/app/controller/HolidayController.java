package com.docucare.app.controller;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.docucare.app.data.HolidayApi;
import com.docucare.app.model.Holiday;
import com.docucare.app.util.DateUtils;
import com.docucare.app.util.HolidayParser;

import org.json.JSONException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * CONTROL class for the "upcoming holidays" card on the renewal screen.
 * The network call runs on a background thread (Android forbids it on the UI thread).
 * The last good answer is cached, so the card still works offline (NFR5).
 */
public class HolidayController {

    /** Result is always delivered on the main (UI) thread. */
    public interface Callback {
        void onHolidays(List<Holiday> holidays, boolean fromCache);

        void onError();
    }

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final String CACHE_FILE = "holiday_cache";

    private final SharedPreferences cache;
    private final HolidayApi api;
    private final Handler mainThread = new Handler(Looper.getMainLooper());

    public HolidayController(Context context) {
        cache = context.getApplicationContext()
                .getSharedPreferences(CACHE_FILE, Context.MODE_PRIVATE);
        api = new HolidayApi();
    }

    public void loadUpcoming(int limit, Callback callback) {
        EXECUTOR.execute(() -> {
            List<Holiday> all = new ArrayList<>();
            boolean fromCache = false;
            boolean ok = false;
            int year = HolidayParser.approxHijriYear(Calendar.getInstance().get(Calendar.YEAR));
            for (int y = year; y <= year + 1; y++) { // two Hijri years cover the coming months
                String key = "year_" + y;
                String json;
                try {
                    json = api.fetchHolidays(y);                  // online
                    cache.edit().putString(key, json).apply();
                } catch (IOException e) {
                    json = cache.getString(key, null);            // offline: last saved answer
                    fromCache = true;
                }
                if (json == null) {
                    continue;
                }
                try {
                    all.addAll(HolidayParser.parse(json, DateUtils.today()));
                    ok = true;
                } catch (JSONException e) {
                    // unexpected answer for this year: skip it
                }
            }
            Collections.sort(all, Comparator.comparingLong(Holiday::getDate));
            List<Holiday> upcoming = new ArrayList<>(all.subList(0, Math.min(limit, all.size())));
            final boolean cached = fromCache;
            final boolean success = ok;
            mainThread.post(() -> {
                if (success) {
                    callback.onHolidays(upcoming, cached);
                } else {
                    callback.onError();
                }
            });
        });
    }
}