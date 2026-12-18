package com.eventbooking.smartbooking.repository;

import com.eventbooking.smartbooking.entity.Booking;
import com.eventbooking.smartbooking.entity.enums.BookingStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Booking> findByBookingReference(String bookingReference);

    @Query("""
        SELECT DISTINCT b FROM Booking b
        JOIN FETCH b.user
        JOIN FETCH b.event e
        JOIN FETCH e.venue
        LEFT JOIN FETCH b.items i
        LEFT JOIN FETCH i.eventSeat es
        LEFT JOIN FETCH es.seat
        WHERE b.id = :bookingId
        """)
    Optional<Booking> findByIdWithDetails(@Param("bookingId") Long bookingId);

    @Query("""
        SELECT DISTINCT b FROM Booking b
        JOIN FETCH b.user
        JOIN FETCH b.event e
        JOIN FETCH e.venue
        LEFT JOIN FETCH b.items i
        LEFT JOIN FETCH i.eventSeat es
        LEFT JOIN FETCH es.seat
        WHERE b.user.id = :userId
        ORDER BY b.createdAt DESC
        """)
    List<Booking> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("""
        SELECT DISTINCT b FROM Booking b
        JOIN FETCH b.user
        JOIN FETCH b.event e
        JOIN FETCH e.venue
        LEFT JOIN FETCH b.items i
        LEFT JOIN FETCH i.eventSeat es
        LEFT JOIN FETCH es.seat
        ORDER BY b.createdAt DESC
        """)
    List<Booking> findAllWithDetails();

    List<Booking> findByStatusAndCreatedAtBefore(BookingStatus status, Instant cutoff);
}
