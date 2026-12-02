package com.example.ticketreservation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;

public record EventRequest(

    @NotBlank(message = "Event name is required")
    @Size(max = 150)
    String name,

    @Size(max = 2000)
    String description,

    @NotBlank(message = "Venue is required")
    @Size(max = 200)
    String venue,

    @NotNull(message = "Event date is required")
    LocalDateTime eventDate,

    @NotNull(message = "Ticket price is required")
    @DecimalMin(value = "0.00",
        message = "Price cannot be negative")
    @Digits(integer = 10, fraction = 2)
    BigDecimal price,

    @Min(value = 1, message = "Minimum capacity is 1")
    @Max(value = 100000,
        message = "Maximum capacity is 100000")
    int totalSeats

) {}