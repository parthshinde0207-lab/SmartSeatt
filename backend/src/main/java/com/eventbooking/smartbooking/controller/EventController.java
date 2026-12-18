package com.eventbooking.smartbooking.controller;

import com.eventbooking.smartbooking.dto.response.EventSeatMapResponse;
import com.eventbooking.smartbooking.dto.response.EventSummaryResponse;
import com.eventbooking.smartbooking.entity.enums.EventStatus;
import com.eventbooking.smartbooking.security.CustomUserDetails;
import com.eventbooking.smartbooking.service.EventService;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public REST endpoints for browsing events and viewing real-time seat availability.
 */
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<List<EventSummaryResponse>> getEvents(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) EventStatus status
    ) {
        return ResponseEntity.ok(eventService.getEvents(search, category, status));
    }

    @GetMapping("/{eventId}")
    public ResponseEntity<EventSummaryResponse> getEventById(@PathVariable Long eventId) {
        return ResponseEntity.ok(eventService.getEventById(eventId));
    }

    @GetMapping("/{eventId}/seats")
    public ResponseEntity<EventSeatMapResponse> getEventSeats(
        @PathVariable Long eventId,
        @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        Long userId = currentUser != null ? currentUser.getUserId() : null;
        return ResponseEntity.ok(eventService.getEventSeatMap(eventId, userId));
    }
}
