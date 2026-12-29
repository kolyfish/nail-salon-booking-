package com.nailsalon.booking.controller;

import com.nailsalon.booking.dto.BookingRequest;
import com.nailsalon.booking.service.AppUserPrincipal;
import com.nailsalon.booking.service.AppointmentService;
import com.nailsalon.booking.service.AvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BookingApiController {

    private final AvailabilityService availabilityService;
    private final AppointmentService appointmentService;

    public BookingApiController(AvailabilityService availabilityService, AppointmentService appointmentService) {
        this.availabilityService = availabilityService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/availability")
    public Map<String, List<String>> availability(@RequestParam Long serviceId, @RequestParam LocalDate date) {
        int durationMin = appointmentService.requireActiveService(serviceId).getDurationMin();
        return Map.of("slots", availabilityService.findSlots(durationMin, date).stream()
                .map(LocalTime::toString).toList());
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Long> create(@AuthenticationPrincipal AppUserPrincipal user,
                                    @Valid @RequestBody BookingRequest request) {
        return Map.of("id", appointmentService.create(user.getId(), request.serviceId(), request.startAt()));
    }

    @PostMapping("/appointments/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@AuthenticationPrincipal AppUserPrincipal user, @PathVariable Long id) {
        appointmentService.cancel(user.getId(), id);
    }
}
