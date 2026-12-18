package com.eventbooking.smartbooking;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventbooking.smartbooking.dto.request.CreateEventRequest;
import com.eventbooking.smartbooking.dto.request.CreateVenueRequest;
import com.eventbooking.smartbooking.dto.request.VenueSectionRequest;
import com.eventbooking.smartbooking.entity.User;
import com.eventbooking.smartbooking.entity.enums.Role;
import com.eventbooking.smartbooking.repository.BookingRepository;
import com.eventbooking.smartbooking.repository.EventRepository;
import com.eventbooking.smartbooking.repository.EventSeatRepository;
import com.eventbooking.smartbooking.repository.PaymentRepository;
import com.eventbooking.smartbooking.repository.UserRepository;
import com.eventbooking.smartbooking.repository.VenueRepository;
import com.eventbooking.smartbooking.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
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
class VenueAndEventControllerTest {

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
    private PaymentRepository paymentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private EventSeatRepository eventSeatRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private String adminToken;
    private String customerToken;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        bookingRepository.deleteAll();
        eventSeatRepository.deleteAll();
        eventRepository.deleteAll();
        venueRepository.deleteAll();
        userRepository.deleteAll();

        User admin = new User();
        admin.setFullName("Admin User");
        admin.setEmail("admin@test.com");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setRole(Role.ADMIN);
        admin = userRepository.save(admin);
        adminToken = jwtService.generateToken(admin);

        User customer = new User();
        customer.setFullName("Customer User");
        customer.setEmail("user@test.com");
        customer.setPasswordHash(passwordEncoder.encode("user123"));
        customer.setRole(Role.USER);
        customer = userRepository.save(customer);
        customerToken = jwtService.generateToken(customer);
    }

    @Test
    void shouldEnforceAdminRoleAndServePublicEventsAndSeatMap() throws Exception {
        CreateVenueRequest venueRequest = createSampleVenueRequest();

        // Regular customer must be rejected with 403 Forbidden
        mockMvc.perform(post("/api/admin/venues")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(venueRequest)))
            .andExpect(status().isForbidden());

        // Admin creates venue (2 VIP rows * 3 seats + 1 REGULAR row * 4 seats = 10 total seats)
        MvcResult venueResult = mockMvc.perform(post("/api/admin/venues")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(venueRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.name").value("Starlight Arena"))
            .andExpect(jsonPath("$.totalCapacity").value(10))
            .andReturn();

        Long venueId = objectMapper.readTree(venueResult.getResponse().getContentAsString()).get("id").asLong();

        CreateEventRequest eventRequest = new CreateEventRequest();
        eventRequest.setVenueId(venueId);
        eventRequest.setTitle("Jazz Under Stars");
        eventRequest.setDescription("Live jazz evening");
        eventRequest.setCategory("MUSIC");
        eventRequest.setEventDate(Instant.now().plus(10, ChronoUnit.DAYS));
        eventRequest.setSectionPrices(Map.of(
            "VIP", new BigDecimal("2000.00"),
            "REGULAR", new BigDecimal("800.00")
        ));

        MvcResult eventResult = mockMvc.perform(post("/api/admin/events")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(eventRequest)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.totalSeats").value(10))
            .andExpect(jsonPath("$.availableSeats").value(10))
            .andExpect(jsonPath("$.minPrice").value(800.00))
            .andExpect(jsonPath("$.maxPrice").value(2000.00))
            .andReturn();

        JsonNode eventJson = objectMapper.readTree(eventResult.getResponse().getContentAsString());
        Long eventId = eventJson.get("id").asLong();

        // Public search without token should return the event
        mockMvc.perform(get("/api/events").param("search", "bengaluru").param("category", "music"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].title").value("Jazz Under Stars"));

        // Public seat map without token should list all 10 AVAILABLE seats
        mockMvc.perform(get("/api/events/{eventId}/seats", eventId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.seats", hasSize(10)))
            .andExpect(jsonPath("$.seats[0].status").value("AVAILABLE"));

        // Admin can cancel event
        mockMvc.perform(patch("/api/admin/events/{eventId}/cancel", eventId)
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    private CreateVenueRequest createSampleVenueRequest() {
        VenueSectionRequest vip = new VenueSectionRequest();
        vip.setSectionName("VIP");
        vip.setSeatType("VIP");
        vip.setRows(2);
        vip.setSeatsPerRow(3);

        VenueSectionRequest regular = new VenueSectionRequest();
        regular.setSectionName("REGULAR");
        regular.setSeatType("STANDARD");
        regular.setRows(1);
        regular.setSeatsPerRow(4);

        CreateVenueRequest req = new CreateVenueRequest();
        req.setName("Starlight Arena");
        req.setAddress("42 MG Road");
        req.setCity("Bengaluru");
        req.setSections(List.of(vip, regular));
        return req;
    }
}
