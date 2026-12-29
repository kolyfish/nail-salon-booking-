package com.nailsalon.booking.repository;

import com.nailsalon.booking.entity.BusinessHours;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BusinessHoursRepository extends JpaRepository<BusinessHours, Long> {

    Optional<BusinessHours> findByWeekday(Integer weekday);

    /**
     * 鎖住某個星期的營業時間，讓同一天的預約請求依序處理
     *
     * 決策: 鎖這一列而不是預約紀錄，因為空時段還沒有預約可以鎖；
     *       不同服務也會互相排隊
     * 注意: 必須在交易內呼叫，鎖會持有到交易結束。
     *       每個星期最多一列，但資料表沒有唯一約束，出現兩列時會丟例外；
     *       weekday 也沒有索引，SQL Server 可能因此鎖住整張表，讓所有日期一起排隊
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BusinessHours b where b.weekday = :weekday")
    Optional<BusinessHours> findByWeekdayForUpdate(@Param("weekday") Integer weekday);
}
