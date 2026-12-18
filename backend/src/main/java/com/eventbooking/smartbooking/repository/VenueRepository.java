package com.eventbooking.smartbooking.repository;

import com.eventbooking.smartbooking.entity.Venue;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, Long> {
}
