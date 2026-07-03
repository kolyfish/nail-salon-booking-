## Context

專案目前是全新的空倉庫，只有 Spectra SDD 的鷹架（`openspec/`、`.spectra.yaml`），沒有任何應用程式碼或框架設定。本次要從零打造一套單一美甲店的線上預約系統，範圍已在 proposal.md 中定義：單一美甲師、需要會員註冊、現場付款、不做通知、不做管理後台（改用資料庫管理工具直接編輯）。`.spectra.yaml` 設定 `locale: tw`，所有介面文案與文件皆為繁體中文。

**技術棧變更（2026-07-03）**：原設計採 Next.js + Prisma + PostgreSQL，經使用者要求改為 **Spring Boot + MSSQL**。本節以下決策已依此更新。前端呈現方式（Thymeleaf 伺服器渲染）與資料庫託管方式（本機 SQL Server，非雲端）皆已由使用者明確確認。

**專案性質（2026-07-03）**：使用者說明這是一個練習專案，並非要實際上線給真實店家使用。這改變了資料庫託管方式的判斷：不需要為了「遠端持久保存」而申請雲端服務，本機環境已確認裝有 SQL Server 2022 Developer Edition 並以 Windows 驗證正常運作（已用 `sqlcmd -S localhost -E` 確認連線成功），因此資料庫決策改為使用本機 SQL Server，詳見下方「資料庫」決策。

## Goals / Non-Goals

**Goals:**

- 選定一套能支撐「店家用資料庫管理工具直接編輯資料庫」這個核心限制的技術棧（Spring Boot + MSSQL）
- 設計最小但完整的資料模型：涵蓋會員、服務項目、營業時間、公休日、預約
- 設計不需要排班引擎、僅靠「單一美甲師 = 資源互斥」即可運作的可預約時段演算法

**Non-Goals:**

- 不做管理後台 UI（改用 Azure Data Studio / SSMS 等資料庫管理工具取代）
- 不整合 Email/LINE/簡訊通知
- 不整合線上金流或預付訂金
- 不支援多美甲師排班、不支援多店（SaaS）架構
- 不建立 Staff/Artist 資料表 — 店家身份（店名/地址/電話）以靜態設定表示，不需要資料庫化
- 不考慮雲端部署或正式上線維運——這是練習專案，範圍限於本機可執行、可驗證的完整流程

## Decisions

### 框架：Spring Boot（Java）+ Thymeleaf 伺服器渲染

使用者要求改用 Spring Boot。前端呈現方式選擇 Thymeleaf 伺服器渲染（單體應用，不分離前後端）：頁面由後端直接輸出 HTML，不需要另開前端專案、不需要處理 CORS，部署時只有一個可執行 jar，符合 MVP 最小維運成本的精神。

替代方案（已否決）：Spring Boot REST API + 獨立前端（例如沿用原計畫的 Next.js）——功能上可行，但需要維護兩套部署流程與跨網域設定，對單店 MVP 而言複雜度不成比例。使用者已確認採用 Thymeleaf 單體應用。

### ORM：Spring Data JPA + Hibernate

Spring Boot 生態的標準做法，型別安全的 Repository 介面、與 Spring Security、Spring Boot Test 整合度最高，社群案例最多、最好除錯。

### 資料庫：MSSQL（本機 SQL Server），而非 Azure SQL Database

這是練習專案，不會實際上線給真實店家使用，因此「店家需要遠端持久連線」這個原本推動 Postgres/Azure SQL 雲端選擇的前提不成立——開發者與「店家」是同一個人，都在同一台機器上操作。本機已確認安裝 SQL Server 2022 Developer Edition 並以服務形式執行（`sc query MSSQLSERVER` 顯示 `RUNNING`），不需要額外申請任何雲端帳號、不需要處理連線字串佔位或使用者手動申請的等待步驟。用 SSMS 或 Azure Data Studio（Windows 驗證）連線 `localhost` 即可達成「不做管理後台，直接編輯資料庫」的效果。

替代方案（已否決）：Azure SQL Database — 對正式上線的正式站台仍是合理選擇（若這個練習專案未來真的要上線，屆時應重新評估），但對本機練習專案而言純屬多餘的外部依賴，故不採用。

### JDBC 連線驗證方式：專用 SQL Server 登入帳號，而非 Windows 整合驗證

實作時發現：Java JDBC 驅動要做到「沿用目前 Windows 登入身份」的整合驗證（`integratedSecurity=true`），需要額外安裝原生 DLL（`mssql-jdbc_auth`）並設定 `java.library.path`，增加平台相依性與設定複雜度。使用者確認不需要 Windows 整合驗證，改為建立一個專用的 SQL Server 登入帳號（`booking_app`，SQL Server Authentication，Mixed Mode 已確認開啟：`SERVERPROPERTY('IsIntegratedSecurityOnly') = 0`），密碼存於 `application.properties`。這只影響**應用程式的 JDBC 連線方式**，不影響店家/開發者本人用 SSMS 或 Azure Data Studio 以 Windows 驗證連線編輯資料庫（兩者是各自獨立的連線，帳號不同）。

替代方案（已否決）：`integratedSecurity=true` + 原生 DLL — 技術上可行（已驗證 Maven Central 有對應版本的 `mssql-jdbc_auth-13.4.0.x64.dll`），但使用者評估後認為增加的複雜度不值得，選擇簡單的 SQL 帳密。

### Auth：Spring Security Form Login + HttpSession，不使用 JWT

單體應用、伺服器渲染頁面的情境下，Spring Security 預設的 session-based 驗證（`HttpSession`）比 JWT 更簡單、不需要額外處理 token 簽發/續期/前端儲存的問題，且 Spring Security 對表單登入、CSRF 防護、登入失敗訊息一致化都有內建支援。密碼以 `BCryptPasswordEncoder` 雜湊，使用者資料透過自訂 `UserDetailsService` 從 `User` Entity 讀取。

替代方案（已否決）：JWT — 對於分離式前端或行動端 API 較有意義，但本設計是伺服器渲染的單體應用，導入 JWT 只會增加不必要的 token 管理複雜度。

### 資料模型：不建立 Staff/Artist 表

只有一位美甲師（兩手店），若建立 Staff 表並讓 Appointment 關聯到 Staff，會為了不存在的「多師傅排班」需求增加一層無用的間接層。店家身份用靜態設定（例如 `application.properties` 或一個常數類別）表示店名、地址、電話，`Appointment` 不記錄 staffId。

### 可預約時段運算邏輯：純函式運算，不用排班引擎

單一美甲師代表任一時間點只能服務一位客人，等同於單一資源互斥鎖，不需要多資源排班演算法。核心邏輯放在一個獨立的 `AvailabilityService`，設計為不依賴 HTTP 上下文的純運算方法（輸入營業時間/公休日/既有預約/服務時長，輸出可預約時段清單），方便用 JUnit 撰寫單元測試，且不依賴外部服務。

## Implementation Contract

**行為（Behavior）**：

1. 訪客可瀏覽 `/services`（服務項目清單：名稱、時長、價格），無需登入。
2. 訪客可在 `/register` 建立帳號（Email、密碼、姓名、選填電話），Email 已被註冊時顯示錯誤，不建立重複帳號。
3. 已註冊使用者可在 `/login` 登入，登入後由 Spring Security 建立已驗證的 `HttpSession`，可存取需登入頁面。
4. 已登入使用者在 `/book/{serviceId}` 選擇日期後，系統回傳當日可預約時段列表：時段需落在當日 `BusinessHours` 範圍內、當日不可為 `BlockedDate`、扣除已存在 `status=CONFIRMED` 且時間重疊的 `Appointment`、若查詢日為當天則排除已過去的時段。
5. 已登入使用者選擇時段並確認後，系統建立一筆 `Appointment`（`status=CONFIRMED`），確認頁需顯示「請於現場付款」提示文字，且該頁面不得出現任何金額輸入或信用卡欄位。
6. 已登入使用者可在 `/my-bookings` 看到僅屬於自己帳號的預約列表（依 `startAt` 排序，未來先顯示）。
7. 使用者可在 `/my-bookings` 對自己的預約按下取消，系統將該筆 `Appointment.status` 改為 `CANCELLED`（軟刪除，不實際刪除資料列）。取消後，該時段（含服務時長涵蓋的鄰近時段）需立即在 availability 查詢中重新變為可預約。
8. 未登入使用者存取 `/book/{serviceId}` 或 `/my-bookings` 應被導向 `/login`。

**介面 / 資料形狀**：

- `GET /api/availability?serviceId=<id>&date=<YYYY-MM-DD>` → JSON `{ slots: string[] }`（ISO 時間字串陣列，每個代表一個可預約的開始時間），由 `@RestController` 提供
- `POST /api/appointments` body `{ serviceId: string, startAt: string }` → 成功時回傳建立的 `Appointment`；若該時段已被佔用（伺服器端於同一 `@Transactional` 方法內重新驗證，防止競態條件）回傳 409 錯誤與說明文字
- `POST /api/appointments/{id}/cancel` → 僅限該預約的擁有者呼叫，非本人回傳 403；成功回傳更新後的 `Appointment`
- JPA `@Entity` 定義 `User`、`Service`、`BusinessHours`、`BlockedDate`、`Appointment`（含 `AppointmentStatus` enum：`CONFIRMED` / `CANCELLED`），對應的資料表結構由 Flyway migration script 建立
- Thymeleaf 頁面：`register.html`、`login.html`、`services.html`、`book.html`、`my-bookings.html`、`index.html`

**失敗模式**：

- 註冊時 Email 重複 → 表單顯示明確錯誤訊息，不建立帳號，不洩漏「這個帳號存在但密碼錯誤」以外的細節
- 登入帳密錯誤 → Spring Security 顯示一般化錯誤訊息（不區分「帳號不存在」或「密碼錯誤」，避免帳號列舉攻擊）
- 建立預約時該時段已被佔用（併發建立）→ API 回傳 409，前端顯示「這個時段剛被預約走了，請重新選擇」並重新整理可預約時段列表
- 未登入呼叫需登入的頁面/API → Spring Security 一律導向 `/login` 或回傳 401

**驗收標準**：

- 對 `AvailabilityService` 撰寫 JUnit 單元測試，涵蓋：（a）候選時段與既有預約完全重疊時被排除、（b）候選時段與既有預約部分重疊時被排除、（c）候選時段與既有預約不重疊時保留、（d）當日公休（`BlockedDate`）回傳空陣列、（e）查詢日為今天時，已過去的時段被排除
- 手動端到端驗證（詳見 tasks.md 的驗證步驟）：註冊 → 登入 → 選服務與時段 → 建立預約 → 確認該時段從可預約清單消失 → 於 `/my-bookings` 取消 → 確認該時段重新出現在可預約清單、且以 SSMS/Azure Data Studio 連線本機 SQL Server 檢視該筆記錄 `status=CANCELLED`

**範圍邊界**：

- 範圍內：會員註冊/登入、服務項目唯讀瀏覽、可預約時段計算、建立預約、查看與取消自己的預約
- 範圍外：管理後台 UI、Email/LINE/簡訊通知、線上金流、多美甲師排班、多店架構（皆已在 proposal.md 的 What Changes 中明列為不做）

## Risks / Trade-offs

- [併發建立預約可能造成同一時段被建立兩筆 `Appointment`] → `AppointmentService` 在寫入前於同一個 `@Transactional` 方法內重新查詢該時段是否已被佔用，若是則回傳 409，不依賴前端狀態作為唯一防線
- [`booking_app` SQL Server 登入的密碼目前直接寫在 `application.properties`（練習專案，非上線用途，可接受）] → README 註明此密碼僅供本機練習使用，若專案未來要正式使用，需改用環境變數或密鑰管理服務，不應沿用明碼設定

## Migration Plan

練習專案，無既有資料或使用者需要遷移，也不涉及正式環境部署。本機啟動步驟：

1. 確認本機 SQL Server 服務正在執行（`sc query MSSQLSERVER` 應顯示 `RUNNING`），且為 Mixed Mode 驗證
2. 建立 `nail_salon_booking` 資料庫與專用登入帳號 `booking_app`（SQL Server Authentication），並在 `application.properties` 設定對應的 `spring.datasource.url`/`username`/`password`
3. 啟動應用程式時由 Flyway 自動執行 `db/migration` 下的 SQL 腳本建立資料表結構
4. 執行 Flyway seed migration 建立初始服務項目與營業時間
5. 以 `./mvnw spring-boot:run` 在本機執行並手動驗證（詳見 tasks.md 的端到端驗證步驟）

無需回滾策略（rollback），也無需正式部署步驟——這是本機練習專案，若未來要正式上線，屆時應另開變更評估雲端資料庫與部署方式。
