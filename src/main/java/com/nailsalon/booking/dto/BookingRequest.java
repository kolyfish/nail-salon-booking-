package com.nailsalon.booking.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public record BookingRequest(@NotNull Long serviceId, @NotNull LocalDateTime startAt) {
}
