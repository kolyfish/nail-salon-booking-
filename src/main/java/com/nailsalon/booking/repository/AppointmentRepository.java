package com.nailsalon.booking.repository;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByUserId(Long userId);

    List<Appointment> findByServiceIdAndStatusAndStartAtBetween(
            Long serviceId, AppointmentStatus status, LocalDateTime rangeStart, LocalDateTime rangeEnd);
}
