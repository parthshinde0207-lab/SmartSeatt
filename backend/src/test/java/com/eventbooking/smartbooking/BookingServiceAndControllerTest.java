package com.eventbooking.smartbooking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventbooking.smartbooking.dto.request.ConfirmBookingRequest;
import com.eventbooking.smartbooking.dto.request.LockSeatsRequest;
import com.eventbooking.smartbooking.entity.Event;
import com.eventbooking.smartbooking.entity.EventSeat;
import com.eventbooking.smartbooking.entity.Seat;
import com.eventbooking.smartbooking.entity.User;
import com.eventbooking.smartbooking.entity.Venue;
import com.eventbooking.smartbooking.entity.enums.EventStatus;
import com.eventbooking.smartbooking.entity.enums.Role;
import com.eventbooking.smartbooking.entity.enums.SeatStatus;
import com.eventbooking.smartbooking.repository.BookingRepository;
import com.eventbooking.smartbooking.repository.EventRepository;
import com.eventbooking.smartbooking.repository.EventSeatRepository;
import com.eventbooking.smartbooking.repository.PaymentRepository;
import com.eventbooking.smartbooking.repository.UserRepository;
import com.eventbooking.smartbooking.repository.VenueRepository;
import com.eventbooking.smartbooking.security.JwtService;
import com.eventbooking.smartbooking.service.BookingService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingServiceAndControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private BookingService bookingService;

    private User user1;
    private User user2;
    private String user1Token;
    private String user2Token;
    private Event event;
    private List<EventSeat> eventSeats;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        bookingRepository.deleteAll();
        eventSeatRepository.deleteAll();
        eventRepository.deleteAll();
        venueRepository.deleteAll();
        userRepository.deleteAll();

        user1 = createUser("Alice", "alice@test.com");
        user2 = createUser("Bob", "bob@test.com");
        user1Token = jwtService.generateToken(user1);
        user2Token = jwtService.generateToken(user2);

        Venue venue = new Venue();
        venue.setName("Metro Hall");
        venue.setAddress("10 Park Ave");
        venue.setCity("Mumbai");
        venue.setTotalCapacity(3);

        for (int i = 1; i <= 3; i++) {
            Seat s = new Seat();
            s.setSection("VIP");
            s.setRowLabel("A");
            s.setSeatNumber(i);
            s.setSeatType("VIP");
            venue.addSeat(s);
        }
        venue = venueRepository.save(venue);

        event = new Event();
        event.setVenue(venue);
        event.setTitle("Tech Summit");
        event.setDescription("Annual conference");
        event.setCategory("TECH");
        event.setEventDate(Instant.now().plus(5, ChronoUnit.DAYS));
        event.setStatus(EventStatus.UPCOMING);
        event = eventRepository.save(event);

        final Event savedEvent = event;
        eventSeats = eventSeatRepository.saveAll(
            venue.getSeats().stream().map(seat -> {
                EventSeat es = new EventSeat();
                es.setEvent(savedEvent);
                es.setSeat(seat);
                es.setPrice(new BigDecimal("1000.00"));
                es.setStatus(SeatStatus.AVAILABLE);
                return es;
            }).toList()
        );
    }

    @Test
    void shouldLockConfirmAndCancelBookingWithRefund() throws Exception {
        Long seat1Id = eventSeats.get(0).getId();
        Long seat2Id = eventSeats.get(1).getId();

        LockSeatsRequest lockReq = new LockSeatsRequest();
        lockReq.setEventId(event.getId());
        lockReq.setEventSeatIds(List.of(seat1Id, seat2Id));

        MvcResult lockResult = mockMvc.perform(post("/api/bookings/lock")
                .header("Authorization", "Bearer " + user1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(lockReq)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.totalAmount").value(2000.00))
            .andExpect(jsonPath("$.lockExpiresAt").isNotEmpty())
            .andReturn();

        JsonNode bookingJson = objectMapper.readTree(lockResult.getResponse().getContentAsString());
        Long bookingId = bookingJson.get("id").asLong();

        // User 2 trying to lock the same seat must fail with 409 Conflict
        LockSeatsRequest user2Req = new LockSeatsRequest();
        user2Req.setEventId(event.getId());
        user2Req.setEventSeatIds(List.of(seat1Id));

        mockMvc.perform(post("/api/bookings/lock")
                .header("Authorization", "Bearer " + user2Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user2Req)))
            .andExpect(status().isConflict());

        // Simulated payment failure leaves booking PENDING so user can retry
        ConfirmBookingRequest failedPay = new ConfirmBookingRequest();
        failedPay.setPaymentMethod("CARD");
        failedPay.setSimulateFailure(true);

        mockMvc.perform(post("/api/bookings/{bookingId}/confirm", bookingId)
                .header("Authorization", "Bearer " + user1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(failedPay)))
            .andExpect(status().isBadRequest());

        // Successful payment confirms booking and marks seats BOOKED
        ConfirmBookingRequest successPay = new ConfirmBookingRequest();
        successPay.setPaymentMethod("UPI");
        successPay.setSimulateFailure(false);

        mockMvc.perform(post("/api/bookings/{bookingId}/confirm", bookingId)
                .header("Authorization", "Bearer " + user1Token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(successPay)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CONFIRMED"))
            .andExpect(jsonPath("$.payment.status").value("SUCCESS"))
            .andExpect(jsonPath("$.payment.paymentMethod").value("UPI"));

        // My bookings lists the confirmed booking
        mockMvc.perform(get("/api/bookings/my")
                .header("Authorization", "Bearer " + user1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].bookingReference").value(bookingJson.get("bookingReference").asText()));

        // Cancelling booking refunds payment and frees seats back to AVAILABLE
        mockMvc.perform(post("/api/bookings/{bookingId}/cancel", bookingId)
                .header("Authorization", "Bearer " + user1Token))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"))
            .andExpect(jsonPath("$.payment.status").value("REFUNDED"));

        EventSeat releasedSeat = eventSeatRepository.findById(seat1Id).orElseThrow();
        assertThat(releasedSeat.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
    }

    @Test
    void shouldPreventDoubleBookingUnderConcurrentRequests() throws Exception {
        Long contestedSeatId = eventSeats.get(2).getId();

        LockSeatsRequest req = new LockSeatsRequest();
        req.setEventId(event.getId());
        req.setEventSeatIds(List.of(contestedSeatId));
        String payload = objectMapper.writeValueAsString(req);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        Future<Integer> future1 = pool.submit(() -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/api/bookings/lock")
                    .header("Authorization", "Bearer " + user1Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload))
                .andReturn()
                .getResponse()
                .getStatus();
        });

        Future<Integer> future2 = pool.submit(() -> {
            ready.countDown();
            start.await();
            return mockMvc.perform(post("/api/bookings/lock")
                    .header("Authorization", "Bearer " + user2Token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload))
                .andReturn()
                .getResponse()
                .getStatus();
        });

        ready.await();
        start.countDown();

        int status1 = future1.get();
        int status2 = future2.get();
        pool.shutdown();

        assertThat(List.of(status1, status2)).containsExactlyInAnyOrder(201, 409);
    }

    @Test
    void shouldReleaseExpiredSeatLocksInCleanup() {
        EventSeat seat = eventSeats.get(0);
        seat.setStatus(SeatStatus.LOCKED);
        seat.setLockedByUser(user1);
        seat.setLockExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));
        eventSeatRepository.saveAndFlush(seat);

        int releasedCount = bookingService.releaseExpiredLocks();
        assertThat(releasedCount).isEqualTo(1);

        EventSeat refreshed = eventSeatRepository.findById(seat.getId()).orElseThrow();
        assertThat(refreshed.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(refreshed.getLockedByUser()).isNull();
        assertThat(refreshed.getLockExpiresAt()).isNull();
    }

    @Test
    void shouldExposeOpenApiDocsAndEnforceAdminOnAllBookings() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("Smart Event Booking & Seat Reservation API"));

        mockMvc.perform(get("/api/admin/bookings")
                .header("Authorization", "Bearer " + user1Token))
            .andExpect(status().isForbidden());

        User admin = new User();
        admin.setFullName("Admin");
        admin.setEmail("admin-bookings@test.com");
        admin.setPasswordHash(passwordEncoder.encode("pass123"));
        admin.setRole(Role.ADMIN);
        admin = userRepository.save(admin);

        mockMvc.perform(get("/api/admin/bookings")
                .header("Authorization", "Bearer " + jwtService.generateToken(admin)))
            .andExpect(status().isOk());
    }

    private User createUser(String name, String email) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode("pass123"));
        user.setRole(Role.USER);
        return userRepository.save(user);
    }
}
