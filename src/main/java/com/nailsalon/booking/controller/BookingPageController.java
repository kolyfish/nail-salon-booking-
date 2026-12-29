package com.nailsalon.booking.controller;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import com.nailsalon.booking.repository.AppointmentRepository;
import com.nailsalon.booking.repository.ServiceRepository;
import com.nailsalon.booking.service.AppUserPrincipal;
import com.nailsalon.booking.service.AppointmentService;
import com.nailsalon.booking.service.AvailabilityService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

@Controller
public class BookingPageController {

    private final ServiceRepository serviceRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentService appointmentService;
    private final AvailabilityService availabilityService;
    private final Clock clock;

    public BookingPageController(ServiceRepository serviceRepository,
                                 AppointmentRepository appointmentRepository,
                                 AppointmentService appointmentService,
                                 AvailabilityService availabilityService,
                                 Clock clock) {
        this.serviceRepository = serviceRepository;
        this.appointmentRepository = appointmentRepository;
        this.appointmentService = appointmentService;
        this.availabilityService = availabilityService;
        this.clock = clock;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/services")
    public String services(Model model) {
        model.addAttribute("services", serviceRepository.findByActiveTrue());
        return "services";
    }

    @GetMapping("/book/{serviceId:\\d+}")
    public String book(@PathVariable Long serviceId, Model model) {
        model.addAttribute("service", appointmentService.requireActiveService(serviceId));
        model.addAttribute("firstDate", availabilityService.firstBookableDate());
        model.addAttribute("lastDate", availabilityService.lastBookableDate());
        return "book";
    }

    @GetMapping("/my-bookings")
    public String myBookings(@AuthenticationPrincipal AppUserPrincipal user, Model model) {
        LocalDateTime now = LocalDateTime.now(clock);
        Predicate<Appointment> upcoming = a ->
                a.getStatus() == AppointmentStatus.CONFIRMED && a.getStartAt().isAfter(now);
        var groups = appointmentRepository.findWithServiceByUserId(user.getId()).stream()
                .collect(Collectors.partitioningBy(upcoming));
        List<Appointment> history = groups.get(false);
        Collections.reverse(history);
        model.addAttribute("upcoming", groups.get(true));
        model.addAttribute("history", history);
        return "my-bookings";
    }
}
