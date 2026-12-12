package com.docucare.app.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * BOUNDARY to an external system: the free AlAdhan REST API (no API key).
 * GET https://api.aladhan.com/v1/islamicHolidaysByHijriYear/{hijriYear}
 * Only the year is sent. No document data ever leaves the phone (NFR2).
 */
public class HolidayApi {

    static final String BASE_URL = "https://api.aladhan.com/v1/islamicHolidaysByHijriYear/";
    private static final int TIMEOUT_MS = 8000;
    private static final int HTTP_OK = 200;

    /** Returns the raw JSON text. Must be called on a background thread. */
    public String fetchHolidays(int hijriYear) throws IOException {
        URL url = new URL(BASE_URL + hijriYear);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        try {
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            if (code != HTTP_OK) {
                throw new IOException("AlAdhan API returned HTTP " + code);
            }
            StringBuilder body = new StringBuilder();
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    body.append(line);
                }
            }
            return body.toString();
        } finally {
            conn.disconnect();
        }
    }
}