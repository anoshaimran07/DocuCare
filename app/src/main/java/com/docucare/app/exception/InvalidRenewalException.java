package com.docucare.app.exception;

/**
 * Thrown when a renewal would break the rules of FR8/FR9, for example when the
 * new expiry date is not later than the current one.
 * Unchecked, because it signals a programming/input error that callers check first.
 */
public class InvalidRenewalException extends IllegalArgumentException {

    public InvalidRenewalException(String message) {
        super(message);
    }
}