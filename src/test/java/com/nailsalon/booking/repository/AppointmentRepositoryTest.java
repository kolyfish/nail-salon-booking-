package com.nailsalon.booking.repository;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import com.nailsalon.booking.entity.Service;
import com.nailsalon.booking.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class AppointmentRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ServiceRepository serviceRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Test
    void savesAndFindsAppointmentForSeededUserAndService() {
        User user = userRepository.findByEmailIgnoreCase("member@example.com").orElseThrow();
        Service service = serviceRepository.findByActiveTrue().get(0);

        LocalDateTime startAt = LocalDateTime.now().plusDays(1).withHour(11).withMinute(0).withSecond(0).withNano(0);
        Appointment appointment = new Appointment();
        appointment.setUser(user);
        appointment.setService(service);
        appointment.setStartAt(startAt);
        appointment.setEndAt(startAt.plusMinutes(service.getDurationMin()));
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        appointmentRepository.save(appointment);

        List<Appointment> found = appointmentRepository.findByUserId(user.getId());

        assertTrue(found.stream().anyMatch(a -> a.getStartAt().equals(startAt)));
    }
}
