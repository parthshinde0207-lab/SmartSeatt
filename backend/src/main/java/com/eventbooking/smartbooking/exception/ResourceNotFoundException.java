package com.eventbooking.smartbooking.exception;

/**
 * Thrown when a requested entity (event, venue, booking, user) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
