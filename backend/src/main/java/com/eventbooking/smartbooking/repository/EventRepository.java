package com.eventbooking.smartbooking.repository;

import com.eventbooking.smartbooking.entity.Event;
import com.eventbooking.smartbooking.entity.enums.EventStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByStatusOrderByEventDateAsc(EventStatus status);

    @Query("""
        SELECT e FROM Event e
        JOIN FETCH e.venue v
        WHERE e.status = :status
          AND (:category = '' OR LOWER(e.category) = LOWER(:category))
          AND (:search = '' OR LOWER(e.title) LIKE LOWER(CONCAT('%', :search, '%'))
               OR LOWER(v.city) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY e.eventDate ASC
        """)
    List<Event> searchEvents(
        @Param("status") EventStatus status,
        @Param("category") String category,
        @Param("search") String search
    );

    @Query("SELECT e FROM Event e JOIN FETCH e.venue WHERE e.id = :eventId")
    Optional<Event> findByIdWithVenue(@Param("eventId") Long eventId);
}
