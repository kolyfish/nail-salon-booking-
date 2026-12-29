# 美甲預約系統

單一美甲師的線上預約：看服務 → 註冊登入 → 選時段 → 預約 → 取消，現場付款。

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

客人最多可以預約 90 天內的時段，要調整就改 `AvailabilityService` 的 `MAX_DAYS_AHEAD`。

## 測試

```bash
./mvnw test -Dtest='AuthControllerWebTest,AppointmentOverlapTest,AvailabilityServiceTest,BookingFlowTest'
```

以上不需要資料庫。`./mvnw test` 會跑全部測試，需要 SQL Server。
