## Context

單一美甲師，任一時間只服務一位客人。既有資料表與 migration 不變。

## Goals / Non-Goals

**Goals:** 客人能完成「看服務 → 登入 → 選時段 → 預約 → 取消」；同一時段不會重複預約。

**Non-Goals:** 通知、金流、後台、多位美甲師。

## Decisions

### 鎖定當天的營業時間列

建立預約時先用 `PESSIMISTIC_WRITE` 鎖住該星期的 `business_hours`，再計算時段並寫入。每個星期最多一列，所以不同服務也會互相排隊，而且不需要新的 migration。考慮過 `SERIALIZABLE`，但衝突時會丟出死結錯誤，還要另外處理重試。

### 建立預約與查詢時段共用同一套運算

送出的 `startAt` 必須在運算結果內，營業時間外、公休日、已過去與已被預約的時段因此一次擋下。

### 店家時區固定為 Asia/Taipei

「今天」與「已過去」依店家時間判斷，不受伺服器時區影響。

### 只開放 90 天內的日期

範圍外的日期查詢時回空清單、建立時回 409。避免約到不合理的未來，也避免極端日期在運算時溢位。

### Local 模式使用 H2 檔案資料庫

由 Entity 建表並載入種子資料。預設模式仍是 SQL Server 與 Flyway。

## Risks / Trade-offs

- 不同日期也可能互相排隊：`weekday` 沒有索引，SQL Server 的 `holdlock` 可能鎖住整張表（依產生的 SQL 推論，尚未實測） → 單店流量低，可以接受
- 資料表沒有限制每個星期只能一列，重複時該天會無法預約 → README 已寫明；之後可用新的 migration 加上 `UNIQUE(weekday)`，同時縮小鎖定範圍
- H2 與 SQL Server 的鎖定行為不完全相同 → 部署前要在 SQL Server 上重跑併發測試
