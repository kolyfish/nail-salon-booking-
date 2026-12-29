package com.nailsalon.booking;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

// 用 local 設定加 H2 記憶體資料庫，不需要 SQL Server
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:flow;LOCK_TIMEOUT=2000")
@ActiveProfiles("local")
class BookingFlowTest extends BookingFlowScenarios {
}
