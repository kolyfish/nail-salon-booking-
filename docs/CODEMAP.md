# nail-salon-booking — Architecture & Helper Map (CODEMAP)

> **Purpose**: Read this map before editing to locate modules and reusable helpers in one pass.
> **Refresh**: `f-codemap . --write` (run only when adding/moving modules or helpers; strict <=160 lines).

## 1. Manual Architecture Notes
<!-- MANUAL_NOTES_START -->
`f-codemap` 不解析 Java，所以主要對照表寫在這裡。套件根目錄：`src/main/java/com/nailsalon/booking/`

| 位置 | 負責 | 先找這些 |
|---|---|---|
| `config/` | 路由權限、登入登出、密碼雜湊 | `SecurityConfig`、`TimeConfig`（店家時區的 `Clock`） |
| `controller/` | 頁面與預約 API | `AuthController`；`BookingPageController`：`/`、`/services`、`/book/{id}`、`/my-bookings`；`BookingApiController`：`/api/**` |
| `dto/` | 輸入與驗證規則 | `RegistrationForm`、`BookingRequest` |
| `service/` | 預約邏輯、使用者載入 | `AvailabilityService`（時段運算）、`AppointmentService`（建立與取消）、`UserDetailsServiceImpl`、`AppUserPrincipal`（有 `getId()`） |
| `entity/` | 資料表對應 | `User`、`Service`、`BusinessHours`、`BlockedDate`、`Appointment`、`AppointmentStatus` |
| `repository/` | 資料查詢 | `UserRepository`、`ServiceRepository`、`BusinessHoursRepository`、`BlockedDateRepository`、`AppointmentRepository` |
| `src/main/resources/db/migration/` | 資料表與種子資料 | `V1__create_tables.sql`、`V2__seed_data.sql` |
| `src/main/resources/templates/` | Thymeleaf 頁面 | `layout.html`（共用 head 與導覽）、其餘每頁一檔；樣式與前端程式在 `static/`（`app.js` 預約、`crystal.js` 首頁水晶背景） |
| `src/test/java/` | 測試 | 不需要資料庫：`AuthControllerWebTest`、`AppointmentOverlapTest`、`AvailabilityServiceTest`、`BookingFlowTest`（完整流程與併發，情境寫在 `BookingFlowScenarios`）；需要 SQL Server：`BookingApplicationTests`、`AuthControllerTest`、`CustomerLoginTest`、`ProtectedRoutesTest`、`AppointmentRepositoryTest`、`BookingFlowSqlServerTest`（會清空資料，只在 CI 執行） |

- **名稱衝突**：美甲服務的 Entity 也叫 `Service`，與 Spring 的 `@Service` 同名，import 時要留意
- **星期**：`business_hours.weekday` 是 0＝週日到 6＝週六，和 Java `DayOfWeek`（1＝週一）不同
- **價格**：`price_cents` 存的是分，顯示時要換算
- **建立預約的鎖**：`BusinessHoursRepository.findByWeekdayForUpdate`，一定要在查詢既有預約之前呼叫
<!-- MANUAL_NOTES_END -->

## 4. Module Index (Directory -> Representative Files & Symbols)
| Area | Files | Key Files & Symbols |
|---|---:|---|
| `(root)` | 1 | `mvnw` (native_path, set_java_home, hash_string, verbose) |
