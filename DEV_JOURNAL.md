# 開發者設計精華日誌

## 專案概覽
- 目的：單一美甲師的線上預約系統，現場付款，不處理線上金流
- 已完成：註冊登入、服務列表、可預約時段、建立預約、我的預約與取消、首頁
- 未完成：在 SQL Server 上驗證（目前只用 H2 驗證過）
- 技術棧：Java 17、Spring Boot 4.1、Thymeleaf、Spring Security、Spring Data JPA、Flyway、SQL Server

## 架構設計
- 目錄結構與模組職責：見 `docs/CODEMAP.md`
- 資料流向：
```
瀏覽器 → SecurityConfig（驗證、CSRF）→ Controller → Repository → SQL Server
登入：/login → UserDetailsServiceImpl → AppUserPrincipal → HttpSession
```

## 關鍵設計決策
完整理由見 `openspec/changes/archive/2026-07-04-nail-salon-booking/design.md`：
- Form Login + HttpSession，不用 JWT
- 不建立 Staff 表：只有一位美甲師，任一時間只服務一位客人
- 可預約時段用純函式計算，方便不靠資料庫做單元測試
- port 用 8082，避開原開發機被占用的常見埠
- 防止重複預約：先鎖住當天的 `business_hours` 再計算時段。空時段沒有預約可以鎖，而營業時間每個星期最多一列，不同服務也會互相排隊，不需要新增 migration
- API 未登入回 401 而不是導向登入頁，否則前端會拿到登入頁的 HTML。CSRF 檢查早於登入檢查，所以 `accessDeniedHandler` 也要處理未登入的情況
- 只開放 90 天內的日期；`startAt` 是店家當地時間，帶時區就拒絕
- 流程測試用固定時鐘，否則測試日期會隨時間超出 90 天範圍
- `local` 模式用 H2 檔案資料庫，沒有 SQL Server 也能執行；`shop.yaml` 不放進 `.properties`，因為後者以 Latin-1 讀取會讓中文變亂碼

## 如果重新設計
- 測試改用 Testcontainers 或 CI 的 SQL Server service，不依賴某一台機器
- 資料庫帳號密碼改由環境變數提供

目前的技術債：
- `application.properties` 有寫死的本機資料庫密碼（設計文件已接受，僅供本機練習）；要正式使用前必須換掉並改用環境變數
- 需要 SQL Server 的測試在本機跑不了，只在 CI 執行
- `business_hours` 沒有 `UNIQUE(weekday)`：同一個星期出現兩列時，那天會無法預約；SQL Server 也可能因為沒有索引而鎖住整張表
- H2 與 SQL Server 的鎖定行為不完全相同，併發測試要在 SQL Server 上再跑一次

## 變更紀錄
- 2026-07-03：建立專案，完成會員註冊與登入。
- 2026-12-23：接入 F-Team 開發流程。保留 Spectra 區塊並補上共用規則、`docs/CODEMAP.md` 與本日誌。Spectra 管需求與規格，F-Team 管任務、審查與合併，避免兩邊各維護一份規格。
- 2026-12-23：修正註冊、授權與時段查詢。
  - 註冊加上後端驗證（格式、長度、BCrypt 的 72 bytes 上限）；同時註冊同一個 Email 時顯示錯誤而不是 500。
  - `SecurityConfig` 改成預設要登入，只列公開頁面，避免之後的預約 API 忘記保護。
  - 時段查詢改成 `findOverlapping`：跨所有服務並用時間重疊判斷。
  - 新增 25 個不需要 SQL Server 的測試，測試依賴加入 H2。
- 2026-12-29：完成預約流程（Spectra change `complete-booking-flow`）。
  - 新增服務列表、時段查詢、建立與取消預約、首頁、共用版面與 README。
  - 修正規格：建立預約前先上鎖、衝突判斷跨所有服務、API 未登入回 401、已開始的預約不能取消。
  - 新增 H2 的 `local` 模式；併發測試在拿掉鎖時會失敗（建立 8 筆），加鎖後只建立 1 筆。
  - Spectra 升級到 3.1.1，app 自動更新 skills 與 `CLAUDE.md`、`AGENTS.md` 的 Spectra 區塊。
- 2026-12-29：修正獨立審查找到的問題（2 個中等、6 個輕微），沒有新增 migration。
  - 未登入又沒有 CSRF token 的 API 請求改回 401；限制只能預約 90 天內；拒絕帶時區的開始時間；預約成功後按鈕維持停用。
  - 補上原本改壞也不會失敗的測試：週日營業時間、店家時區、我的預約分組與排序，以及不需要 SQL Server 的註冊登入測試。
  - README 寫明營業時間的資料限制，並更正鎖定範圍的說明。
- 2026-12-29：修正註冊後看不到「註冊成功」，而且登入後又回到登入頁：`/login?registered` 原本沒有放行。另外修正按上一頁回到選擇時段時，日期與時段對不上。
- 2026-12-29：首頁改版，加入流動的水晶背景、指甲形狀的照片與更豐富的字體。
  - 背景用 WebGL 即時繪製，不需要影片或套件；不支援時顯示靜態漸層，系統設定「減少動態」時會停止。
  - 字體從 Google Fonts 載入，因為中文字體自行打包太大；連不上時改用系統字體。
- 2026-12-29：處理複審、架構終審與功能測試找到的問題，並加入 GitHub Actions。
  - Email 不分大小寫；等鎖最多 5 秒，逾時回 503；每人最多 3 筆未來預約，避免一個人占滿時段。
  - 登入頁放太久、登入狀態失效、送出後斷線時，畫面會說明原因與下一步。
  - 流程測試抽成 `BookingFlowScenarios`，H2 與 SQL Server 共用；SQL Server 版在 CI 的一次性資料庫執行，RCSI 開與關各跑一次。
  - 上線前仍要處理：`V2__seed_data.sql` 的測試會員密碼是公開的、更換資料庫密碼、改驗證資料庫憑證、HTTPS 與安全 cookie。
- 2026-12-29：修正 904e91c 的獨立審查問題。Google 字體沒回應時不再整頁空白、首頁文字墊柔光讓對比穩定、CI 建庫會重試，SQL Server 測試只認名稱是 `nail_salon_booking_ci` 的資料庫。
- 2026-12-29：新增 `docs/beginner-guide.md`，用新手看得懂的方式說明功能、設計理由與當初的選擇。
- 2026-12-29：SQL Server 測試首次在 GitHub Actions 通過（Flyway、鎖定與併發，RCSI 開與關），任務 5.3 完成。
- 2026-12-29：封存 `complete-booking-flow`，建立 `openspec/specs/` 的三份正式規格（會員、服務、預約）。
- 2026-12-30：修正 b2bb38e 複審的問題。字體改在頁面載入後才加入，Google 沒回應時預約頁仍會顯示時段；首頁地址與電話改用深色字；CI 會擋下被跳過的 SQL Server 測試；只差大小寫的舊帳號都能登入。
