package com.nailsalon.booking.repository;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import com.nailsalon.booking.entity.Service;
import com.nailsalon.booking.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

// 用 H2 記憶體資料庫，資料表由 Entity 產生；V1/V2 是 SQL Server 語法，所以關掉 Flyway
@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AppointmentOverlapTest {

    private static final LocalDate DAY = LocalDate.of(2030, 1, 5);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ServiceRepository serviceRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    private Appointment existing;

    @BeforeEach
    void bookTenToEleven() {
        User user = new User();
        user.setEmail("a@example.com");
        user.setPasswordHash("hash");
        user.setName("客人");
        userRepository.save(user);

        Service service = new Service();
        service.setName("光療");
        service.setDurationMin(60);
        service.setPriceCents(80000);
        serviceRepository.save(service);

        existing = new Appointment();
        existing.setUser(user);
        existing.setService(service);
        existing.setStartAt(at("10:00"));
        existing.setEndAt(at("11:00"));
        existing.setStatus(AppointmentStatus.CONFIRMED);
        appointmentRepository.save(existing);
    }

    private static LocalDateTime at(String time) {
        return LocalDateTime.of(DAY, LocalTime.parse(time));
    }

    private int overlaps(String start, String end) {
        return appointmentRepository.findOverlapping(AppointmentStatus.CONFIRMED, at(start), at(end)).size();
    }

    @ParameterizedTest
    @CsvSource({
            "10:00, 11:00, 1", // 完全相同
            "10:30, 11:30, 1", // 既有預約比較早開始
            "09:30, 10:30, 1", // 既有預約比較晚開始
            "10:15, 10:45, 1", // 被既有預約包住
            "09:00, 12:00, 1", // 包住既有預約
            "09:00, 10:00, 0", // 頭尾相接
            "11:00, 12:00, 0"
    })
    void findsAppointmentsOverlappingTheSlot(String start, String end, int expected) {
        assertEquals(expected, overlaps(start, end));
    }

    @Test
    void cancelledAppointmentsDoNotBlockTheSlot() {
        existing.setStatus(AppointmentStatus.CANCELLED);
        appointmentRepository.saveAndFlush(existing);
        assertEquals(0, overlaps("10:00", "11:00"));
    }
}
