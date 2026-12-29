package com.nailsalon.booking.service;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import com.nailsalon.booking.entity.BusinessHours;
import com.nailsalon.booking.repository.AppointmentRepository;
import com.nailsalon.booking.repository.BlockedDateRepository;
import com.nailsalon.booking.repository.BusinessHoursRepository;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class AvailabilityService {

    private static final int STEP_MINUTES = 30;
    private static final int MAX_DAYS_AHEAD = 90;

    private final BusinessHoursRepository businessHoursRepository;
    private final BlockedDateRepository blockedDateRepository;
    private final AppointmentRepository appointmentRepository;
    private final Clock clock;

    public AvailabilityService(BusinessHoursRepository businessHoursRepository,
                               BlockedDateRepository blockedDateRepository,
                               AppointmentRepository appointmentRepository,
                               Clock clock) {
        this.businessHoursRepository = businessHoursRepository;
        this.blockedDateRepository = blockedDateRepository;
        this.appointmentRepository = appointmentRepository;
        this.clock = clock;
    }

    public LocalDate firstBookableDate() {
        return LocalDate.now(clock);
    }

    public LocalDate lastBookableDate() {
        return firstBookableDate().plusDays(MAX_DAYS_AHEAD);
    }

    public List<LocalTime> findSlots(int durationMin, LocalDate date) {
        return slotsFor(businessHoursRepository.findByWeekday(weekdayOf(date)), durationMin, date);
    }

    /** 建立預約專用：先鎖住當天再計算，必須在交易內呼叫 */
    List<LocalTime> findSlotsForUpdate(int durationMin, LocalDate date) {
        return slotsFor(businessHoursRepository.findByWeekdayForUpdate(weekdayOf(date)), durationMin, date);
    }

    private List<LocalTime> slotsFor(Optional<BusinessHours> hours, int durationMin, LocalDate date) {
        // 注意: 要先擋掉範圍外的日期，極端日期在下面 plusDays 時會溢位
        if (date.isBefore(firstBookableDate()) || date.isAfter(lastBookableDate())) {
            return List.of();
        }
        if (hours.isEmpty() || blockedDateRepository.findByDate(date).isPresent()) {
            return List.of();
        }
        List<Appointment> booked = appointmentRepository.findOverlapping(
                AppointmentStatus.CONFIRMED, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        return computeSlots(date, LocalTime.parse(hours.get().getStartTime()),
                LocalTime.parse(hours.get().getEndTime()), durationMin, booked, LocalDateTime.now(clock));
    }

    /** 純函式，不碰資料庫與系統時間，方便單元測試 */
    static List<LocalTime> computeSlots(LocalDate date, LocalTime open, LocalTime close, int durationMin,
                                        List<Appointment> booked, LocalDateTime now) {
        List<LocalTime> slots = new ArrayList<>();
        LocalDateTime closeAt = date.atTime(close);
        for (LocalDateTime start = date.atTime(open);
             !start.plusMinutes(durationMin).isAfter(closeAt);
             start = start.plusMinutes(STEP_MINUTES)) {
            LocalDateTime from = start;
            LocalDateTime to = start.plusMinutes(durationMin);
            boolean taken = booked.stream()
                    .anyMatch(a -> a.getStartAt().isBefore(to) && a.getEndAt().isAfter(from));
            if (!taken && from.isAfter(now)) {
                slots.add(from.toLocalTime());
            }
        }
        return slots;
    }

    // 資料表是 0＝週日，Java 是 7＝週日
    private static int weekdayOf(LocalDate date) {
        return date.getDayOfWeek().getValue() % 7;
    }
}
