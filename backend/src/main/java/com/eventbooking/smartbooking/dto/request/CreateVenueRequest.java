package com.eventbooking.smartbooking.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Payload for creating a venue along with its physical seating sections.
 */
public class CreateVenueRequest {

    @NotBlank(message = "Venue name is required")
    @Size(max = 150, message = "Venue name must be at most 150 characters")
    private String name;

    @NotBlank(message = "Address is required")
    @Size(max = 255, message = "Address must be at most 255 characters")
    private String address;

    @NotBlank(message = "City is required")
    @Size(max = 100, message = "City must be at most 100 characters")
    private String city;

    @NotEmpty(message = "At least one seating section is required")
    @Valid
    private List<VenueSectionRequest> sections;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public List<VenueSectionRequest> getSections() {
        return sections;
    }

    public void setSections(List<VenueSectionRequest> sections) {
        this.sections = sections;
    }
}
