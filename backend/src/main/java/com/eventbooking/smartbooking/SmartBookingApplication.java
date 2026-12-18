package com.eventbooking.smartbooking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Smart Event Booking & Seat Reservation backend.
 */
@SpringBootApplication
@EnableScheduling
public class SmartBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartBookingApplication.class, args);
    }
}
