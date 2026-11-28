package com.hospitality.auth.config;

import com.hospitality.auth.entity.Role;
import com.hospitality.auth.entity.User;
import com.hospitality.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Demo accounts so the marker can log in immediately.
 * Guarded by the "demo" profile, which is the default profile in application.yml.
 */
@Configuration
@Profile("demo")
public class DataSeeder {

    @Bean
    public CommandLineRunner seedUsers(UserRepository repository, PasswordEncoder encoder) {
        return args -> {
            seed(repository, encoder, "admin", "admin@hotel.local", "Admin@12345", Role.ADMIN, "Hotel Administrator");
            seed(repository, encoder, "frontdesk", "desk@hotel.local", "Staff@12345", Role.STAFF, "Front Desk Agent");
            seed(repository, encoder, "guest1", "guest1@mail.local", "Guest@12345", Role.GUEST, "Ramesh Kumar");
        };
    }

    private void seed(UserRepository repository, PasswordEncoder encoder, String username,
                      String email, String rawPassword, Role role, String fullName) {
        if (repository.existsByUsername(username)) {
            return;
        }
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setRole(role);
        user.setPasswordHash(encoder.encode(rawPassword));
        repository.save(user);
    }
}
