package com.nailsalon.booking.repository;

import com.nailsalon.booking.entity.BusinessHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BusinessHoursRepository extends JpaRepository<BusinessHours, Long> {

    Optional<BusinessHours> findByWeekday(Integer weekday);
}
