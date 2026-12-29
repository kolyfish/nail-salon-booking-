## 1. 服務與時段

- [x] 1.1 Public Service Listing：`/services` 只列出啟用中的服務（驗證：BookingFlowTest）
- [x] 1.2 Available Time Slot Computation：套用「建立預約與查詢時段共用同一套運算」與「店家時區固定為 Asia/Taipei」（驗證：AvailabilityServiceTest）

## 2. 預約

- [x] 2.1 Create Appointment：套用「鎖定當天的營業時間列」，衝突回 409（驗證：BookingFlowTest）
- [x] 2.2 View Own Appointments 與 Cancel Own Appointment：非本人回 403（驗證：BookingFlowTest）
- [x] 2.3 API Authentication Response：未登入回 401（驗證：BookingFlowTest）
- [x] 2.4 確認既有的 Customer Registration、Customer Login、Protected Routes Require Authentication 沒有被改壞（驗證：BookingFlowTest、AuthControllerWebTest）

## 3. 收尾

- [x] 3.1 Local 模式使用 H2 檔案資料庫，並撰寫 README（驗證：依 README 啟動）
- [x] 3.2 首頁與全站繁體中文畫面，瀏覽器走完整流程（驗證：人工操作）
