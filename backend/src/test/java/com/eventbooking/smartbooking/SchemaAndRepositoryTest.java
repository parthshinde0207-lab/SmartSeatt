package com.eventbooking.smartbooking;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventbooking.smartbooking.entity.Booking;
import com.eventbooking.smartbooking.entity.BookingItem;
import com.eventbooking.smartbooking.entity.Event;
import com.eventbooking.smartbooking.entity.EventSeat;
import com.eventbooking.smartbooking.entity.Payment;
import com.eventbooking.smartbooking.entity.Seat;
import com.eventbooking.smartbooking.entity.User;
import com.eventbooking.smartbooking.entity.Venue;
import com.eventbooking.smartbooking.entity.enums.BookingStatus;
import com.eventbooking.smartbooking.entity.enums.EventStatus;
import com.eventbooking.smartbooking.entity.enums.PaymentStatus;
import com.eventbooking.smartbooking.entity.enums.Role;
import com.eventbooking.smartbooking.entity.enums.SeatStatus;
import com.eventbooking.smartbooking.repository.BookingRepository;
import com.eventbooking.smartbooking.repository.EventRepository;
import com.eventbooking.smartbooking.repository.EventSeatRepository;
import com.eventbooking.smartbooking.repository.PaymentRepository;
import com.eventbooking.smartbooking.repository.UserRepository;
import com.eventbooking.smartbooking.repository.VenueRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class SchemaAndRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VenueRepository venueRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private EventSeatRepository eventSeatRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void shouldPersistAndQueryFullDomainModel() {
        User user = new User();
        user.setFullName("Alice Customer");
        user.setEmail("alice@example.com");
        user.setPasswordHash("hashed-password");
        user.setRole(Role.USER);
        user = userRepository.save(user);

        Venue venue = new Venue();
        venue.setName("Grand City Arena");
        venue.setAddress("100 Main St");
        venue.setCity("Bengaluru");
        venue.setTotalCapacity(1);

        Seat seat = new Seat();
        seat.setSection("VIP");
        seat.setRowLabel("A");
        seat.setSeatNumber(1);
        seat.setSeatType("VIP");
        venue.addSeat(seat);
        venue = venueRepository.save(venue);

        Event event = new Event();
        event.setVenue(venue);
        event.setTitle("Acoustic Night");
        event.setDescription("Live acoustic concert");
        event.setCategory("MUSIC");
        event.setEventDate(Instant.now().plus(7, ChronoUnit.DAYS));
        event.setStatus(EventStatus.UPCOMING);
        event = eventRepository.save(event);

        EventSeat eventSeat = new EventSeat();
        eventSeat.setEvent(event);
        eventSeat.setSeat(venue.getSeats().get(0));
        eventSeat.setPrice(new BigDecimal("1500.00"));
        eventSeat.setStatus(SeatStatus.BOOKED);
        eventSeat = eventSeatRepository.saveAndFlush(eventSeat);

        Booking booking = new Booking();
        booking.setBookingReference("EVT-2026-00001");
        booking.setUser(user);
        booking.setEvent(event);
        booking.setTotalAmount(new BigDecimal("1500.00"));
        booking.setStatus(BookingStatus.CONFIRMED);

        BookingItem item = new BookingItem();
        item.setEventSeat(eventSeat);
        item.setPriceAtBooking(new BigDecimal("1500.00"));
        booking.addItem(item);
        booking = bookingRepository.save(booking);

        Payment payment = new Payment();
        payment.setBooking(booking);
        payment.setPaymentMethod("CARD");
        payment.setTransactionId("TXN-123456");
        payment.setAmount(new BigDecimal("1500.00"));
        payment.setStatus(PaymentStatus.SUCCESS);
        paymentRepository.saveAndFlush(payment);

        List<EventSeat> seats = eventSeatRepository
            .findByEventIdOrderBySeatSectionAscSeatRowLabelAscSeatSeatNumberAsc(event.getId());

        assertThat(seats).hasSize(1);
        assertThat(seats.get(0).getVersion()).isNotNull();
        assertThat(bookingRepository.findByBookingReference("EVT-2026-00001")).isPresent();
        assertThat(paymentRepository.findByBookingId(booking.getId())).isPresent();
    }
}
