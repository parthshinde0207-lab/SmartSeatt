package com.eventbooking.smartbooking.repository;

import com.eventbooking.smartbooking.entity.EventSeat;
import com.eventbooking.smartbooking.entity.enums.SeatStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventSeatRepository extends JpaRepository<EventSeat, Long> {

    List<EventSeat> findByEventIdOrderBySeatSectionAscSeatRowLabelAscSeatSeatNumberAsc(Long eventId);

    @Query("""
        SELECT es FROM EventSeat es
        JOIN FETCH es.seat s
        LEFT JOIN FETCH es.lockedByUser
        WHERE es.event.id = :eventId
        ORDER BY s.section ASC, s.rowLabel ASC, s.seatNumber ASC
        """)
    List<EventSeat> findSeatMapByEventId(@Param("eventId") Long eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT es FROM EventSeat es
        JOIN FETCH es.seat
        LEFT JOIN FETCH es.lockedByUser
        WHERE es.id IN :ids
        ORDER BY es.id ASC
        """)
    List<EventSeat> findAllByIdInForUpdate(@Param("ids") List<Long> ids);

    @Query("""
        SELECT es.event.id,
               COUNT(es.id),
               SUM(CASE WHEN es.status = com.eventbooking.smartbooking.entity.enums.SeatStatus.AVAILABLE THEN 1L ELSE 0L END),
               MIN(es.price),
               MAX(es.price)
        FROM EventSeat es
        WHERE es.event.id IN :eventIds
        GROUP BY es.event.id
        """)
    List<Object[]> findSeatStatsByEventIds(@Param("eventIds") List<Long> eventIds);

    List<EventSeat> findByStatusAndLockExpiresAtBefore(SeatStatus status, Instant cutoffTime);
}
