package com.eventbooking.smartbooking.dto.response;

import com.eventbooking.smartbooking.entity.enums.SeatStatus;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Single seat entry in an event's interactive seat map.
 */
public class EventSeatResponse {

    private Long eventSeatId;
    private Long seatId;
    private String section;
    private String rowLabel;
    private Integer seatNumber;
    private String seatType;
    private BigDecimal price;
    private SeatStatus status;
    private Instant lockExpiresAt;
    private boolean lockedByCurrentUser;

    public EventSeatResponse(
        Long eventSeatId,
        Long seatId,
        String section,
        String rowLabel,
        Integer seatNumber,
        String seatType,
        BigDecimal price,
        SeatStatus status,
        Instant lockExpiresAt,
        boolean lockedByCurrentUser
    ) {
        this.eventSeatId = eventSeatId;
        this.seatId = seatId;
        this.section = section;
        this.rowLabel = rowLabel;
        this.seatNumber = seatNumber;
        this.seatType = seatType;
        this.price = price;
        this.status = status;
        this.lockExpiresAt = lockExpiresAt;
        this.lockedByCurrentUser = lockedByCurrentUser;
    }

    public Long getEventSeatId() {
        return eventSeatId;
    }

    public Long getSeatId() {
        return seatId;
    }

    public String getSection() {
        return section;
    }

    public String getRowLabel() {
        return rowLabel;
    }

    public Integer getSeatNumber() {
        return seatNumber;
    }

    public String getSeatType() {
        return seatType;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public SeatStatus getStatus() {
        return status;
    }

    public Instant getLockExpiresAt() {
        return lockExpiresAt;
    }

    public boolean isLockedByCurrentUser() {
        return lockedByCurrentUser;
    }
}
