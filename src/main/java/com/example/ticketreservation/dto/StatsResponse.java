package com.example.ticketreservation.dto;

import java.math.BigDecimal;

public record StatsResponse(

    long totalUsers,

    long totalCustomers,

    long totalOrganizers,

    long totalAdmins,

    long totalEvents,

    long totalReservations,

    long confirmedReservations,

    long cancelledReservations,

    long ticketsSold,

    BigDecimal totalRevenue

) {}