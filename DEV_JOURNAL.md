# 開發者設計精華日誌

## 專案概覽
- 目的：單一美甲師的線上預約系統，現場付款，不處理線上金流
- 已完成：會員註冊、登入、登出、受保護路由、資料表與種子資料
- 未完成：服務列表、可預約時段、建立預約、我的預約與取消、首頁、README（archived change 的 tasks 4–8）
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

## 如果重新設計
- 測試改用 Testcontainers 或 CI 的 SQL Server service，不依賴某一台機器
- 資料庫帳號密碼改由環境變數提供

目前的技術債：
- `application.properties` 有寫死的本機資料庫密碼（設計文件已接受，僅供本機練習）；要正式使用前必須換掉並改用環境變數
- 沒有 CI；`@SpringBootTest` 仍需要 SQL Server
- change 已封存，但 tasks 4–8 未完成，也沒有 `openspec/specs/` 主規格
- 設計用「交易內重查」防止重複預約，預設隔離等級下擋不住併發，實作時要加鎖

## 變更紀錄
- 2026-07-03：建立專案，完成會員註冊與登入。
- 2026-12-23：接入 F-Team 開發流程。保留 Spectra 區塊並補上共用規則、`docs/CODEMAP.md` 與本日誌。Spectra 管需求與規格，F-Team 管任務、審查與合併，避免兩邊各維護一份規格。
- 2026-12-23：修正註冊、授權與時段查詢。
  - 註冊加上後端驗證（格式、長度、BCrypt 的 72 bytes 上限）；同時註冊同一個 Email 時顯示錯誤而不是 500。
  - `SecurityConfig` 改成預設要登入，只列公開頁面，避免之後的預約 API 忘記保護。
  - 時段查詢改成 `findOverlapping`：跨所有服務並用時間重疊判斷。
  - 新增 25 個不需要 SQL Server 的測試，測試依賴加入 H2。
