package com.nailsalon.booking.repository;

import com.nailsalon.booking.entity.Appointment;
import com.nailsalon.booking.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByUserId(Long userId);

    long countByUserIdAndStatusAndStartAtAfter(Long userId, AppointmentStatus status, LocalDateTime now);

    @Query("select a from Appointment a join fetch a.service where a.user.id = :userId order by a.startAt")
    List<Appointment> findWithServiceByUserId(@Param("userId") Long userId);

    /**
     * 找出與指定時段重疊的預約
     *
     * 決策: 不分服務項目，因為只有一位美甲師，任一時間只能服務一位客人
     * 注意: 頭尾相接（前一筆結束等於下一筆開始）不算重疊；
     *       只查詢不上鎖，建立預約時仍要另外防止同時搶同一時段
     */
    @Query("select a from Appointment a where a.status = :status and a.startAt < :end and a.endAt > :start")
    List<Appointment> findOverlapping(@Param("status") AppointmentStatus status,
                                      @Param("start") LocalDateTime start,
                                      @Param("end") LocalDateTime end);
}
