package com.docucare.app.data;

import com.docucare.app.exception.HolidayApiException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

/**
 * BOUNDARY to an external system: the free AlAdhan REST API (no API key).
 * GET https://api.aladhan.com/v1/islamicHolidaysByHijriYear/{hijriYear}
 * Only the year is sent. No document data ever leaves the phone (NFR2).
 */
public class HolidayApi {

    private static final Logger LOG = Logger.getLogger(HolidayApi.class.getName());

    static final String BASE_URL = "https://api.aladhan.com/v1/islamicHolidaysByHijriYear/";
    private static final int TIMEOUT_MS = 8000;
    private static final int HTTP_OK = 200;

    /**
     * Downloads the holidays of one Hijri year. Must be called on a background thread.
     *
     * @param hijriYear the Hijri year, for example 1448
     * @return the raw JSON text sent by the API
     * @throws HolidayApiException if there is no connection or the API answers with an error
     */
    public String fetchHolidays(int hijriYear) throws HolidayApiException {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(BASE_URL + hijriYear);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");
            int code = conn.getResponseCode();
            if (code != HTTP_OK) {
                throw new HolidayApiException("AlAdhan API returned HTTP " + code);
            }
            StringBuilder body = new StringBuilder();
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    body.append(line);
                }
            }
            LOG.info("Holidays downloaded for Hijri year " + hijriYear);
            return body.toString();
        } catch (IOException e) {
            throw new HolidayApiException("Could not reach the AlAdhan API", e);
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}