## 1. 專案 Scaffold 與環境設定（對應設計決策「框架：Spring Boot（Java）+ Thymeleaf 伺服器渲染」）

- [x] 1.1 使用 Spring Initializr 建立 Spring Boot 專案骨架（依賴：Spring Web、Spring Security、Spring Data JPA、Thymeleaf、Flyway、MSSQL JDBC Driver），套用「框架：Spring Boot（Java）+ Thymeleaf 伺服器渲染」決策，`./mvnw spring-boot:run` 可啟動並回應 HTTP 請求，`server.port` 設為 8082（因本機 8080/8081/8090 等常見埠已被其他軟體占用）（驗證：`curl http://localhost:8082/` 取得回應，非連線錯誤）
- [x] 1.2 建立 `nail_salon_booking` 資料庫與專用 SQL Server 登入帳號 `booking_app`（套用「JDBC 連線驗證方式：專用 SQL Server 登入帳號，而非 Windows 整合驗證」決策），並在 `application.properties` 設定對應的 `spring.datasource.url`/`username`/`password`（驗證：README 內容審閱包含「確認 `MSSQLSERVER` 服務為 RUNNING、建立資料庫與登入帳號」的步驟說明；`sqlcmd -S localhost -U booking_app -P <password> -d nail_salon_booking -Q "SELECT 1"` 連線成功）

## 2. 資料模型與資料庫（對應設計決策「資料庫：MSSQL（本機 SQL Server），而非 Azure SQL Database」與「資料模型：不建立 Staff/Artist 表」）

- [x] 2.1 建立 JPA `@Entity` 類別 `User`、`Service`、`BusinessHours`、`BlockedDate`、`Appointment` 與 `AppointmentStatus` enum，套用「ORM：Spring Data JPA + Hibernate」與「資料模型：不建立 Staff/Artist 表」決策（不包含 Staff/Artist 表）（驗證：`mvn compile` 成功，Entity 類別無編譯錯誤）
- [x] 2.2 撰寫 Flyway migration `src/main/resources/db/migration/V1__create_tables.sql`，定義對應五張資料表的 MSSQL DDL（驗證：啟動應用程式連線本機 SQL Server 後，Flyway 自動執行並於 SSMS/Azure Data Studio 連線 localhost 可見五張表）
- [x] 2.3 撰寫 Flyway seed migration `src/main/resources/db/migration/V2__seed_data.sql`，建立 2–3 筆服務項目、一週營業時間、一筆測試會員帳號（驗證：SSMS/Azure Data Studio 連線 localhost 內可見對應資料列）
- [x] 2.4 建立 `UserRepository`、`ServiceRepository`、`BusinessHoursRepository`、`BlockedDateRepository`、`AppointmentRepository` 五個 Spring Data JPA repository 介面（驗證：撰寫一個簡單的 Spring Boot repository test，成功透過 `AppointmentRepository` 查詢 seed 資料）

## 3. 會員註冊與登入（對應 spec member-auth：Customer Registration、Customer Login、Protected Routes Require Authentication；設計決策「Auth：Spring Security Form Login + HttpSession，不使用 JWT」）

- [x] 3.1 實作 `UserDetailsServiceImpl` 與 `SecurityConfig`：Auth：Spring Security Form Login + HttpSession，不使用 JWT，密碼以 `BCryptPasswordEncoder` 雜湊比對，完成 Customer Login（驗證：以測試帳號登入成功並建立已驗證的 `HttpSession`；以錯誤密碼登入僅顯示通用錯誤訊息，不透露帳號是否存在）
- [x] 3.2 於 `AuthController` 實作註冊處理（`POST /register`）完成 Customer Registration：Email 重複時拒絕並回傳錯誤、不建立重複帳號，密碼以 `BCryptPasswordEncoder` 雜湊儲存（驗證：以已存在 Email 重複註冊回傳錯誤，資料庫未新增第二筆 `User`）
- [x] 3.3 建立 Thymeleaf 樣板 `register.html` 與 `login.html`，串接 Customer Registration 與 Customer Login（驗證：於瀏覽器手動完成註冊→登入→登出流程）
- [x] 3.4 於 `SecurityConfig` 設定 `/book/**` 與 `/my-bookings` 需要已驗證 session，完成 Protected Routes Require Authentication（驗證：未登入狀態下以網址列直接訪問 `/my-bookings` 會被導向 `/login`）

## 4. 服務項目瀏覽（對應 spec service-catalog：Public Service Listing）

- [ ] 4.1 建立 `ServiceCatalogController` 與 Thymeleaf 樣板 `services.html` 完成 Public Service Listing：讀取 `active=true` 的 `Service` 記錄並顯示名稱/時長/價格，無需登入即可瀏覽，且不提供任何新增/編輯/刪除介面（驗證：未登入狀態下開啟 `/services` 可看到 seed 的服務項目；透過 SSMS/Azure Data Studio 連線本機 SQL Server 將某筆 `active` 改為 false 後該筆從列表消失）

## 5. 可預約時段運算（對應 spec appointment-booking：Available Time Slot Computation；設計決策「可預約時段運算邏輯：純函式運算，不用排班引擎」）

- [ ] 5.1 實作 `AvailabilityService` 完成 Available Time Slot Computation（可預約時段運算邏輯：純函式運算，不用排班引擎）：依 `BusinessHours` 切出候選時段、依 `BlockedDate` 全日封鎖、扣除重疊的 `CONFIRMED` `Appointment`、過濾今日已過去時段（驗證：`AvailabilityServiceTest` 涵蓋完全重疊排除、部分重疊排除、不重疊保留、公休日回傳空陣列、今日已過去時段排除共五個案例，`mvn test` 全數通過）
- [ ] 5.2 建立 `AvailabilityApiController`，提供 `GET /api/availability?serviceId=&date=` 回傳 JSON `{ slots: string[] }`（驗證：對已知 seed 資料呼叫此 API，回傳時段陣列與手動計算結果一致）

## 6. 建立預約（對應 spec appointment-booking：Create Appointment）

- [ ] 6.1 建立 `BookingController` 與 Thymeleaf 樣板 `book.html`：日期選擇→呼叫 availability API 顯示時段→選擇時段→確認頁顯示服務/時間與「請於現場付款」提示，此為 Create Appointment 的前端流程，且不含任何付款欄位（驗證：手動走過流程，確認頁畫面無金額輸入或信用卡欄位）
- [ ] 6.2 於 `AppointmentApiController` 實作 `POST /api/appointments` 完成 Create Appointment：`AppointmentService` 於同一 `@Transactional` 方法內重新驗證時段未被佔用後建立 `Appointment`（`status=CONFIRMED`），若衝突回傳 409（驗證：連續對同一時段送出兩次建立請求，僅第一筆成功建立，第二筆收到 409）

## 7. 我的預約與取消（對應 spec appointment-booking：View Own Appointments、Cancel Own Appointment）

- [ ] 7.1 建立 `MyBookingsController` 與 Thymeleaf 樣板 `my-bookings.html` 完成 View Own Appointments：列出目前登入使用者自己的 `Appointment`，依 `startAt` 排序、未來優先，不顯示其他使用者的預約（驗證：以兩個不同測試帳號各自建立預約後登入查看，各自僅看到自己的預約）
- [ ] 7.2 於 `AppointmentApiController` 實作 `POST /api/appointments/{id}/cancel` 完成 Cancel Own Appointment：僅擁有者可取消，將 `status` 改為 `CANCELLED`（非刪除），非本人請求回傳 403（驗證：以非擁有者帳號呼叫此 API 收到 403；擁有者呼叫後 SSMS/Azure Data Studio 連線本機 SQL Server 顯示該筆 `status` 變為 `CANCELLED`，且該時段重新出現於 availability 查詢結果）
- [ ] 7.3 於 `my-bookings.html` 新增取消按鈕並串接 7.2 的 API，取消後即時反映列表狀態（驗證：手動點擊取消後畫面列表即時反映該筆狀態變化）

## 8. 收尾與驗證

- [ ] 8.1 建立 `ShopConfig` 靜態店家資訊（店名/地址/電話），`index.html` 顯示店家介紹與導向 `/services` 的 CTA（驗證：開啟首頁可見店家名稱與 CTA 連結）
- [ ] 8.2 全站文案審閱，確認所有頁面與錯誤訊息皆為繁體中文，符合 `.spectra.yaml` 的 `locale: tw` 設定（驗證：逐頁人工檢視無簡體字或英文殘留文案）
- [ ] 8.3 撰寫 README 記錄本機啟動步驟（安裝 JDK 17+、確認本機 SQL Server 服務為 RUNNING、建立資料庫與 `booking_app` 登入帳號、`./mvnw spring-boot:run`）（驗證：依 README 步驟從零重建環境可成功啟動）
- [ ] 8.4 依 design.md 的驗收標準完整跑一次端到端手動驗證：註冊→登入→選服務與時段→建立預約→確認時段從可預約清單消失→於 `/my-bookings` 取消→確認時段重新出現且 SSMS/Azure Data Studio 連線本機 SQL Server 顯示 `CANCELLED`→登出後訪問 `/my-bookings` 與 `/book/{serviceId}` 導向 `/login`（驗證：全部步驟依序操作成功，無需額外程式修改）
