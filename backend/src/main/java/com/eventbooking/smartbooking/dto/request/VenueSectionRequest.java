package com.eventbooking.smartbooking.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Defines a seating section inside a venue so physical seats can be auto-generated.
 */
public class VenueSectionRequest {

    @NotBlank(message = "Section name is required")
    @Size(max = 50, message = "Section name must be at most 50 characters")
    private String sectionName;

    @NotBlank(message = "Seat type is required")
    @Size(max = 30, message = "Seat type must be at most 30 characters")
    private String seatType;

    @Min(value = 1, message = "Rows must be at least 1")
    @Max(value = 26, message = "Rows cannot exceed 26 per section")
    private int rows;

    @Min(value = 1, message = "Seats per row must be at least 1")
    @Max(value = 50, message = "Seats per row cannot exceed 50")
    private int seatsPerRow;

    public String getSectionName() {
        return sectionName;
    }

    public void setSectionName(String sectionName) {
        this.sectionName = sectionName;
    }

    public String getSeatType() {
        return seatType;
    }

    public void setSeatType(String seatType) {
        this.seatType = seatType;
    }

    public int getRows() {
        return rows;
    }

    public void setRows(int rows) {
        this.rows = rows;
    }

    public int getSeatsPerRow() {
        return seatsPerRow;
    }

    public void setSeatsPerRow(int seatsPerRow) {
        this.seatsPerRow = seatsPerRow;
    }
}
