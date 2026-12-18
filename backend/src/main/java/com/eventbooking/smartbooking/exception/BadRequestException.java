package com.eventbooking.smartbooking.exception;

/**
 * Thrown when a client sends a logically invalid request.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
