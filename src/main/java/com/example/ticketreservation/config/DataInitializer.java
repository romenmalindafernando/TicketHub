package com.example.ticketreservation.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.example.ticketreservation.model.Role;
import com.example.ticketreservation.model.User;
import com.example.ticketreservation.repository.UserRepository;
import com.example.ticketreservation.service.AuthService;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    @Value("${ORGANIZER_PASSWORD:}")
    private String organizerPassword;

    public DataInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    @Override
    public void run(String... args) {

        createAccount(
            "admin",
            adminPassword,
            "TicketHub Administrator",
            Role.ADMIN
        );

        createAccount(
            "organizer",
            organizerPassword,
            "TicketHub Organizer",
            Role.ORGANIZER
        );
    }

    private void createAccount(
            String username,
            String password,
            String fullName,
            Role role) {

        if (userRepository.existsByUsername(username)) {
            return;
        }

        if (password == null || password.isBlank()) {

            System.out.println(
                "Account initialization skipped: " + username
            );

            return;
        }

        authService.validatePassword(password);

        User user = new User();

        user.username = username;

        user.password = passwordEncoder.encode(password);

        user.fullName = fullName;

        user.role = role;

        userRepository.save(user);

        System.out.println(
            "Initial account created: " + username
        );
    }
}