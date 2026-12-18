package com.eventbooking.smartbooking.repository;

import com.eventbooking.smartbooking.entity.Seat;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByVenueIdOrderBySectionAscRowLabelAscSeatNumberAsc(Long venueId);
}
