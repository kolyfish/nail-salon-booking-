package com.nailsalon.booking.service;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import com.nailsalon.booking.repository.AppointmentRepository;
import com.nailsalon.booking.repository.ServiceRepository;
import com.nailsalon.booking.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final ServiceRepository serviceRepository;
    private final UserRepository userRepository;
    private final AvailabilityService availabilityService;
    private final Clock clock;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              ServiceRepository serviceRepository,
                              UserRepository userRepository,
                              AvailabilityService availabilityService,
                              Clock clock) {
        this.appointmentRepository = appointmentRepository;
        this.serviceRepository = serviceRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
        this.clock = clock;
    }

    public com.nailsalon.booking.entity.Service requireActiveService(Long serviceId) {
        return serviceRepository.findById(serviceId)
                .filter(com.nailsalon.booking.entity.Service::getActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * 建立預約
     *
     * 決策: 要求時段必須在可預約清單內，營業時間外、公休、已過去、被預約都一次擋下
     * 注意: 鎖要在查詢既有預約之前取得，順序反過來就會重複預約
     */
    @Transactional
    public Long create(Long userId, Long serviceId, LocalDateTime startAt) {
        var service = requireActiveService(serviceId);
        var slots = availabilityService.findSlotsForUpdate(service.getDurationMin(), startAt.toLocalDate());
        if (!slots.contains(startAt.toLocalTime())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        Appointment appointment = new Appointment();
        appointment.setUser(userRepository.getReferenceById(userId));
        appointment.setService(service);
        appointment.setStartAt(startAt);
        appointment.setEndAt(startAt.plusMinutes(service.getDurationMin()));
        return appointmentRepository.save(appointment).getId();
    }

    @Transactional
    public void cancel(Long userId, Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!appointment.getUser().getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        if (!appointment.getStartAt().isAfter(LocalDateTime.now(clock))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
    }
}
