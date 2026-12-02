package com.example.ticketreservation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.example.ticketreservation.model.Role;

public record RegisterRequest(

    @NotBlank(message = "Username is required")
    @Size(min = 3, max = 50)
    String username,

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 64)
    String password,

    @NotBlank(message = "Full name is required")
    @Size(max = 100)
    String fullName,

    Role role

) {}