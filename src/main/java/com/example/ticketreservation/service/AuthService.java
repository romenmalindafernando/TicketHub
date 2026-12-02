package com.example.ticketreservation.service;

import java.nio.charset.StandardCharsets;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.ticketreservation.dto.AuthResponse;
import com.example.ticketreservation.dto.LoginRequest;
import com.example.ticketreservation.dto.RegisterRequest;
import com.example.ticketreservation.exception.ApiException;
import com.example.ticketreservation.model.Role;
import com.example.ticketreservation.model.User;
import com.example.ticketreservation.repository.UserRepository;
import com.example.ticketreservation.security.JwtService;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public User register(
            RegisterRequest request,
            Authentication authentication) {

        String username = request.username().trim();

        Role requestedRole = request.role() == null
            ? Role.CUSTOMER
            : request.role();

        boolean isAdmin = authentication != null
            && authentication.isAuthenticated()
            && authentication.getAuthorities()
                .stream()
                .anyMatch(authority ->
                    authority.getAuthority()
                        .equals("ROLE_ADMIN")
                );

        if (requestedRole != Role.CUSTOMER && !isAdmin) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Only an admin can create privileged accounts"
            );
        }

        if (userRepository.existsByUsername(username)) {

            throw new ApiException(
                HttpStatus.CONFLICT,
                "Username already exists"
            );
        }

        validatePassword(request.password());

        User user = new User();

        user.username = username;

        user.password = passwordEncoder.encode(
            request.password()
        );

        user.fullName = request.fullName().trim();

        user.role = requestedRole;

        return userRepository.save(user);
    }

    public AuthResponse login(LoginRequest request) {

        User user = userRepository
            .findByUsername(request.username().trim())
            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "Invalid username or password"
            ));

        if (request.password()
                .getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(
                    request.password(), user.password)) {

            throw new ApiException(
                HttpStatus.UNAUTHORIZED,
                "Invalid username or password"
            );
        }

        String token = jwtService.generateToken(user);

        return new AuthResponse(
            token,
            "Bearer",
            user.id,
            user.username,
            user.fullName,
            user.role,
            jwtService.getExpirationSeconds()
        );
    }

    public User getCurrentUser(String username) {

        return userRepository
            .findByUsername(username)
            .orElseThrow(() -> new ApiException(
                HttpStatus.UNAUTHORIZED,
                "User account not found"
            ));
    }

    public void validatePassword(String password) {

        if (password == null
                || password.isBlank()
                || password.length() < 8
                || password.length() > 64
                || password.getBytes(
                    StandardCharsets.UTF_8
                ).length > 72) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Password must contain 8-64 characters and not exceed 72 UTF-8 bytes"
            );
        }
    }
}