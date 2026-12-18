package com.eventbooking.smartbooking.dto.response;

import java.math.BigDecimal;

/**
 * Single seat line-item shown inside a booking summary or ticket.
 */
public class BookingItemResponse {

    private Long eventSeatId;
    private String section;
    private String rowLabel;
    private Integer seatNumber;
    private String seatType;
    private BigDecimal price;

    public BookingItemResponse(
        Long eventSeatId,
        String section,
        String rowLabel,
        Integer seatNumber,
        String seatType,
        BigDecimal price
    ) {
        this.eventSeatId = eventSeatId;
        this.section = section;
        this.rowLabel = rowLabel;
        this.seatNumber = seatNumber;
        this.seatType = seatType;
        this.price = price;
    }

    public Long getEventSeatId() {
        return eventSeatId;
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
}
