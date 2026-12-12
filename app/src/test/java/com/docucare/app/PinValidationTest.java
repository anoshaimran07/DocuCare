package com.docucare.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.docucare.app.controller.LoginController;

import org.junit.Test;

/** FR1 – PIN format. Equivalence Partitioning: one valid class, several invalid classes. */
public class PinValidationTest {

    private boolean valid(String pin) {
        return pin.matches(LoginController.PIN_PATTERN);
    }

    @Test
    public void tc18_pin_fourDigits_isValid() {           // valid partition
        assertTrue(valid("1234"));
        assertTrue(valid("0000"));
    }

    @Test
    public void tc19_pin_threeDigits_isInvalid() {        // too short
        assertFalse(valid("123"));
    }

    @Test
    public void tc20_pin_fiveDigits_isInvalid() {         // too long
        assertFalse(valid("12345"));
    }

    @Test
    public void tc21_pin_withLetterOrSymbol_isInvalid() { // non-digits
        assertFalse(valid("12a4"));
        assertFalse(valid("12 4"));
    }

    @Test
    public void tc22_pin_empty_isInvalid() {              // empty input
        assertFalse(valid(""));
    }
}