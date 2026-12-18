package com.eventbooking.smartbooking.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Payload to temporarily lock one or more event seats and start a pending booking.
 */
public class LockSeatsRequest {

    @NotNull(message = "Event ID is required")
    private Long eventId;

    @NotEmpty(message = "Please select at least one seat")
    @Size(max = 10, message = "You can reserve at most 10 seats in a single booking")
    private List<Long> eventSeatIds;

    public Long getEventId() {
        return eventId;
    }

    public void setEventId(Long eventId) {
        this.eventId = eventId;
    }

    public List<Long> getEventSeatIds() {
        return eventSeatIds;
    }

    public void setEventSeatIds(List<Long> eventSeatIds) {
        this.eventSeatIds = eventSeatIds;
    }
}
