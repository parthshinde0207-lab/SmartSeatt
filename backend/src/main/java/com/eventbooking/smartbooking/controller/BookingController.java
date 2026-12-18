package com.eventbooking.smartbooking.controller;

import com.eventbooking.smartbooking.dto.request.ConfirmBookingRequest;
import com.eventbooking.smartbooking.dto.request.LockSeatsRequest;
import com.eventbooking.smartbooking.dto.response.BookingResponse;
import com.eventbooking.smartbooking.entity.enums.Role;
import com.eventbooking.smartbooking.security.CustomUserDetails;
import com.eventbooking.smartbooking.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Authenticated customer endpoints for reserving seats, paying, viewing tickets, and cancelling.
 */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/lock")
    public ResponseEntity<BookingResponse> lockSeats(
        @Valid @RequestBody LockSeatsRequest request,
        @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(bookingService.lockSeats(request, currentUser.getUserId()));
    }

    @PostMapping("/{bookingId}/confirm")
    public ResponseEntity<BookingResponse> confirmBooking(
        @PathVariable Long bookingId,
        @Valid @RequestBody ConfirmBookingRequest request,
        @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(
            bookingService.confirmBooking(bookingId, request, currentUser.getUserId())
        );
    }

    @PostMapping("/{bookingId}/cancel")
    public ResponseEntity<BookingResponse> cancelBooking(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        boolean isAdmin = currentUser.getUser().getRole() == Role.ADMIN;
        return ResponseEntity.ok(
            bookingService.cancelBooking(bookingId, currentUser.getUserId(), isAdmin)
        );
    }

    @GetMapping("/my")
    public ResponseEntity<List<BookingResponse>> getMyBookings(
        @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        return ResponseEntity.ok(bookingService.getMyBookings(currentUser.getUserId()));
    }

    @GetMapping("/{bookingId}")
    public ResponseEntity<BookingResponse> getBookingById(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal CustomUserDetails currentUser
    ) {
        boolean isAdmin = currentUser.getUser().getRole() == Role.ADMIN;
        return ResponseEntity.ok(
            bookingService.getBookingById(bookingId, currentUser.getUserId(), isAdmin)
        );
    }
}
