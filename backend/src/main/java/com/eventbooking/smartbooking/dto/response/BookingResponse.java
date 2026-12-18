package com.eventbooking.smartbooking.dto.response;

import com.eventbooking.smartbooking.entity.enums.BookingStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Full booking summary returned after locking seats, confirming payment, or viewing booking history.
 */
public class BookingResponse {

    private Long id;
    private String bookingReference;
    private Long userId;
    private String customerName;
    private String customerEmail;
    private Long eventId;
    private String eventTitle;
    private Instant eventDate;
    private String venueName;
    private String city;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private Instant lockExpiresAt;
    private Instant createdAt;
    private List<BookingItemResponse> seats;
    private PaymentResponse payment;

    public BookingResponse(
        Long id,
        String bookingReference,
        Long userId,
        String customerName,
        String customerEmail,
        Long eventId,
        String eventTitle,
        Instant eventDate,
        String venueName,
        String city,
        BigDecimal totalAmount,
        BookingStatus status,
        Instant lockExpiresAt,
        Instant createdAt,
        List<BookingItemResponse> seats,
        PaymentResponse payment
    ) {
        this.id = id;
        this.bookingReference = bookingReference;
        this.userId = userId;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.eventId = eventId;
        this.eventTitle = eventTitle;
        this.eventDate = eventDate;
        this.venueName = venueName;
        this.city = city;
        this.totalAmount = totalAmount;
        this.status = status;
        this.lockExpiresAt = lockExpiresAt;
        this.createdAt = createdAt;
        this.seats = seats;
        this.payment = payment;
    }

    public Long getId() {
        return id;
    }

    public String getBookingReference() {
        return bookingReference;
    }

    public Long getUserId() {
        return userId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public Long getEventId() {
        return eventId;
    }

    public String getEventTitle() {
        return eventTitle;
    }

    public Instant getEventDate() {
        return eventDate;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getCity() {
        return city;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getLockExpiresAt() {
        return lockExpiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<BookingItemResponse> getSeats() {
        return seats;
    }

    public PaymentResponse getPayment() {
        return payment;
    }
}
