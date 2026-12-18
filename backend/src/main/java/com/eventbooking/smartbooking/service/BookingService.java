package com.eventbooking.smartbooking.service;

import com.eventbooking.smartbooking.dto.request.ConfirmBookingRequest;
import com.eventbooking.smartbooking.dto.request.LockSeatsRequest;
import com.eventbooking.smartbooking.dto.response.BookingItemResponse;
import com.eventbooking.smartbooking.dto.response.BookingResponse;
import com.eventbooking.smartbooking.dto.response.PaymentResponse;
import com.eventbooking.smartbooking.entity.Booking;
import com.eventbooking.smartbooking.entity.BookingItem;
import com.eventbooking.smartbooking.entity.Event;
import com.eventbooking.smartbooking.entity.EventSeat;
import com.eventbooking.smartbooking.entity.Payment;
import com.eventbooking.smartbooking.entity.Seat;
import com.eventbooking.smartbooking.entity.User;
import com.eventbooking.smartbooking.entity.enums.BookingStatus;
import com.eventbooking.smartbooking.entity.enums.EventStatus;
import com.eventbooking.smartbooking.entity.enums.PaymentStatus;
import com.eventbooking.smartbooking.entity.enums.SeatStatus;
import com.eventbooking.smartbooking.exception.BadRequestException;
import com.eventbooking.smartbooking.exception.ResourceNotFoundException;
import com.eventbooking.smartbooking.exception.SeatConflictException;
import com.eventbooking.smartbooking.repository.BookingRepository;
import com.eventbooking.smartbooking.repository.EventRepository;
import com.eventbooking.smartbooking.repository.EventSeatRepository;
import com.eventbooking.smartbooking.repository.PaymentRepository;
import com.eventbooking.smartbooking.repository.UserRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Core reservation engine handling atomic seat locking, payment confirmation, cancellations, and lock expiry.
 */
@Service
public class BookingService {

    private final BookingRepository bookingRepository;
    private final EventRepository eventRepository;
    private final EventSeatRepository eventSeatRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final long seatLockMinutes;

    public BookingService(
        BookingRepository bookingRepository,
        EventRepository eventRepository,
        EventSeatRepository eventSeatRepository,
        PaymentRepository paymentRepository,
        UserRepository userRepository,
        @Value("${app.booking.seat-lock-minutes:10}") long seatLockMinutes
    ) {
        this.bookingRepository = bookingRepository;
        this.eventRepository = eventRepository;
        this.eventSeatRepository = eventSeatRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.seatLockMinutes = seatLockMinutes;
    }

    /**
     * Atomically locks selected seats for a user and creates a PENDING booking.
     */
    @Transactional
    public BookingResponse lockSeats(LockSeatsRequest request, Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Event event = eventRepository.findByIdWithVenue(request.getEventId())
            .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + request.getEventId()));

        if (event.getStatus() != EventStatus.UPCOMING) {
            throw new BadRequestException("Cannot book seats for an event with status: " + event.getStatus());
        }

        // Deduplicate and sort IDs ascending to acquire row locks in consistent order and avoid deadlocks.
        List<Long> sortedSeatIds = new LinkedHashSet<>(request.getEventSeatIds()).stream()
            .sorted()
            .toList();

        List<EventSeat> seats = eventSeatRepository.findAllByIdInForUpdate(sortedSeatIds);
        if (seats.size() != sortedSeatIds.size()) {
            throw new ResourceNotFoundException("One or more requested seats do not exist");
        }

        Instant now = Instant.now();
        Instant lockExpiresAt = now.plus(seatLockMinutes, ChronoUnit.MINUTES);

        BigDecimal totalAmount = BigDecimal.ZERO;
        for (EventSeat eventSeat : seats) {
            if (!eventSeat.getEvent().getId().equals(event.getId())) {
                throw new BadRequestException("All selected seats must belong to the requested event");
            }
            validateSeatAvailableForUser(eventSeat, userId, now);

            eventSeat.setStatus(SeatStatus.LOCKED);
            eventSeat.setLockedByUser(user);
            eventSeat.setLockExpiresAt(lockExpiresAt);
            totalAmount = totalAmount.add(eventSeat.getPrice());
        }

        eventSeatRepository.saveAll(seats);

        Booking booking = new Booking();
        booking.setBookingReference(generateBookingReference());
        booking.setUser(user);
        booking.setEvent(event);
        booking.setTotalAmount(totalAmount);
        booking.setStatus(BookingStatus.PENDING);

        for (EventSeat eventSeat : seats) {
            BookingItem item = new BookingItem();
            item.setEventSeat(eventSeat);
            item.setPriceAtBooking(eventSeat.getPrice());
            booking.addItem(item);
        }

        Booking saved = bookingRepository.save(booking);
        return toBookingResponse(saved, null);
    }

    /**
     * Completes simulated payment and permanently converts LOCKED seats to BOOKED.
     */
    @Transactional
    public BookingResponse confirmBooking(Long bookingId, ConfirmBookingRequest request, Long userId) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You cannot confirm another user's booking");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BadRequestException("Only PENDING bookings can be confirmed. Current status: " + booking.getStatus());
        }

        List<Long> seatIds = booking.getItems().stream()
            .map(item -> item.getEventSeat().getId())
            .sorted()
            .toList();
        List<EventSeat> lockedSeats = eventSeatRepository.findAllByIdInForUpdate(seatIds);

        Instant now = Instant.now();
        for (EventSeat es : lockedSeats) {
            boolean heldByUser = es.getStatus() == SeatStatus.LOCKED
                && es.getLockedByUser() != null
                && es.getLockedByUser().getId().equals(userId)
                && es.getLockExpiresAt() != null
                && es.getLockExpiresAt().isAfter(now);

            if (!heldByUser) {
                throw new SeatConflictException(
                    "Your hold on seat " + formatSeatLabel(es.getSeat()) + " has expired or is no longer active."
                );
            }
        }

        if (request.isSimulateFailure()) {
            throw new BadRequestException(
                "Payment declined (simulated). Your seats remain held until the timer expires."
            );
        }

        for (EventSeat es : lockedSeats) {
            es.setStatus(SeatStatus.BOOKED);
            es.setLockedByUser(null);
            es.setLockExpiresAt(null);
        }
        eventSeatRepository.saveAll(lockedSeats);

        booking.setStatus(BookingStatus.CONFIRMED);
        Booking savedBooking = bookingRepository.save(booking);

        Payment payment = new Payment();
        payment.setBooking(savedBooking);
        payment.setPaymentMethod(request.getPaymentMethod().trim().toUpperCase());
        payment.setTransactionId("TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase());
        payment.setAmount(savedBooking.getTotalAmount());
        payment.setStatus(PaymentStatus.SUCCESS);
        Payment savedPayment = paymentRepository.save(payment);

        return toBookingResponse(savedBooking, savedPayment);
    }

    /**
     * Cancels a PENDING or CONFIRMED booking and releases its seats back to AVAILABLE.
     */
    @Transactional
    public BookingResponse cancelBooking(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You cannot cancel another user's booking");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED || booking.getStatus() == BookingStatus.EXPIRED) {
            throw new BadRequestException("Booking is already " + booking.getStatus());
        }

        List<Long> seatIds = booking.getItems().stream()
            .map(item -> item.getEventSeat().getId())
            .sorted()
            .toList();
        List<EventSeat> seats = eventSeatRepository.findAllByIdInForUpdate(seatIds);

        Long ownerId = booking.getUser().getId();
        for (EventSeat es : seats) {
            boolean lockedByOwner = es.getStatus() == SeatStatus.LOCKED
                && es.getLockedByUser() != null
                && es.getLockedByUser().getId().equals(ownerId);

            if (es.getStatus() == SeatStatus.BOOKED || lockedByOwner) {
                es.setStatus(SeatStatus.AVAILABLE);
                es.setLockedByUser(null);
                es.setLockExpiresAt(null);
            }
        }
        eventSeatRepository.saveAll(seats);

        booking.setStatus(BookingStatus.CANCELLED);
        Booking savedBooking = bookingRepository.save(booking);

        Payment payment = paymentRepository.findByBookingId(bookingId).orElse(null);
        if (payment != null && payment.getStatus() == PaymentStatus.SUCCESS) {
            payment.setStatus(PaymentStatus.REFUNDED);
            payment = paymentRepository.save(payment);
        }

        return toBookingResponse(savedBooking, payment);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getMyBookings(Long userId) {
        List<Booking> bookings = bookingRepository.findByUserIdWithDetails(userId);
        return mapBookingsWithPayments(bookings);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBookingById(Long bookingId, Long userId, boolean isAdmin) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!isAdmin && !booking.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("You do not have permission to view this booking");
        }

        Payment payment = paymentRepository.findByBookingId(bookingId).orElse(null);
        return toBookingResponse(booking, payment);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getAllBookings() {
        List<Booking> bookings = bookingRepository.findAllWithDetails();
        return mapBookingsWithPayments(bookings);
    }

    /**
     * Releases all expired temporary seat holds and marks timed-out PENDING bookings as EXPIRED.
     */
    @Transactional
    public int releaseExpiredLocks() {
        Instant now = Instant.now();
        List<EventSeat> expiredSeats = eventSeatRepository.findByStatusAndLockExpiresAtBefore(SeatStatus.LOCKED, now);

        for (EventSeat es : expiredSeats) {
            es.setStatus(SeatStatus.AVAILABLE);
            es.setLockedByUser(null);
            es.setLockExpiresAt(null);
        }
        if (!expiredSeats.isEmpty()) {
            eventSeatRepository.saveAll(expiredSeats);
        }

        Instant bookingCutoff = now.minus(seatLockMinutes, ChronoUnit.MINUTES);
        List<Booking> expiredBookings = bookingRepository.findByStatusAndCreatedAtBefore(
            BookingStatus.PENDING,
            bookingCutoff
        );
        for (Booking booking : expiredBookings) {
            booking.setStatus(BookingStatus.EXPIRED);
        }
        if (!expiredBookings.isEmpty()) {
            bookingRepository.saveAll(expiredBookings);
        }

        return expiredSeats.size();
    }

    private void validateSeatAvailableForUser(EventSeat es, Long userId, Instant now) {
        if (es.getStatus() == SeatStatus.BOOKED) {
            throw new SeatConflictException("Seat " + formatSeatLabel(es.getSeat()) + " is already booked");
        }
        if (es.getStatus() == SeatStatus.LOCKED
            && es.getLockExpiresAt() != null
            && es.getLockExpiresAt().isAfter(now)) {
            boolean lockedBySameUser = es.getLockedByUser() != null && es.getLockedByUser().getId().equals(userId);
            if (!lockedBySameUser) {
                throw new SeatConflictException(
                    "Seat " + formatSeatLabel(es.getSeat()) + " is currently held by another user"
                );
            }
        }
    }

    private List<BookingResponse> mapBookingsWithPayments(List<Booking> bookings) {
        if (bookings.isEmpty()) {
            return List.of();
        }
        Map<Long, Payment> paymentsByBookingId = paymentRepository.findAll().stream()
            .collect(Collectors.toMap(p -> p.getBooking().getId(), Function.identity(), (a, b) -> a));

        return bookings.stream()
            .map(b -> toBookingResponse(b, paymentsByBookingId.get(b.getId())))
            .toList();
    }

    private BookingResponse toBookingResponse(Booking booking, Payment payment) {
        Event event = booking.getEvent();
        User user = booking.getUser();

        List<BookingItemResponse> seatItems = booking.getItems().stream()
            .map(item -> {
                Seat seat = item.getEventSeat().getSeat();
                return new BookingItemResponse(
                    item.getEventSeat().getId(),
                    seat.getSection(),
                    seat.getRowLabel(),
                    seat.getSeatNumber(),
                    seat.getSeatType(),
                    item.getPriceAtBooking()
                );
            })
            .toList();

        Instant lockExpiresAt = null;
        if (booking.getStatus() == BookingStatus.PENDING && !booking.getItems().isEmpty()) {
            lockExpiresAt = booking.getItems().get(0).getEventSeat().getLockExpiresAt();
        }

        PaymentResponse paymentResponse = payment == null ? null : new PaymentResponse(
            payment.getId(),
            payment.getPaymentMethod(),
            payment.getTransactionId(),
            payment.getAmount(),
            payment.getStatus(),
            payment.getPaidAt()
        );

        return new BookingResponse(
            booking.getId(),
            booking.getBookingReference(),
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            event.getId(),
            event.getTitle(),
            event.getEventDate(),
            event.getVenue().getName(),
            event.getVenue().getCity(),
            booking.getTotalAmount(),
            booking.getStatus(),
            lockExpiresAt,
            booking.getCreatedAt(),
            seatItems,
            paymentResponse
        );
    }

    private String formatSeatLabel(Seat seat) {
        return seat.getSection() + " " + seat.getRowLabel() + seat.getSeatNumber();
    }

    private String generateBookingReference() {
        return "EVT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}
