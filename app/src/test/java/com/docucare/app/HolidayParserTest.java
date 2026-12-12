package com.docucare.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.docucare.app.model.Holiday;
import com.docucare.app.util.DateUtils;
import com.docucare.app.util.HolidayParser;

import org.json.JSONException;
import org.junit.Test;

import java.util.List;

/** API feature – parsing the AlAdhan JSON (valid, invalid and boundary input). */
public class HolidayParserTest {

    /** Small copy of a real AlAdhan answer: a duplicate Ashura row, a minor Urs, two Eids. */
    private static final String SAMPLE = "{\"code\":200,\"status\":\"OK\",\"data\":["
            + "{\"hijri\":{\"holidays\":[\"Ashura\",\"Urs of Shaykh X\"]},\"gregorian\":{\"date\":\"25-06-2026\"}},"
            + "{\"hijri\":{\"holidays\":[\"Ashura\",\"Urs of Shaykh X\"]},\"gregorian\":{\"date\":\"25-06-2026\"}},"
            + "{\"hijri\":{\"holidays\":[\"Eid-ul-Adha\"]},\"gregorian\":{\"date\":\"17-05-2027\"}},"
            + "{\"hijri\":{\"holidays\":[\"Eid-ul-Fitr\"]},\"gregorian\":{\"date\":\"09-03-2027\"}}"
            + "]}";

    @Test
    public void tc23_parse_keepsMajorRemovesDuplicatesAndSorts() throws JSONException {
        List<Holiday> list = HolidayParser.parse(SAMPLE, DateUtils.fromYmd(2026, 0, 1));
        assertEquals(3, list.size());                        // Ashura once + 2 Eids, no Urs
        assertEquals("Ashura", list.get(0).getName());
        assertEquals("Eid-ul-Fitr", list.get(1).getName());  // sorted by date
        assertEquals("Eid-ul-Adha", list.get(2).getName());
    }

    @Test
    public void tc24_parse_dropsPastHolidays() throws JSONException {
        List<Holiday> list = HolidayParser.parse(SAMPLE, DateUtils.fromYmd(2026, 11, 12)); // 12 Dec 2026
        assertEquals(2, list.size());
        assertEquals("Eid-ul-Fitr", list.get(0).getName());
    }

    @Test(expected = JSONException.class)
    public void tc25_parse_apiErrorCode_throws() throws JSONException {
        HolidayParser.parse("{\"code\":400,\"status\":\"BAD_REQUEST\",\"data\":\"Invalid year\"}", 0);
    }

    @Test(expected = JSONException.class)
    public void tc26_parse_brokenJson_throws() throws JSONException {
        HolidayParser.parse("<html>502 Bad Gateway</html>", 0);
    }

    @Test
    public void tc27_isMajor_eidYes_ursNo() {
        assertTrue(HolidayParser.isMajor("Eid-ul-Fitr"));
        assertTrue(HolidayParser.isMajor("Ashura"));
        assertFalse(HolidayParser.isMajor("Urs of Shaykh X"));
        assertFalse(HolidayParser.isMajor(null));
    }

    @Test
    public void tc28_parseDate_validDdMmYyyy() {
        assertEquals(DateUtils.fromYmd(2026, 5, 25), HolidayParser.parseDate("25-06-2026"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void tc29_parseDate_wrongFormat_throws() {
        HolidayParser.parseDate("2026/06/25");
    }

    @Test(expected = IllegalArgumentException.class)
    public void tc30_parseDate_impossibleDate_31Feb_isRejected() {
        HolidayParser.parseDate("31-02-2027");               // February has no 31st
    }
}