package com.eventbooking.smartbooking.dto.response;

import com.eventbooking.smartbooking.entity.enums.Role;
import java.time.Instant;

/**
 * Public-safe user profile returned by /api/auth/me (excludes passwordHash).
 */
public class UserProfileResponse {

    private Long id;
    private String fullName;
    private String email;
    private Role role;
    private Instant createdAt;

    public UserProfileResponse(Long id, String fullName, String email, Role role, Instant createdAt) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
