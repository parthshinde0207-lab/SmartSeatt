package com.eventbooking.smartbooking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventbooking.smartbooking.dto.request.LoginRequest;
import com.eventbooking.smartbooking.dto.request.RegisterRequest;
import com.eventbooking.smartbooking.entity.User;
import com.eventbooking.smartbooking.repository.BookingRepository;
import com.eventbooking.smartbooking.repository.EventRepository;
import com.eventbooking.smartbooking.repository.EventSeatRepository;
import com.eventbooking.smartbooking.repository.PaymentRepository;
import com.eventbooking.smartbooking.repository.UserRepository;
import com.eventbooking.smartbooking.repository.VenueRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private EventSeatRepository eventSeatRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private VenueRepository venueRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        bookingRepository.deleteAll();
        eventSeatRepository.deleteAll();
        eventRepository.deleteAll();
        venueRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void shouldRegisterLoginAndAccessProtectedEndpoint() throws Exception {
        RegisterRequest register = new RegisterRequest();
        register.setFullName("Bob Builder");
        register.setEmail("Bob@Example.com");
        register.setPassword("secret123");

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.email").value("bob@example.com"))
            .andExpect(jsonPath("$.role").value("USER"))
            .andReturn();

        User saved = userRepository.findByEmail("bob@example.com").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("secret123");
        assertThat(saved.getPasswordHash()).startsWith("$2");

        // Duplicate email should return 409 Conflict
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isConflict());

        // Login should issue a valid JWT
        LoginRequest login = new LoginRequest();
        login.setEmail("bob@example.com");
        login.setPassword("secret123");

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String jwt = loginJson.get("token").asText();
        assertThat(jwt).isNotBlank();

        // Accessing /me without token should fail with 401
        mockMvc.perform(get("/api/auth/me"))
            .andExpect(status().isUnauthorized());

        // Accessing /me with Bearer JWT should succeed
        mockMvc.perform(get("/api/auth/me")
                .header("Authorization", "Bearer " + jwt))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.fullName").value("Bob Builder"))
            .andExpect(jsonPath("$.email").value("bob@example.com"));

        // Wrong password should return 401 Unauthorized
        login.setPassword("wrong-pass");
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
            .andExpect(status().isUnauthorized());
    }
}
