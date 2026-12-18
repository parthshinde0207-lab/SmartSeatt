package com.eventbooking.smartbooking.service;

import com.eventbooking.smartbooking.dto.request.CreateEventRequest;
import com.eventbooking.smartbooking.dto.response.EventSeatMapResponse;
import com.eventbooking.smartbooking.dto.response.EventSeatResponse;
import com.eventbooking.smartbooking.dto.response.EventSummaryResponse;
import com.eventbooking.smartbooking.entity.Event;
import com.eventbooking.smartbooking.entity.EventSeat;
import com.eventbooking.smartbooking.entity.Seat;
import com.eventbooking.smartbooking.entity.Venue;
import com.eventbooking.smartbooking.entity.enums.EventStatus;
import com.eventbooking.smartbooking.entity.enums.SeatStatus;
import com.eventbooking.smartbooking.exception.BadRequestException;
import com.eventbooking.smartbooking.exception.ResourceNotFoundException;
import com.eventbooking.smartbooking.repository.EventRepository;
import com.eventbooking.smartbooking.repository.EventSeatRepository;
import com.eventbooking.smartbooking.repository.SeatRepository;
import com.eventbooking.smartbooking.repository.VenueRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles event creation, seat-inventory initialization, public discovery, and seat map queries.
 */
@Service
public class EventService {

    private final EventRepository eventRepository;
    private final VenueRepository venueRepository;
    private final SeatRepository seatRepository;
    private final EventSeatRepository eventSeatRepository;

    public EventService(
        EventRepository eventRepository,
        VenueRepository venueRepository,
        SeatRepository seatRepository,
        EventSeatRepository eventSeatRepository
    ) {
        this.eventRepository = eventRepository;
        this.venueRepository = venueRepository;
        this.seatRepository = seatRepository;
        this.eventSeatRepository = eventSeatRepository;
    }

    /**
     * Creates an event at a venue and initializes an AVAILABLE EventSeat for every physical seat.
     */
    @Transactional
    public EventSummaryResponse createEvent(CreateEventRequest request) {
        Venue venue = venueRepository.findById(request.getVenueId())
            .orElseThrow(() -> new ResourceNotFoundException("Venue not found with id: " + request.getVenueId()));

        List<Seat> venueSeats = seatRepository.findByVenueIdOrderBySectionAscRowLabelAscSeatNumberAsc(venue.getId());
        if (venueSeats.isEmpty()) {
            throw new BadRequestException("Cannot create an event for a venue with no seats");
        }

        Map<String, BigDecimal> normalizedPrices = normalizeSectionPrices(request.getSectionPrices());
        validatePricesCoverAllSections(venueSeats, normalizedPrices);

        Event event = new Event();
        event.setVenue(venue);
        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription());
        event.setCategory(request.getCategory().trim().toUpperCase());
        event.setEventDate(request.getEventDate());
        event.setStatus(EventStatus.UPCOMING);
        event.setImageUrl(request.getImageUrl());

        Event savedEvent = eventRepository.save(event);

        List<EventSeat> eventSeats = venueSeats.stream()
            .map(seat -> {
                EventSeat es = new EventSeat();
                es.setEvent(savedEvent);
                es.setSeat(seat);
                es.setPrice(normalizedPrices.get(seat.getSection().toUpperCase()));
                es.setStatus(SeatStatus.AVAILABLE);
                return es;
            })
            .toList();

        eventSeatRepository.saveAll(eventSeats);

        return getEventById(savedEvent.getId());
    }

    /**
     * Marks an event as cancelled.
     */
    @Transactional
    public EventSummaryResponse cancelEvent(Long eventId) {
        Event event = eventRepository.findByIdWithVenue(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
        event.setStatus(EventStatus.CANCELLED);
        eventRepository.save(event);
        return getEventById(eventId);
    }

    /**
     * Lists events filtered by status (defaults to UPCOMING), category, and search text.
     */
    @Transactional(readOnly = true)
    public List<EventSummaryResponse> getEvents(String search, String category, EventStatus status) {
        EventStatus effectiveStatus = status != null ? status : EventStatus.UPCOMING;
        String safeCategory = category != null ? category.trim() : "";
        String safeSearch = search != null ? search.trim() : "";

        List<Event> events = eventRepository.searchEvents(effectiveStatus, safeCategory, safeSearch);
        if (events.isEmpty()) {
            return List.of();
        }

        List<Long> eventIds = events.stream().map(Event::getId).toList();
        Map<Long, SeatStats> statsByEventId = loadSeatStatsMap(eventIds);

        return events.stream()
            .map(event -> toSummaryResponse(event, statsByEventId.getOrDefault(event.getId(), SeatStats.EMPTY)))
            .toList();
    }

    @Transactional(readOnly = true)
    public EventSummaryResponse getEventById(Long eventId) {
        Event event = eventRepository.findByIdWithVenue(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
        SeatStats stats = loadSeatStatsMap(List.of(eventId)).getOrDefault(eventId, SeatStats.EMPTY);
        return toSummaryResponse(event, stats);
    }

    /**
     * Returns the full seat map for an event, treating expired LOCKED seats as AVAILABLE.
     */
    @Transactional(readOnly = true)
    public EventSeatMapResponse getEventSeatMap(Long eventId, Long currentUserId) {
        Event event = eventRepository.findByIdWithVenue(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        Instant now = Instant.now();
        List<EventSeatResponse> seatResponses = eventSeatRepository.findSeatMapByEventId(eventId)
            .stream()
            .map(es -> toSeatResponse(es, currentUserId, now))
            .toList();

        return new EventSeatMapResponse(
            event.getId(),
            event.getTitle(),
            event.getEventDate(),
            event.getStatus(),
            event.getVenue().getName(),
            event.getVenue().getCity(),
            seatResponses
        );
    }

    private EventSeatResponse toSeatResponse(EventSeat es, Long currentUserId, Instant now) {
        boolean isExpiredLock = es.getStatus() == SeatStatus.LOCKED
            && es.getLockExpiresAt() != null
            && es.getLockExpiresAt().isBefore(now);

        SeatStatus effectiveStatus = isExpiredLock ? SeatStatus.AVAILABLE : es.getStatus();
        Instant effectiveExpiry = effectiveStatus == SeatStatus.LOCKED ? es.getLockExpiresAt() : null;
        boolean lockedByMe = effectiveStatus == SeatStatus.LOCKED
            && currentUserId != null
            && es.getLockedByUser() != null
            && currentUserId.equals(es.getLockedByUser().getId());

        Seat seat = es.getSeat();
        return new EventSeatResponse(
            es.getId(),
            seat.getId(),
            seat.getSection(),
            seat.getRowLabel(),
            seat.getSeatNumber(),
            seat.getSeatType(),
            es.getPrice(),
            effectiveStatus,
            effectiveExpiry,
            lockedByMe
        );
    }

    private Map<String, BigDecimal> normalizeSectionPrices(Map<String, BigDecimal> rawPrices) {
        Map<String, BigDecimal> normalized = new HashMap<>();
        for (Map.Entry<String, BigDecimal> entry : rawPrices.entrySet()) {
            String section = entry.getKey().trim().toUpperCase();
            BigDecimal price = entry.getValue();
            if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Price for section " + section + " must be greater than zero");
            }
            normalized.put(section, price);
        }
        return normalized;
    }

    private void validatePricesCoverAllSections(List<Seat> venueSeats, Map<String, BigDecimal> normalizedPrices) {
        for (Seat seat : venueSeats) {
            String section = seat.getSection().toUpperCase();
            if (!normalizedPrices.containsKey(section)) {
                throw new BadRequestException("Missing ticket price for venue section: " + section);
            }
        }
    }

    private Map<Long, SeatStats> loadSeatStatsMap(List<Long> eventIds) {
        Map<Long, SeatStats> map = new HashMap<>();
        for (Object[] row : eventSeatRepository.findSeatStatsByEventIds(eventIds)) {
            Long id = (Long) row[0];
            long total = ((Number) row[1]).longValue();
            long available = ((Number) row[2]).longValue();
            BigDecimal minPrice = (BigDecimal) row[3];
            BigDecimal maxPrice = (BigDecimal) row[4];
            map.put(id, new SeatStats(total, available, minPrice, maxPrice));
        }
        return map;
    }

    private EventSummaryResponse toSummaryResponse(Event event, SeatStats stats) {
        Venue venue = event.getVenue();
        return new EventSummaryResponse(
            event.getId(),
            event.getTitle(),
            event.getDescription(),
            event.getCategory(),
            event.getEventDate(),
            event.getStatus(),
            event.getImageUrl(),
            venue.getId(),
            venue.getName(),
            venue.getAddress(),
            venue.getCity(),
            stats.totalSeats,
            stats.availableSeats,
            stats.minPrice,
            stats.maxPrice
        );
    }

    private record SeatStats(long totalSeats, long availableSeats, BigDecimal minPrice, BigDecimal maxPrice) {
        static final SeatStats EMPTY = new SeatStats(0, 0, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
