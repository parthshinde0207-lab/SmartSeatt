package com.eventbooking.smartbooking.controller;

import com.eventbooking.smartbooking.dto.request.CreateEventRequest;
import com.eventbooking.smartbooking.dto.request.CreateVenueRequest;
import com.eventbooking.smartbooking.dto.response.BookingResponse;
import com.eventbooking.smartbooking.dto.response.EventSummaryResponse;
import com.eventbooking.smartbooking.dto.response.VenueResponse;
import com.eventbooking.smartbooking.service.BookingService;
import com.eventbooking.smartbooking.service.EventService;
import com.eventbooking.smartbooking.service.VenueService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin-only REST endpoints for managing venues and events.
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final VenueService venueService;
    private final EventService eventService;
    private final BookingService bookingService;

    public AdminController(
        VenueService venueService,
        EventService eventService,
        BookingService bookingService
    ) {
        this.venueService = venueService;
        this.eventService = eventService;
        this.bookingService = bookingService;
    }

    @PostMapping("/venues")
    public ResponseEntity<VenueResponse> createVenue(@Valid @RequestBody CreateVenueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(venueService.createVenue(request));
    }

    @GetMapping("/venues")
    public ResponseEntity<List<VenueResponse>> getAllVenues() {
        return ResponseEntity.ok(venueService.getAllVenues());
    }

    @GetMapping("/venues/{venueId}")
    public ResponseEntity<VenueResponse> getVenueById(@PathVariable Long venueId) {
        return ResponseEntity.ok(venueService.getVenueById(venueId));
    }

    @PostMapping("/events")
    public ResponseEntity<EventSummaryResponse> createEvent(@Valid @RequestBody CreateEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(request));
    }

    @PatchMapping("/events/{eventId}/cancel")
    public ResponseEntity<EventSummaryResponse> cancelEvent(@PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.cancelEvent(eventId));
    }

    @GetMapping("/bookings")
    public ResponseEntity<List<BookingResponse>> getAllBookings() {
        return ResponseEntity.ok(bookingService.getAllBookings());
    }
}
