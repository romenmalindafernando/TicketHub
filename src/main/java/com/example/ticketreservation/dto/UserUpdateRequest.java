package com.example.ticketreservation.dto;

import jakarta.validation.constraints.Size;

import com.example.ticketreservation.model.Role;

public record UserUpdateRequest(

    @Size(min = 1, max = 100)
    String fullName,

    Role role,

    @Size(min = 8, max = 64)
    String password

) {}