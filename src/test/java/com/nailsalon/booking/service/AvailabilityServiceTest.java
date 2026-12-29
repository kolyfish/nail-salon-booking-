package com.nailsalon.booking.service;

import com.nailsalon.booking.config.TimeConfig;
import com.nailsalon.booking.entity.Appointment;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AvailabilityServiceTest {

    private static final LocalDate DAY = LocalDate.of(2030, 1, 5);

    private static List<LocalTime> slots(int durationMin, LocalDateTime now, Appointment... booked) {
        return AvailabilityService.computeSlots(DAY, LocalTime.of(10, 0), LocalTime.of(19, 0),
                durationMin, List.of(booked), now);
    }

    private static Appointment oneToTwo() {
        Appointment appointment = new Appointment();
        appointment.setStartAt(DAY.atTime(13, 0));
        appointment.setEndAt(DAY.atTime(14, 0));
        return appointment;
    }

    @Test
    void lastSlotMustFinishBeforeClosing() {
        List<LocalTime> result = slots(90, DAY.minusDays(1).atStartOfDay());
        assertEquals(LocalTime.of(10, 0), result.get(0));
        assertEquals(LocalTime.of(17, 30), result.get(result.size() - 1));
    }

    @Test
    void overlappingSlotsAreExcludedButAdjacentOnesRemain() {
        List<LocalTime> result = slots(60, DAY.minusDays(1).atStartOfDay(), oneToTwo());
        assertFalse(result.contains(LocalTime.of(12, 30)));
        assertFalse(result.contains(LocalTime.of(13, 0)));
        assertFalse(result.contains(LocalTime.of(13, 30)));
        assertTrue(result.contains(LocalTime.of(12, 0)));
        assertTrue(result.contains(LocalTime.of(14, 0)));
    }

    @Test
    void shopClockUsesTaipeiTime() {
        assertEquals(ZoneId.of("Asia/Taipei"), new TimeConfig().shopClock().getZone());
    }

    @Test
    void pastSlotsAreExcluded() {
        assertEquals(LocalTime.of(15, 30), slots(60, DAY.atTime(15, 0)).get(0));
        assertTrue(slots(60, DAY.plusDays(1).atStartOfDay()).isEmpty());
    }
}
