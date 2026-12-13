package com.docucare.app.util;

import com.docucare.app.model.Holiday;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Turns the AlAdhan JSON into Holiday objects (pure Java, easy to unit-test).
 * Keeps only the big holidays on which offices such as NADRA are usually closed,
 * removes duplicate rows (the API repeats some days) and drops past dates.
 */
public final class HolidayParser {

    /** Holidays that usually close government offices in Pakistan. */
    private static final Pattern MAJOR = Pattern.compile(
            "\\b(eid|ashura|mawlid|milad|ramadan|arafa)", Pattern.CASE_INSENSITIVE);
    private static final int API_OK = 200;

    private HolidayParser() { }

    public static List<Holiday> parse(String json, long today) throws JSONException {
        JSONObject root = new JSONObject(json);
        if (root.optInt("code") != API_OK) {
            throw new JSONException("API error: " + root.optString("status"));
        }
        JSONArray data = root.getJSONArray("data");
        Map<String, Holiday> unique = new LinkedHashMap<>();
        for (int i = 0; i < data.length(); i++) {
            JSONObject day = data.getJSONObject(i);
            long date = parseDate(day.getJSONObject("gregorian").getString("date"));
            if (date < today) {
                continue;
            }
            JSONObject hijri = day.optJSONObject("hijri");
            JSONArray names = hijri == null ? null : hijri.optJSONArray("holidays");
            if (names == null) {
                continue;                       // a day without a holiday list is simply skipped
            }
            for (int j = 0; j < names.length(); j++) {
                String name = names.getString(j).trim();
                if (isMajor(name)) {
                    unique.put(date + "|" + name, new Holiday(name, date));
                }
            }
        }
        List<Holiday> result = new ArrayList<>(unique.values());
        Collections.sort(result, Comparator.comparingLong(Holiday::getDate));
        return result;
    }

    public static boolean isMajor(String name) {
        return name != null && MAJOR.matcher(name).find();
    }

    /** "25-06-2026" (DD-MM-YYYY) -> midnight millis. */
    public static long parseDate(String ddMmYyyy) {
        String[] p = ddMmYyyy.split("-");
        if (p.length != 3) {
            throw new IllegalArgumentException("Bad date: " + ddMmYyyy);
        }
        int day = Integer.parseInt(p[0]);
        int month = Integer.parseInt(p[1]);
        int year = Integer.parseInt(p[2]);
        Calendar strict = Calendar.getInstance();
        strict.setLenient(false);                       // DEF-01: do not turn 31 Feb into 3 Mar
        strict.clear();
        strict.set(year, month - 1, day);               // Calendar months start at 0
        try {
            strict.getTimeInMillis();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Impossible date: " + ddMmYyyy, e);
        }
        return DateUtils.fromYmd(year, month - 1, day);
    }

    /** Hijri year that is running for most of the given Gregorian year (approx.). */
    public static int approxHijriYear(int gregorianYear) {
        return (int) ((gregorianYear - 622) * 33.0 / 32.0);
    }
}