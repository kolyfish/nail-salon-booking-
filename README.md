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
- 服務、營業時間、公休日：直接修改資料表 `service`、`business_hours`、`blocked_date`，沒有管理後台

## 測試

```bash
./mvnw test -Dtest='AuthControllerWebTest,AppointmentOverlapTest,AvailabilityServiceTest,BookingFlowTest'
```

以上不需要資料庫。`./mvnw test` 會跑全部測試，需要 SQL Server。
