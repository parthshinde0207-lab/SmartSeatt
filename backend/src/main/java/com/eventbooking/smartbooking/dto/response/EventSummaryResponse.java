package com.eventbooking.smartbooking.dto.response;

import com.eventbooking.smartbooking.entity.enums.EventStatus;
import java.math.BigDecimal;
import java.time.Instant;

/**
 * Event card and detail payload including venue info, seat counts, and price range.
 */
public class EventSummaryResponse {

    private Long id;
    private String title;
    private String description;
    private String category;
    private Instant eventDate;
    private EventStatus status;
    private String imageUrl;
    private Long venueId;
    private String venueName;
    private String venueAddress;
    private String city;
    private long totalSeats;
    private long availableSeats;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;

    public EventSummaryResponse(
        Long id,
        String title,
        String description,
        String category,
        Instant eventDate,
        EventStatus status,
        String imageUrl,
        Long venueId,
        String venueName,
        String venueAddress,
        String city,
        long totalSeats,
        long availableSeats,
        BigDecimal minPrice,
        BigDecimal maxPrice
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.eventDate = eventDate;
        this.status = status;
        this.imageUrl = imageUrl;
        this.venueId = venueId;
        this.venueName = venueName;
        this.venueAddress = venueAddress;
        this.city = city;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public Instant getEventDate() {
        return eventDate;
    }

    public EventStatus getStatus() {
        return status;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public Long getVenueId() {
        return venueId;
    }

    public String getVenueName() {
        return venueName;
    }

    public String getVenueAddress() {
        return venueAddress;
    }

    public String getCity() {
        return city;
    }

    public long getTotalSeats() {
        return totalSeats;
    }

    public long getAvailableSeats() {
        return availableSeats;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }
}
