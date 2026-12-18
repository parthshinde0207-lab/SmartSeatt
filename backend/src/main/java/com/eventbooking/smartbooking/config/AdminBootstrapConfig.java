package com.eventbooking.smartbooking.config;

import com.eventbooking.smartbooking.entity.User;
import com.eventbooking.smartbooking.entity.enums.Role;
import com.eventbooking.smartbooking.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Seeds a default local Admin account on startup when enabled so beginners can test admin APIs immediately.
 */
@Configuration
@ConditionalOnProperty(name = "app.bootstrap.admin.enabled", havingValue = "true", matchIfMissing = true)
public class AdminBootstrapConfig {

    @Bean
    CommandLineRunner seedDefaultAdmin(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.bootstrap.admin.email:admin@smartbooking.com}") String adminEmail,
        @Value("${app.bootstrap.admin.password:Admin@123}") String adminPassword
    ) {
        return args -> {
            String normalizedEmail = adminEmail.trim().toLowerCase();
            if (!userRepository.existsByEmail(normalizedEmail)) {
                User admin = new User();
                admin.setFullName("System Admin");
                admin.setEmail(normalizedEmail);
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                admin.setRole(Role.ADMIN);
                userRepository.save(admin);
            }
        };
    }
}
