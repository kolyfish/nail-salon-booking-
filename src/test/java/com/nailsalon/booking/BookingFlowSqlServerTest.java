package com.nailsalon.booking;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * 在真正的 SQL Server 上跑同一套情境，驗證 Flyway、欄位型別與鎖定
 *
 * 注意: 每個測試都會清空會員與預約，所以只有連到名稱是 nail_salon_booking_ci
 *       的資料庫才會執行，避免誤刪開發用的資料
 */
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL", matches = ".*;databaseName=nail_salon_booking_ci;.*")
class BookingFlowSqlServerTest extends BookingFlowScenarios {
}
