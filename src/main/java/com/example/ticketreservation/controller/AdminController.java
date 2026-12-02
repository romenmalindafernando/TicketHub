package com.example.ticketreservation.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

import com.example.ticketreservation.dto.StatsResponse;
import com.example.ticketreservation.dto.UserUpdateRequest;
import com.example.ticketreservation.model.User;
import com.example.ticketreservation.service.AdminService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {

        this.adminService = adminService;
    }

    @GetMapping("/users")
    public ResponseEntity<List<User>> findAllUsers(
            Authentication authentication) {

        return ResponseEntity.ok(
            adminService.findAllUsers(
                authentication.getName()
            )
        );
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<User> updateUser(
            @PathVariable String id,
            @Valid @RequestBody UserUpdateRequest request,
            Authentication authentication) {

        return ResponseEntity.ok(
            adminService.updateUser(
                id,
                request,
                authentication.getName()
            )
        );
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable String id,
            Authentication authentication) {

        adminService.deleteUser(
            id,
            authentication.getName()
        );

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<StatsResponse> getStats(
            Authentication authentication) {

        return ResponseEntity.ok(
            adminService.getStats(
                authentication.getName()
            )
        );
    }
}