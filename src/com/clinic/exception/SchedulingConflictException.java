package com.clinic.exception;

/**
 * Thrown when an appointment slot is already occupied by an active appointment for the doctor.
 */
public class SchedulingConflictException extends RuntimeException {
    public SchedulingConflictException(String message) {
        super(message);
    }
}
