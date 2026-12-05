package com.clinic.exception;

/**
 * Thrown when user input fails validation rules (empty fields, invalid date/time, past date, etc.).
 */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
