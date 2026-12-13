package com.docucare.app;

import static org.junit.Assert.assertEquals;

import com.docucare.app.exception.InvalidRenewalException;
import com.docucare.app.model.Document;
import com.docucare.app.model.Holiday;
import com.docucare.app.model.Renewal;
import com.docucare.app.model.RequiredItem;
import com.docucare.app.util.DateUtils;
import com.docucare.app.util.HolidayParser;

import org.json.JSONException;
import org.junit.Test;

import java.util.List;

/**
 * Phase B, Step 5: exceptions and specifications (preconditions) are enforced.
 * TC36 and TC37 were written FIRST (test-first) and failed before the code was fixed.
 */
public class SpecificationTest {

    @Test(expected = IllegalArgumentException.class)
    public void tc31_updateStatus_negativeWindow_throwsException() {
        Document.newOfType("CNIC").updateStatus(-1);                 // precondition: window >= 0
    }

    @Test(expected = InvalidRenewalException.class)
    public void tc32_renew_newExpiryNotLater_throwsInvalidRenewalException() {
        Document d = Document.newOfType("Passport");
        d.setExpiryDate(DateUtils.fromYmd(2030, 0, 1));
        d.renew(DateUtils.fromYmd(2030, 0, 1));                        // same day = not later
    }

    @Test
    public void tc33_renew_oneDayLater_isAccepted() {                  // boundary: +1 day
        Document d = Document.newOfType("Passport");
        d.setExpiryDate(DateUtils.fromYmd(2030, 0, 1));
        d.renew(DateUtils.fromYmd(2030, 0, 2));
        assertEquals(DateUtils.fromYmd(2030, 0, 2), d.getExpiryDate());
        assertEquals(Document.ACTIVE, d.getStatus());
    }

    @Test(expected = IllegalArgumentException.class)
    public void tc34_addItem_null_throwsException() {
        new Renewal().addItem(null);                                   // precondition: item != null
    }

    @Test
    public void tc35_progress_oneOfThree_is33() {                      // integer division, invariant 0..100
        Renewal r = new Renewal();
        for (int i = 0; i < 3; i++) {
            RequiredItem item = new RequiredItem("Item " + i);
            item.setCollected(i == 0);
            r.addItem(item);
        }
        assertEquals(33, r.getProgress());
    }

    // ---------- written first (test-first), red before the fix ----------

    @Test(expected = IllegalArgumentException.class)
    public void tc36_requiredItem_blankName_throwsException() {
        new RequiredItem("   ");                                       // a checklist item needs a name
    }

    @Test
    public void tc37_parse_dayWithoutHolidayList_isSkipped() throws JSONException {
        String json = "{\"code\":200,\"status\":\"OK\",\"data\":["
                + "{\"hijri\":{},\"gregorian\":{\"date\":\"01-01-2027\"}},"
                + "{\"hijri\":{\"holidays\":[\"Eid-ul-Fitr\"]},\"gregorian\":{\"date\":\"09-03-2027\"}}"
                + "]}";
        List<Holiday> list = HolidayParser.parse(json, DateUtils.fromYmd(2026, 0, 1));
        assertEquals(1, list.size());                                  // the empty day must not break the year
        assertEquals("Eid-ul-Fitr", list.get(0).getName());
    }
}