package com.eventbooking.smartbooking.service;

import com.eventbooking.smartbooking.dto.request.CreateVenueRequest;
import com.eventbooking.smartbooking.dto.request.VenueSectionRequest;
import com.eventbooking.smartbooking.dto.response.VenueResponse;
import com.eventbooking.smartbooking.entity.Seat;
import com.eventbooking.smartbooking.entity.Venue;
import com.eventbooking.smartbooking.exception.BadRequestException;
import com.eventbooking.smartbooking.exception.ResourceNotFoundException;
import com.eventbooking.smartbooking.repository.SeatRepository;
import com.eventbooking.smartbooking.repository.VenueRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages physical venues and automatic generation of venue seat layouts.
 */
@Service
public class VenueService {

    private final VenueRepository venueRepository;
    private final SeatRepository seatRepository;

    public VenueService(VenueRepository venueRepository, SeatRepository seatRepository) {
        this.venueRepository = venueRepository;
        this.seatRepository = seatRepository;
    }

    /**
     * Creates a venue and auto-generates physical seats for every configured section and row.
     */
    @Transactional
    public VenueResponse createVenue(CreateVenueRequest request) {
        Venue venue = new Venue();
        venue.setName(request.getName().trim());
        venue.setAddress(request.getAddress().trim());
        venue.setCity(request.getCity().trim());

        Set<String> seenSections = new HashSet<>();
        int totalSeats = 0;

        for (VenueSectionRequest sectionReq : request.getSections()) {
            String sectionName = sectionReq.getSectionName().trim().toUpperCase();
            if (!seenSections.add(sectionName)) {
                throw new BadRequestException("Duplicate section name: " + sectionName);
            }

            String seatType = sectionReq.getSeatType().trim().toUpperCase();
            for (int r = 0; r < sectionReq.getRows(); r++) {
                String rowLabel = String.valueOf((char) ('A' + r));
                for (int num = 1; num <= sectionReq.getSeatsPerRow(); num++) {
                    Seat seat = new Seat();
                    seat.setSection(sectionName);
                    seat.setRowLabel(rowLabel);
                    seat.setSeatNumber(num);
                    seat.setSeatType(seatType);
                    venue.addSeat(seat);
                    totalSeats++;
                }
            }
        }

        venue.setTotalCapacity(totalSeats);
        Venue saved = venueRepository.save(venue);

        List<String> sectionNames = request.getSections().stream()
            .map(s -> s.getSectionName().trim().toUpperCase())
            .toList();

        return new VenueResponse(
            saved.getId(),
            saved.getName(),
            saved.getAddress(),
            saved.getCity(),
            saved.getTotalCapacity(),
            sectionNames
        );
    }

    @Transactional(readOnly = true)
    public List<VenueResponse> getAllVenues() {
        return venueRepository.findAll().stream()
            .map(this::toVenueResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public VenueResponse getVenueById(Long venueId) {
        Venue venue = venueRepository.findById(venueId)
            .orElseThrow(() -> new ResourceNotFoundException("Venue not found with id: " + venueId));
        return toVenueResponse(venue);
    }

    private VenueResponse toVenueResponse(Venue venue) {
        List<String> sections = seatRepository
            .findByVenueIdOrderBySectionAscRowLabelAscSeatNumberAsc(venue.getId())
            .stream()
            .map(Seat::getSection)
            .distinct()
            .toList();

        return new VenueResponse(
            venue.getId(),
            venue.getName(),
            venue.getAddress(),
            venue.getCity(),
            venue.getTotalCapacity(),
            sections
        );
    }
}
