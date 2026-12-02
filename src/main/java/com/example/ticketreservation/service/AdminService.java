package com.example.ticketreservation.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.ticketreservation.config.BookingLock;
import com.example.ticketreservation.dto.StatsResponse;
import com.example.ticketreservation.dto.UserUpdateRequest;
import com.example.ticketreservation.exception.ApiException;
import com.example.ticketreservation.model.*;
import com.example.ticketreservation.repository.*;

@Service
public class AdminService {

    private final UserRepository userRepository;

    private final EventRepository eventRepository;

    private final ReservationRepository reservationRepository;

    private final PasswordEncoder passwordEncoder;

    private final AuthService authService;

    public AdminService(
            UserRepository userRepository,
            EventRepository eventRepository,
            ReservationRepository reservationRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService) {

        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.reservationRepository = reservationRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    public List<User> findAllUsers(String adminUsername) {

        requireAdmin(adminUsername);

        return userRepository.findAll();
    }

    public User updateUser(
            String id,
            UserUpdateRequest request,
            String adminUsername) {

        synchronized (BookingLock.LOCK) {

            requireAdmin(adminUsername);

            User user = findUser(id);

            if (request.fullName() != null) {

                if (request.fullName().isBlank()) {

                    throw new ApiException(
                        HttpStatus.BAD_REQUEST,
                        "Full name cannot be empty"
                    );
                }

                user.fullName =
                    request.fullName().trim();
            }

            if (request.role() != null
                    && request.role() != user.role) {

                if (user.username.equals(adminUsername)) {

                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "You cannot change your own admin role"
                    );
                }

                if (reservationRepository
                    .existsByUsernameAndStatus(
                        user.username,
                        ReservationStatus.CONFIRMED)) {

                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Cannot change role while confirmed reservations exist"
                    );
                }

                if (eventRepository
                    .existsByOrganizerUsername(
                        user.username)
                    && request.role() == Role.CUSTOMER) {

                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Cannot change event owner to customer"
                    );
                }

                if (user.role == Role.ADMIN
                        && userRepository.countByRole(
                            Role.ADMIN) <= 1) {

                    throw new ApiException(
                        HttpStatus.CONFLICT,
                        "Cannot remove the last administrator"
                    );
                }

                user.role = request.role();
            }

            if (request.password() != null) {

                authService.validatePassword(
                    request.password()
                );

                user.password = passwordEncoder.encode(
                    request.password()
                );
            }

            return userRepository.save(user);
        }
    }

    public void deleteUser(
            String id,
            String adminUsername) {

        synchronized (BookingLock.LOCK) {

            requireAdmin(adminUsername);

            User user = findUser(id);

            if (user.username.equals(adminUsername)) {

                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "You cannot delete your own account"
                );
            }

            if (reservationRepository
                .existsByUsernameAndStatus(
                    user.username,
                    ReservationStatus.CONFIRMED)) {

                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Cannot delete user with confirmed reservations"
                );
            }

            if (eventRepository
                .existsByOrganizerUsername(
                    user.username)) {

                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Cannot delete user who owns events"
                );
            }

            if (user.role == Role.ADMIN
                    && userRepository.countByRole(
                        Role.ADMIN) <= 1) {

                throw new ApiException(
                    HttpStatus.CONFLICT,
                    "Cannot delete the last administrator"
                );
            }

            userRepository.delete(user);
        }
    }

    public StatsResponse getStats(String adminUsername) {

        synchronized (BookingLock.LOCK) {

            requireAdmin(adminUsername);

            List<Reservation> reservations =
                reservationRepository.findAll();

            long confirmedReservations = 0;

            long cancelledReservations = 0;

            long ticketsSold = 0;

            BigDecimal totalRevenue =
                BigDecimal.ZERO;

            for (Reservation reservation : reservations) {

                if (reservation.status
                        == ReservationStatus.CONFIRMED) {

                    confirmedReservations++;

                    ticketsSold += reservation.seats;

                    totalRevenue = totalRevenue.add(
                        reservation.totalPrice
                    );

                } else if (reservation.status
                        == ReservationStatus.CANCELLED) {

                    cancelledReservations++;
                }
            }

            return new StatsResponse(

                userRepository.count(),

                userRepository.countByRole(
                    Role.CUSTOMER
                ),

                userRepository.countByRole(
                    Role.ORGANIZER
                ),

                userRepository.countByRole(
                    Role.ADMIN
                ),

                eventRepository.count(),

                reservations.size(),

                confirmedReservations,

                cancelledReservations,

                ticketsSold,

                totalRevenue
            );
        }
    }

    private User findUser(String id) {

        return userRepository.findById(id)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "User not found"
            ));
    }

    private void requireAdmin(String username) {

        User user = authService.getCurrentUser(username);

        if (user.role != Role.ADMIN) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "Administrator access required"
            );
        }
    }
}