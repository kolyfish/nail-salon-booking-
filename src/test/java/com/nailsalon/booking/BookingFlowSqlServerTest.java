package com.nailsalon.booking;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * 在真正的 SQL Server 上跑同一套情境，驗證 Flyway、欄位型別與鎖定
 *
 * 注意: 每個測試都會清空會員與預約，所以要明確設定環境變數才會執行，
 *       而且只能連到用完即丟的資料庫
 */
@EnabledIfEnvironmentVariable(named = "DISPOSABLE_SQLSERVER", matches = "true")
class BookingFlowSqlServerTest extends BookingFlowScenarios {
}
