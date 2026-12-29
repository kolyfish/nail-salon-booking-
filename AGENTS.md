<!-- SPECTRA:START v1.6.0 -->

# Spectra Instructions

This project uses Spectra for Spec-Driven Development(SDD). Specs live in `openspec/specs/`, change proposals in `openspec/changes/`.

## Use `$spectra-*` skills when:

- An explicitly requested Spectra decision needs structure → `$spectra-discuss`
- An explicitly requested Spectra decision needs more than one session → `$spectra-map`
- User explicitly requests a Spectra change proposal → `$spectra-propose`
- Continue tasks for an identified change → `$spectra-apply`
- Update requirements or plans for an identified change → `$spectra-ingest`
- Check implementation matches artifacts → `$spectra-verify`
- An identified change has implementation ready for code-quality review → `$spectra-review`
- Analyze artifact consistency before coding → `$spectra-analyze`
- A security audit of changed code is explicitly requested → `$spectra-audit`
- Check stale changes before resuming → `$spectra-drift`
- Systematic debugging is explicitly requested, or a failure persists after two focused attempts → `$spectra-debug`
- An identified change has every task done and verified → `$spectra-archive`
- Commit only files related to a specific change → `$spectra-commit`

Explicit skill invocation takes precedence. Apply existing authorization within its unchanged scope.

## Workflow

discuss? → propose → apply ⇄ ingest → verify / review → archive

- `discuss` is optional — skip if requirements are clear
- `map` takes the place of `discuss` when the open decisions need more than one session
- Requirements change mid-work? `ingest` → resume `apply`. When the user drafted the change in plan mode (`/plan`), that plan is the `ingest` source.

## Parked Changes

Changes can be parked（暫存）— temporarily moved out of `openspec/changes/`. Parked changes won't appear in `spectra list` but can be found with `spectra list --parked`. To restore: `spectra unpark <name>`. The `$spectra-apply` and `$spectra-ingest` skills disclose parking and restore when the named operation is already explicitly requested; respect a known refusal, otherwise ask for missing authorization.

<!-- SPECTRA:END -->

# 開發與驗證規則

> 給所有 AI agent 與貢獻者共用。這是公開 repo：不寫個人路徑、密碼、token、內部主機名稱。
> 上方 SPECTRA 區塊由 Spectra 管理，不要手動改；自訂規則寫在這裡。
> `f-*`、`tt-*` 是 [F-Team](https://github.com/chemistrywow31/F-Team) 與 tracking-task 的指令，沒安裝可以略過。

## 1. 技術與指令
- **技術**：Java 17、Spring Boot 4.1、Thymeleaf、Spring Data JPA、Flyway、SQL Server
- **先讀**：`docs/CODEMAP.md` → `DEV_JOURNAL.md` → `openspec/` 內的設計與規格
- **編譯**（不需要資料庫）：`./mvnw test-compile`
- **不需要資料庫的測試**：`./mvnw test -Dtest='AuthControllerWebTest,AppointmentOverlapTest,AvailabilityServiceTest,BookingFlowTest'`
- **全部測試**：`./mvnw test`。其中 `@SpringBootTest` **要先啟動本機 SQL Server** 並建好 `nail_salon_booking`；沒有資料庫就標 `NOT_RUN`，不要說成通過
- **啟動**：`./mvnw spring-boot:run`；沒有 SQL Server 就加 `-Dspring-boot.run.profiles=local`（H2）。網址是 `http://localhost:8082/`

## 2. Spectra 與 F-Team 怎麼分工
- **Spectra 管「做什麼」**：需求、設計、規格、工作拆解都放 `openspec/`
- **F-Team 管「怎麼交付」**：看板、複雜度、審查、合併。看板任務只連到 openspec 的 change，不另外抄一份規格

## 3. 不能破壞的規則
- 已合併的 Flyway migration 不能改，只能新增下一個版本；Entity 要與資料表一致（`ddl-auto=validate`）
- 密碼一律用 `PasswordEncoder` 雜湊；登入失敗只給通用訊息，不透露帳號是否存在
- `SecurityConfig` 只列公開頁面，其他一律要登入；新增公開頁面或靜態資源時才需要加進清單。漏掉靜態資源時，登入後還會被導到那個檔案而不是原本的頁面
- 查詢或取消預約時，要確認資料屬於目前登入者，不是本人回 403
- 建立預約要防止同時搶同一時段。只在 `@Transactional` 裡重查一次並不夠，要搭配資料庫鎖或 `SERIALIZABLE`，並補併發測試
- 檢查時段衝突一律用 `AppointmentRepository.findOverlapping`：跨所有服務（只有一位美甲師），並用時間重疊判斷
- 不新增寫死的帳號密碼，新設定用環境變數
- 畫面與錯誤訊息用繁體中文

## 4. 複雜度與審查

| 等級 | 條件 | 測試 | 審查 |
|---|---|---|---|
| **C0** | 文件、文案；≤30 行且 ≤2 檔 | 編譯通過 | 免獨立審 |
| **C1** | 既有模組小調整；≤200 行且 ≤5 檔 | 受影響的測試；修 bug 要補回歸測試 | 1 次輕量獨立審 |
| **C2** | 跨多檔功能、新頁面、新 API | 加測失敗路徑；有 UI 就用真瀏覽器確認 | 標準獨立審 |
| **C3** | Flyway migration、登入授權、個資、CI 與部署 | 完整主流程 + 資安案例 | 獨立審 + 架構終審 |

裁決只有 `SHIP | NEEDS_WORK | BLOCKED`，只有 `HIGH` 缺陷、檢查失敗或外洩會擋合併。審查者不能是作者。

## 5. 分支與任務
- 從最新的 `main` 開分支，不直接 push `main`；push 前更新 `DEV_JOURNAL.md` 的「變更紀錄」
- 審查 `SHIP` 與檢查通過必須是**同一個 head SHA**，再 squash 合併
- 開工前看板：`tt-sync board nail-salon-booking`；同主題的追加需求用 `tt-sync update <id> --append-note`，不重開任務
- 問 Owner 前先查：`tt-mem match "<問題>" --project nail-salon-booking`

## 6. 紅線（Owner 明確同意才能做）
- 讀取或記錄環境變數檔、金鑰、憑證
- force-push、直接 push `main`、刪除或重建資料庫
- `git worktree prune`、`git gc --prune`、`git reflog expire`
