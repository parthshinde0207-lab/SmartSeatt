package com.eventbooking.smartbooking.exception;

/**
 * Thrown when requested seats are already booked, held by another user, or the hold expired.
 */
public class SeatConflictException extends RuntimeException {

    public SeatConflictException(String message) {
        super(message);
    }
}
