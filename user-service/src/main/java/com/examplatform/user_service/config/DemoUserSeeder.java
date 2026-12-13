package com.examplatform.user_service.config;

import com.examplatform.user_service.entity.Role;
import com.examplatform.user_service.entity.User;
import com.examplatform.user_service.repository.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DemoUserSeeder {

    @Bean
    public ApplicationRunner seedDefaultUsers(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            seedIfMissing(userRepository, passwordEncoder, "Admin", "User", "admin@example.com", "Password123!", Role.ADMIN);
            seedIfMissing(userRepository, passwordEncoder, "Alice", "Teacher", "teacher@example.com", "Password123!", Role.TEACHER);
            seedIfMissing(userRepository, passwordEncoder, "Bob", "Student", "student@example.com", "Password123!", Role.STUDENT);
        };
    }

    private void seedIfMissing(UserRepository repo, PasswordEncoder encoder,
                               String firstName, String lastName, String email, String rawPassword, Role role) {
        if (!repo.existsByEmail(email)) {
            repo.save(new User(firstName, lastName, email, encoder.encode(rawPassword), role));
        }
    }
}