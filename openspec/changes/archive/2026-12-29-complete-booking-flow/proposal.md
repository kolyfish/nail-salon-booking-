## Why

會員登入已完成，但客人還不能看服務、選時段或預約。前一個 change 在 tasks 4–8 未完成時就封存，而且規格有兩個錯：併發只要求交易內重查，擋不住兩人同時搶同一時段；也沒有定義 API 未登入時的回應。

## What Changes

- 服務列表、可預約時段、建立預約、我的預約、取消、首頁
- 建立預約改為先取得資料庫鎖再檢查，衝突判斷跨所有服務
- API 未登入回 401，不導向登入頁
- 新增 `local` 模式，用 H2 檔案資料庫，沒有 SQL Server 也能執行

## Non-Goals

- 通知（Email、LINE、簡訊）、線上金流、管理後台、多位美甲師
- 修改既有的 Flyway migration 或資料表

## Capabilities

### New Capabilities

- `service-catalog`: 公開的服務列表
- `appointment-booking`: 時段運算、建立、查看與取消預約
- `member-auth`: 既有的會員功能，前次封存時未併入主規格，這次補上

### Modified Capabilities

（None）

## Impact

- Affected specs: service-catalog, appointment-booking, member-auth
- Affected code:
  - Modified: pom.xml, src/main/java/com/nailsalon/booking/config/SecurityConfig.java, src/main/java/com/nailsalon/booking/repository/BusinessHoursRepository.java, src/main/java/com/nailsalon/booking/repository/AppointmentRepository.java
  - New: src/main/java/com/nailsalon/booking/service/AvailabilityService.java, src/main/java/com/nailsalon/booking/service/AppointmentService.java, src/main/resources/application-local.properties, src/main/resources/shop.yaml, README.md
