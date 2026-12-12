package com.docucare.app.controller;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.docucare.app.data.HolidayApi;
import com.docucare.app.exception.HolidayApiException;
import com.docucare.app.model.Holiday;
import com.docucare.app.util.DateUtils;
import com.docucare.app.util.HolidayParser;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * CONTROL class for the "upcoming holidays" card on the renewal screen.
 * <p>
 * Concurrency: the network call runs on a single background thread (Android forbids it on
 * the UI thread) and the result is posted back to the UI thread. The last good answer is
 * saved as a JSON file, so the card still works offline and after a restart (NFR5).
 * File access is guarded by one lock, so two loads can never write the same file at once.
 */
public class HolidayController {

    /** Result is always delivered on the main (UI) thread. */
    public interface Callback {
        /** Called with the upcoming holidays; fromCache is true when the saved file was used. */
        void onHolidays(List<Holiday> holidays, boolean fromCache);

        /** Called when there is neither an internet answer nor a saved file. */
        void onError();
    }

    private static final Logger LOG = Logger.getLogger(HolidayController.class.getName());
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Object FILE_LOCK = new Object();

    private final File cacheDir;
    private final HolidayApi api;
    private final Handler mainThread = new Handler(Looper.getMainLooper());

    public HolidayController(Context context) {
        cacheDir = context.getApplicationContext().getFilesDir();
        api = new HolidayApi();
    }

    /**
     * Loads the next holidays in the background and reports them through the callback.
     *
     * @param limit    maximum number of holidays to return (must be positive)
     * @param callback receives the result on the UI thread
     */
    public void loadUpcoming(int limit, Callback callback) {
        if (limit <= 0) {                                                // precondition
            throw new IllegalArgumentException("limit must be positive");
        }
        EXECUTOR.execute(() -> {
            List<Holiday> all = new ArrayList<>();
            boolean fromCache = false;
            boolean ok = false;
            int year = HolidayParser.approxHijriYear(Calendar.getInstance().get(Calendar.YEAR));
            for (int y = year; y <= year + 1; y++) { // two Hijri years cover the coming months
                File file = new File(cacheDir, "holidays_" + y + ".json");
                String json;
                try {
                    json = api.fetchHolidays(y);                 // online
                    saveToFile(file, json);
                } catch (HolidayApiException e) {
                    LOG.log(Level.WARNING, "API not available, using saved file for " + y, e);
                    json = loadFromFile(file);                   // offline: last saved answer
                    fromCache = true;
                }
                if (json == null) {
                    LOG.warning("No saved holidays for Hijri year " + y);
                    continue;
                }
                try {
                    all.addAll(HolidayParser.parse(json, DateUtils.today()));
                    ok = true;
                } catch (JSONException | IllegalArgumentException e) {
                    LOG.log(Level.SEVERE, "Holiday data for " + y + " could not be read", e);
                }
            }
            Collections.sort(all, Comparator.comparingLong(Holiday::getDate));
            List<Holiday> upcoming = new ArrayList<>(all.subList(0, Math.min(limit, all.size())));
            final boolean cached = fromCache;
            final boolean success = ok;
            LOG.info("Upcoming holidays ready: " + upcoming.size() + (cached ? " (offline)" : ""));
            mainThread.post(() -> {
                if (success) {
                    callback.onHolidays(upcoming, cached);
                } else {
                    callback.onError();
                }
            });
        });
    }

    /** File I/O: saves the JSON answer so it survives a restart. */
    private void saveToFile(File file, String json) {
        synchronized (FILE_LOCK) {
            try (Writer out = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
                out.write(json);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Could not save " + file.getName(), e);
            }
        }
    }

    /** File I/O: reads the saved JSON answer, or returns null if there is none. */
    private String loadFromFile(File file) {
        synchronized (FILE_LOCK) {
            if (!file.exists()) {
                return null;
            }
            StringBuilder text = new StringBuilder();
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    text.append(line);
                }
                return text.toString();
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Could not read " + file.getName(), e);
                return null;
            }
        }
    }
}