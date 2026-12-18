package com.eventbooking.smartbooking.dto.response;

import java.util.List;

/**
 * Venue summary and section breakdown returned after creation or listing.
 */
public class VenueResponse {

    private Long id;
    private String name;
    private String address;
    private String city;
    private Integer totalCapacity;
    private List<String> sections;

    public VenueResponse(
        Long id,
        String name,
        String address,
        String city,
        Integer totalCapacity,
        List<String> sections
    ) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.city = city;
        this.totalCapacity = totalCapacity;
        this.sections = sections;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public String getCity() {
        return city;
    }

    public Integer getTotalCapacity() {
        return totalCapacity;
    }

    public List<String> getSections() {
        return sections;
    }
}
