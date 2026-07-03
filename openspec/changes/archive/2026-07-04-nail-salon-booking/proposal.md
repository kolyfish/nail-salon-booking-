## Why

美甲店目前沒有線上預約機制，客人只能透過電話或 LINE 私訊詢問可預約時段，美甲師（單人經營）需要在服務客人的空檔手動回覆、對照自己的記憶或紙本行事曆確認是否有空，容易發生時段重複答應、訊息漏看、來回溝通的狀況。建立一套線上預約系統，讓客人能自行查看可預約時段並直接完成預約，同時讓美甲師用最低的維運成本管理服務項目與營業時間。

## What Changes

- 新增顧客會員機制：客人需以 Email + 密碼註冊/登入才能預約（非訪客預約）
- 新增服務項目瀏覽頁面：顯示服務名稱、時長、價格，內容唯讀，由店家透過資料庫管理工具（Azure Data Studio / SSMS）直接維護資料，不提供前端 CRUD 介面
- 新增預約流程：客人選擇服務 → 選擇日期 → 系統依營業時間、公休日與現有預約自動計算可預約時段 → 客人選擇時段並確認建立預約（現場付款，流程中不含任何線上金流步驟）
- 新增「我的預約」頁面：已登入會員可查看自己的預約列表，並可取消尚未到期的預約；取消後該時段立即重新開放給其他人預約
- 明確不建立管理後台 UI：服務項目、營業時間、公休日、預約紀錄一律由店家（單一美甲師）透過資料庫管理工具（Azure Data Studio / SSMS）直接操作資料庫
- 明確不整合任何通知管道（Email/LINE/簡訊）、不整合線上金流或預付訂金、不支援多美甲師排班或多店（SaaS）架構
- **技術棧變更（2026-07-03）**：原提案採 Next.js + Prisma + PostgreSQL，依使用者要求改為 Spring Boot + MSSQL；詳細技術選型與理由見 design.md

## Capabilities

### New Capabilities

- `member-auth`: 顧客以 Email + 密碼註冊與登入（JWT session），作為預約流程的身份驗證基礎
- `service-catalog`: 美甲服務項目的唯讀瀏覽（名稱、時長、價格），資料由店家透過資料庫管理工具（Azure Data Studio / SSMS）直接維護
- `appointment-booking`: 核心預約能力 — 依營業時間、公休日與既有預約計算可預約時段、建立預約（現場付款）、已登入會員查看與取消自己的預約

### Modified Capabilities

(none — 全新專案，尚無既有 spec)

## Impact

- Affected specs: `member-auth`、`service-catalog`、`appointment-booking`（皆為新增）
- Affected code:
  - New:
    - pom.xml
    - src/main/java/com/nailsalon/booking/BookingApplication.java
    - src/main/java/com/nailsalon/booking/config/SecurityConfig.java
    - src/main/java/com/nailsalon/booking/config/ShopConfig.java
    - src/main/java/com/nailsalon/booking/entity/User.java
    - src/main/java/com/nailsalon/booking/entity/Service.java
    - src/main/java/com/nailsalon/booking/entity/BusinessHours.java
    - src/main/java/com/nailsalon/booking/entity/BlockedDate.java
    - src/main/java/com/nailsalon/booking/entity/Appointment.java
    - src/main/java/com/nailsalon/booking/entity/AppointmentStatus.java
    - src/main/java/com/nailsalon/booking/repository/UserRepository.java
    - src/main/java/com/nailsalon/booking/repository/ServiceRepository.java
    - src/main/java/com/nailsalon/booking/repository/BusinessHoursRepository.java
    - src/main/java/com/nailsalon/booking/repository/BlockedDateRepository.java
    - src/main/java/com/nailsalon/booking/repository/AppointmentRepository.java
    - src/main/java/com/nailsalon/booking/service/AvailabilityService.java
    - src/main/java/com/nailsalon/booking/service/AppointmentService.java
    - src/main/java/com/nailsalon/booking/service/UserDetailsServiceImpl.java
    - src/main/java/com/nailsalon/booking/controller/AuthController.java
    - src/main/java/com/nailsalon/booking/controller/ServiceCatalogController.java
    - src/main/java/com/nailsalon/booking/controller/BookingController.java
    - src/main/java/com/nailsalon/booking/controller/MyBookingsController.java
    - src/main/java/com/nailsalon/booking/controller/AvailabilityApiController.java
    - src/main/java/com/nailsalon/booking/controller/AppointmentApiController.java
    - src/main/resources/templates/index.html
    - src/main/resources/templates/register.html
    - src/main/resources/templates/login.html
    - src/main/resources/templates/services.html
    - src/main/resources/templates/book.html
    - src/main/resources/templates/my-bookings.html
    - src/main/resources/db/migration/V1__create_tables.sql
    - src/main/resources/db/migration/V2__seed_data.sql
    - src/main/resources/application.properties
    - src/test/java/com/nailsalon/booking/service/AvailabilityServiceTest.java
  - Modified: (none — 全新專案，目前 repo 內無應用程式碼)
  - Removed: (none)
