package com.example.ticketreservation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import com.example.ticketreservation.model.User;
import com.example.ticketreservation.model.Role;
import com.example.ticketreservation.security.JwtService;

class JwtServiceTest {

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {

        jwtService = new JwtService(
            "TicketReservationLab09SecretKeyForHS384Sign!!!!!",
            3600000
        );

        user = new User();
        user.id = "test-user-001";
        user.username = "testcustomer";
        user.fullName = "Test Customer";
        user.role = Role.CUSTOMER;
    }

    @Test
    void shouldGenerateValidToken() {

        String token = jwtService.generateToken(user);

        assertNotNull(token);
        assertTrue(jwtService.isTokenValid(token));
    }

    @Test
    void shouldExtractCorrectUsername() {

        String token = jwtService.generateToken(user);

        assertEquals(
            "testcustomer",
            jwtService.extractUsername(token)
        );
    }

    @Test
    void shouldContainCorrectRole() {

        String token = jwtService.generateToken(user);

        assertEquals(
            "CUSTOMER",
            jwtService.extractClaims(token).get("role")
        );
    }

    @Test
    void shouldRejectInvalidToken() {

        assertFalse(
            jwtService.isTokenValid("invalid-token")
        );
    }

    @Test
    void shouldRejectTamperedToken() {

        String token = jwtService.generateToken(user);

        String[] parts = token.split("\\.");

        String signature = parts[2];

        char replacement =
            signature.charAt(0) == 'A' ? 'B' : 'A';

        String tamperedSignature =
            replacement + signature.substring(1);

        String tamperedToken =
            parts[0] + "." + parts[1] + "."
            + tamperedSignature;

        assertFalse(
            jwtService.isTokenValid(tamperedToken)
        );
    }

    @Test
    void shouldRejectExpiredToken() {

        JwtService expiredService = new JwtService(
            "TicketReservationLab09SecretKeyForHS384Sign!!!!!",
            -1000
        );

        String token =
            expiredService.generateToken(user);

        assertFalse(jwtService.isTokenValid(token));
    }

    @Test
    void shouldReturnCorrectExpirationSeconds() {

        assertEquals(
            3600,
            jwtService.getExpirationSeconds()
        );
    }
}