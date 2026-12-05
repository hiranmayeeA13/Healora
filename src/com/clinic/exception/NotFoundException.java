package com.clinic.exception;

/**
 * Thrown when a requested patient or appointment record cannot be found.
 */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
