# 美甲預約系統

單一美甲師的線上預約：看服務 → 註冊登入 → 選時段 → 預約 → 取消，現場付款。

![首頁：流動的水晶背景與美甲照片](docs/images/home.jpg)

**技術**：Java 17、Spring Boot 4.1、Spring Security、Spring Data JPA、Flyway、SQL Server、Thymeleaf、原生 JavaScript 與 WebGL

## 這個專案解決的問題：兩個人同時搶同一個時段

只在交易裡「先查有沒有空，再寫入」擋不住：兩個請求會同時查到有空，然後各寫一筆。空時段也沒有預約紀錄可以鎖。

做法是**先鎖住那個星期幾的營業時間，再查時段、再寫入**。不同服務共用同一位美甲師，所以也要一起排隊。

```mermaid
sequenceDiagram
    participant A as 客人 A
    participant B as 客人 B
    participant DB as 資料庫
    A->>DB: 鎖住營業時間
    B->>DB: 鎖住營業時間（等待）
    A->>DB: 時段有空，寫入並 commit
    DB-->>B: 取得鎖
    B->>DB: 重新查詢，時段已滿
    DB-->>B: 409，畫面更新時段
```

測試讓 8 個請求同時預約重疊的時段，只能成功 1 筆；把鎖拿掉，測試就會失敗。

其他設計：

- 等鎖有上限，逾時回 503，避免一個卡住的交易拖垮整站
- 沒列為公開的頁面一律要登入；取消預約會檢查是不是本人
- 規格、設計決策與取捨見 [`openspec/`](openspec/) 與 [`DEV_JOURNAL.md`](DEV_JOURNAL.md)

第一次看這個專案，可以從[新手導讀](docs/beginner-guide.md)開始。

## 本機執行（不需要 SQL Server）

需要 JDK 17 以上。

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

開啟 http://localhost:8082/ ，自行註冊帳號即可預約。

資料存在 `.data/`，重開後仍在；停止程式後刪掉該資料夾就會重置。

macOS 用 Homebrew 安裝 JDK 後如果找不到 Java，先執行：

```bash
export JAVA_HOME="$(brew --prefix openjdk@17)/libexec/openjdk.jdk/Contents/Home"
```

## 使用 SQL Server

1. 確認本機 SQL Server 已啟動
2. 建立資料庫 `nail_salon_booking` 與登入帳號 `booking_app`，連線設定見 `application.properties`
3. `./mvnw spring-boot:run`，Flyway 會自動建表並寫入種子資料

## 調整店家資料

- 店名、地址、電話：`src/main/resources/shop.yaml`
- 首頁照片：換掉 `src/main/resources/static/images/manicure.jpg` 即可，並更新 `index.html` 的 `alt`。目前這張來自 [StockSnap](https://stocksnap.io/photo/people-hands-XX356Q6EI4)（Freestocks.org，CC0）
- 服務、營業時間、公休日：直接修改資料表 `service`、`business_hours`、`blocked_date`，沒有管理後台

修改 `business_hours` 時要注意，不符合的話那個星期幾會無法預約：

- `weekday` 是 0（週日）到 6（週六），每天最多一列，公休日就不要有資料
- 時間格式是 `HH:mm`，例如 `09:00`；不能寫 `9:00` 或 `24:00`

客人最多可以預約 90 天內的時段，每人最多保留 3 筆未來預約；要調整就改 `AvailabilityService` 的 `MAX_DAYS_AHEAD` 與 `AppointmentService` 的 `MAX_UPCOMING`。

不要直接在 `appointment` 新增預約：這樣不會經過上面的鎖，可能和線上預約撞期。目前還沒有店家後台，電話預約請客人自行上網預約；整天不營業就加進 `blocked_date`。

## 測試

```bash
./mvnw test -Dtest='AuthControllerWebTest,AppointmentOverlapTest,AvailabilityServiceTest,BookingFlowTest'
```

以上不需要資料庫。`./mvnw test` 會跑全部測試，需要 SQL Server。

`BookingFlowSqlServerTest` 會清空會員與預約，所以只有 `SPRING_DATASOURCE_URL` 指向名稱是 `nail_salon_booking_ci` 的資料庫才會執行。GitHub Actions 會在每個 PR 用一次性的 SQL Server 跑它。
