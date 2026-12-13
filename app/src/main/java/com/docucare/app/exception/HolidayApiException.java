package com.docucare.app.exception;

/**
 * Thrown when the AlAdhan holiday API cannot be reached or answers with an error.
 * Checked, so every caller must decide what to do (DocuCare falls back to the saved file).
 */
public class HolidayApiException extends Exception {

    public HolidayApiException(String message) {
        super(message);
    }

    public HolidayApiException(String message, Throwable cause) {
        super(message, cause);
    }
}