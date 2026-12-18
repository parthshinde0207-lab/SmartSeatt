package com.eventbooking.smartbooking.dto.response;

import com.eventbooking.smartbooking.entity.enums.EventStatus;
import java.time.Instant;
import java.util.List;

/**
 * Complete seat map response for a single event.
 */
public class EventSeatMapResponse {

    private Long eventId;
    private String eventTitle;
    private Instant eventDate;
    private EventStatus eventStatus;
    private String venueName;
    private String city;
    private List<EventSeatResponse> seats;

    public EventSeatMapResponse(
        Long eventId,
        String eventTitle,
        Instant eventDate,
        EventStatus eventStatus,
        String venueName,
        String city,
        List<EventSeatResponse> seats
    ) {
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.eventDate = eventDate;
        this.eventStatus = eventStatus;
        this.venueName = venueName;
        this.city = city;
        this.seats = seats;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public Instant getEventDate() {
        return eventDate;
    }

    public EventStatus getEventStatus() {
        return eventStatus;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getCity() {
        return city;
    }

    public List<EventSeatResponse> getSeats() {
        return seats;
    }
}
