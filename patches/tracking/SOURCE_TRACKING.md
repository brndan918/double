# Double 26.2 — 來源、補丁與驗證追蹤

**狀態日期：** 2026-11-21
**候選版授權盤點：** 2026-12-16
**用途：** 記錄 feature patches、已核對的上游來源、有限範圍的驗證及未解風險。這不是法律意見、完整 SBOM 或相容性認證。

## 基線與建置識別

- Leaf baseline：`727618ad52de0c892e9fbea22e3107a4d1506d2d`
- Paper baseline：`e4d6dfd1597968e78a3d405dce73d1d1f14a4b81`
- Minecraft：26.2；Java：25
- 原有已建置開發包基線：`db438efe`（OP-only `/leaf diagnostics`）。設定審核／DFC counters 已由 recovery checkpoint `f245d5ba` 保存；目前外層 Git branch 為 `triple`、HEAD `f245d5ba`，工作樹仍含尚未提交的 Double 優化與 Triple 改動。Recovery stash `savepoint before feature-based multicore work 2026-11-20` 保留；Minecraft applied-source repo 的 Triple patch commit 為 `3920fb4`。
- feature patches 儲存於 `leaf-server/minecraft-patches/features/`、`leaf-server/paper-patches/features/` 及 `leaf-api/paper-patches/features/`。Paperweight 套用來源是生成產物，不是額外的 patch 來源。

## Patch 清冊與機械稽核

| Patch series | 數量 | 機械稽核結果 |
| --- | ---: | --- |
| Minecraft | 345 | 編號連續；mail/hunk 結構有效；修改／重新命名／刪除目標與套用樹相符 |
| Paper server | 84 | 同上 |
| Paper API | 23 | 同上 |
| **總計** | **452** | 結構檢查通過；來源與授權未完成清權 |

2026-12-16 對候選 repo 執行 `scripts/audit-patch-series.py`：三組 patch 均無編號缺漏、結構錯誤或找不到的套用目標。另以 SHA-256 與本機 Leaf 基線 `727618ad52de0c892e9fbea22e3107a4d1506d2d` 的 patch 檔比對：417 個 byte-identical、6 個不同、29 個在該 Leaf patch series 中不存在。這只建立與 Leaf patch series 的檔案關係，不足以判定差異 patch 或 Leaf patch 的原始來源授權。

`scripts/audit-patch-series.py` 已對這些 series 執行結構與目標稽核。這只能證明補丁格式、順序及檔案目標檢查通過，不等於每項功能正確、來源授權無誤或 patch 重播涵蓋所有最新 source commits。

乾淨 detached worktree `C:\double\reconstruction-db438efe` 在 `db438efe` 執行 `applyAllPatches` 成功（6 tasks executed，38m46s）。這證明該提交的補丁鏈可重放；該 worktree 未再執行編譯、完整測試或封裝。

本輪 `:leaf-server:applyAllServerPatches` 成功（42m50s；29 tasks，7 executed、22 up-to-date），並包含新增的 Paper server 測試 patch。這是目前工作樹的 patch replay 證據；不是乾淨 detached worktree 的全量重建。

`scripts/patch-provenance-inventory.py` 以每個 patch 前 40 行做機械分類；候選版 452 個 patch 的結果為：

| Header 分類 | 數量 |
| --- | ---: |
| 同時標 license 與 upstream | 164 |
| 只標 license | 58 |
| 只標 upstream 或 URL | 32 |
| header 未標 license、upstream 或 URL | 198 |

其中 222 個 patch 明確標示 license：GPL-3.0-only 117、MIT 85、LGPL-3.0-only 19、MPL-2.0 1。候選 repo 的 `licenses/` 現在包含 MIT、GPL、LGPL、Apache 與 MPL-2.0 文本。這些機械分類只反映 patch header，既不是完整來源清冊，也不是授權相容性判定。

候選版新增／改動的 29 個 patch 均未在 header 中明確標出 license 與 upstream；部分標示 Double 作者，仍須確認作者與專案授權意圖。更重要的是，patch 0222 與 Leaf 基線檔案完全相同，修改同一 mob-spawning 路徑並保留 Pufferfish 標記；Pufferfish patch 0081 明確標示 GPL-3.0-only。0222 是否屬於該 GPL 程式的衍生修改，尚未取得足以清權的來源比對或權利人確認。

**發布狀態：未通過授權清權。** 在釐清 patch 0222、補足缺少的來源／授權依據並檢查 MPL-2.0 通知義務前，不應把候選 repo 標示為已完成授權審查或公開發布。

## 已核對的來源與採用決策

| 來源／範圍 | 已知改動 | 決策與缺少的證據 |
| --- | --- | --- |
| FerriteCore 26.1，MIT，`0cef1f2add1f1329aa6e690e8e292acd625c5c6d` | Empty component patch sharing 與 block-state face-support cache 設計 | Double 在 patch 0333 以 copy-on-write 共用空 map，並以 18-bit packed `long` 儲存固定 cache。FastMap 不疊加於 Paper/Moonrise 共用表；全域 shape intern map 未採用。結構大小有 JOL 證據，查詢速度／伺服器收益未證明。 |
| Lithium，LGPL-3.0，pinned `c42972b6e9d21c8ff45559df6b271802050a22e2` | 對 14 個有 `SYNC SOURCE` metadata 的 Leaf feature patch 做比較；13 組無 drift，0241 的 `EntityEquipmentMixin.clear()` hook 時點不同 | Leaf 保留清除前 invalidation，因為 `clear()` 會先把 slots 清空。`EntityEquipmentTrackingTest` 覆蓋 unsubscribe/resubscribe。Leaf 0328/0052 的嵌入來源 revision `01597fb879b7a6d17c2420ec4e25a98df3bc8e7b` 和 pin 的五個 tracked source files byte-identical；不是全 Lithium 子系統稽核。 |
| C2ME，repo MIT，但 `c2me-opts-accel-opencl` 為 All Rights Reserved | Leaf 0166、0171、0327 引用較舊 revision `8138acfb32daf5d1b264780b6436eb8ff958c1b9` | 0166 是有容量上限的 thread-local BitSet pool，正常路徑會釋放。0327 DFC 修正了已找到的五項語意差異並保持 off by default。pinned C2ME 的 AquiferSampler 排序／插值差異未移植；完整 worldgen 等價仍未驗證。沒有採用 OpenCL 或第二套 chunk scheduler。 |
| Pufferfish／Leaf 非同步 mob-spawn 計數 | Pufferfish patch 0081 明列 GPL-3.0-only。Leaf patch 0222 修改 `ServerChunkCache` 的同一 mob-spawn 路徑，並在 patch 中保留 Pufferfish 區段註記；0222 與 pinned Leaf baseline 的檔案 byte-identical（SHA-256 `F79C9A7AC0480BC6250E1535F3F99CF95ADF208AA1CB68E75D6D293A4D5B9E3D`），有作者 mail header，但沒有來源 URL 或 license 宣告。這顯示它可能修改 GPL-3.0-only 程式，不應僅依專案「未標示 patch 預設 MIT」政策判定授權。 | Double 將 Leaf async mob-spawning 預設改為 off；既有明確 `true` 設定仍保留。沒有完成 gameplay、plugin 或並發壓力驗收。0222 的上游衍生內容與授權需由逐段來源比對及合格審查確認；在釐清前不能視為已通過來源／授權 gate。 |
| Double patch 0333 | Empty component map sharing、packed face-support bitset | 測試覆蓋 copy-on-write、prototype、reset、cache 與所有 block-state face-support 結果；模型測到反覆 canonicalize 空 map 有約 120 B/op churn，改為只在 bulk/reset 邊界 canonicalize。這不是 live server allocation 或 TPS/MSPT 測量。 |

以上是有界的 source review，不是 442 個 patch 的逐項 feature dispositions。其餘 Leaf patches、來源 revision、衍生／授權與測試對應仍需審核。

## 功能開關與風險預設盤點

已掃描 `leaf-server/src/main/java/org/dreeam/leaf/config/modules/` 下原有 63 個設定模組的 Boolean 開關、預設值與設定讀取點，並特別審核預設開啟、實驗性並發／worldgen 功能及舊設定遷移／fallback；新增一個獨立的 tile-entity count 開關後共 64 個模組。這是靜態程式碼盤點，不代表每個功能都完成伺服器開／關、外掛或長時間並發驗收；沒有依名稱將所有 Leaf 預設值一律翻轉。

| 開關 | 預設／fallback 決策 | 原因 |
| --- | --- | --- |
| `performance.faster-structure-gen-future-sequencing` | 無設定時改為 `false`；明確設定 `true` 仍生效 | Leaf 自身的設定說明警告 future compose tasks 的順序可能不一致；以 opt-in 避免未經驗證時改變世界生成任務排序。 |
| `performance.optimize-player-movement` | 無設定時改為 `false`；明確設定 `true` 仍生效 | 功能會略過原版 `maybeBackOffFromEdge` 邊緣檢查；設定說明明示可能改變原版邊緣保護行為。 |
| `performance.optimize-tile-entity-count` | 新增，預設 `false` | 原本與 `optimize-block-entities` 共用開關的 `World#getTileEntityCount` 快路徑只計算正在 tick 的 block entities，可能少於可見區塊內已載入的總數。現在可由管理員獨立 opt-in，並在設定註解中說明差異；block entity map 的優化開關不變。 |
| `performance.optimize-block-entities` 舊設定 | 舊 `optimise-block-entities: false` 現在會正確保留；新 `optimize-block-entities` 設定仍優先 | 修正遷移只複製舊值 `true`、錯誤忽略舊值 `false` 的 fallback。 |

Async mob spawning、parallel world ticking、async pathfinding、async entity tracking、worldgen FastRNG 與 DFC 等已標示實驗性／並行的功能維持關閉或需獨立 opt-in；啟用行為仍需按管理員選擇並做實際驗收。其他 Leaf 設定未發現足以支持本輪改預設的具體風險，故保持原值。

## DFC 與 fallback 行為

- DFC 是 Leaf 帶入的 C2ME 衍生功能，實驗性且預設關閉。
- `RandomState` 先保留原 router/sampler；bytecode generation 及 finalize 成功後才使用編譯結果。`RuntimeException` 或 `LinkageError` 時還原原 router 先前的 final-density 狀態，記錄例外並使用未編譯 router/sampler。fatal VM errors 不在 catch 範圍。
- DFC 每次編譯成功、編譯失敗及 fallback 都會更新固定的 atomic 累計計數；`/leaf diagnostics` 與 startup 診斷列出 `density-function-compiler.compile-successes`、`compile-failures` 及 `fallbacks`。計數不逐 tick 輸出，並於程序重啟時歸零。
- regression tests 注入 RuntimeException/LinkageError 驗證 rollback 與成功發布，並檢查 success/failure/fallback counters 的增量；測試比較內建 Overworld router/sampler（含 final-final density）的 22 個 density functions，在 3 個固定座標的精確值，並檢查未知節點單點／批次委派。
- 點值測試不證明生成區塊 NBT、datapack、載入／重載、固定 seed 世界或效能等價。未做世界生成驗收前維持關閉。

## 暫存緩衝區與 KDTree 建構改動（2026-11-19）

- `EntityActivation`、`DespawnMap`、`NatureSpawnChunkMap` 現在重用各自 world instance 的玩家快照、座標／indices 陣列及座標 wrapper；完成常規路徑後清除暫存玩家參照。這些路徑分別仍由 `optimize-entity-activation`、`optimize-mob-despawn`、`optimize-mob-spawning` 控制，三者預設均為 `false`，沒有變更設定預設。
- `KDTree2D`／`KDTree3D` 建樹工作 stack 使用可擴容的 primitive arrays；新增有效元素長度 overload，使呼叫端可以傳入較大、重用中的 indices array。原有 overload 保留。
- Paper server patch `0083-Double-test-KDTree-buffer-reuse.patch` 提供 3 項回歸測試，涵蓋 2D／3D 重複建樹、部分容量、空輸入與非法長度。
- 定向 `LeafTestSuite`：14 份 XML、58 tests、0 failures/errors/skips。完整 `:leaf-server:test`：126 份 XML、20,848 tests、0 failures/errors、19 skipped（Gradle `BUILD SUCCESSFUL`，12m04s）。
- `:leaf-server:assemble :leaf-server:createLeafclipJar` 成功（8m05s）。本地工作樹 server JAR SHA-256 `4A1D1A629F35A35658AB762AD3559306223BD1D86D1B206741D2EC7D3A1A3F09`，Leafclip JAR SHA-256 `EB9689EE7048A4A81F44373CCAF4781BD58DDB577FE5D0D65D237F40A1137A95`；server manifest 為 Double `26.2-DEV-f245d5b`。JAR 僅在 workspace build 目錄，沒有替換測試中的 OneDrive server。
- 尚未取得 JFR allocation、TPS/MSPT、GC 或相同負載的 Paper 對照數據；避免把配置重用推論寫成已證明的效能提升。未啟動新 JAR、未接受 EULA、未建立世界。

### 啟動記錄回歸與修正

- 使用者在隔離目錄啟動先前產生的 JAR 時，log 顯示 `[LeafConfig] Failed to load config modules!`，例外為 `NoSuchMethodException: DensityFunctionCompiler$CompilationStats.<init>()`。`LeafConfig.getClasses()` 會列出模組 package 下的 nested class；`ConfigModule.initModules()` 原先未檢查型別便逐一反射建構。
- `ConfigModule.initModules()` 現在只初始化具體 `ConfigModule` 子類；`ConfigModuleClassFilterTest` 驗證 `DensityFunctionCompiler` 被接受、巢狀 `CompilationStats` 被排除。
- 修正後定向 `LeafTestSuite` 59 tests、完整 `:leaf-server:test` 20,849 tests，均 0 failures/errors；完整測試 19 skipped。修正後 server／Leafclip JAR 已重新建置；server SHA-256 `588F2985ED919EDD0F85195DF0D518BAA57A39EB3B39126AB27180D049142C72`，Leafclip SHA-256 `290C996C4DDE45619376AE141BADDB5D858B92F8EF58EBD80F9011616C4D0065`。
- 修正後 runtime startup 尚未重跑；log 中因 `eula=false` 停止是預期行為。未接受 EULA、未建立世界，也未替換使用者的伺服器 JAR。

## Triple 功能核心初步實作（2026-11-21）

- Minecraft feature patch 0336 `Triple: offload mob counts and chunk generation` 將生物生成**計數**的不可變快照計算送至專用執行緒，並為 Moonrise parallel-safe chunk generation 接入獨立的 worker pool。此 patch 不將 entity spawning、紅石或其他世界寫入搬離主執行緒，也未移植 Lophine 的 Folia 區域 tick。
- `async.async-mob-spawning.enabled` 與新增的 `async.chunk-generation-core.enabled` 均預設關閉；區塊生成 worker 上限為 8，關閉時沿用 `MoonriseCommon.SERVER_GROUP`。測試只證明 spawn-count 聚合等價及已覆蓋的邊界，不證明 gameplay／plugin 相容或整體效能提升。
- `:leaf-server:applyAllServerPatches` 成功（5m36s）；patch audit：336 Minecraft、83 Paper server、23 Paper API，無 sequence／structure errors。完整 `:leaf-server:test`：128 XML、20,856 tests、0 failures/errors、19 skipped；`NaturalSpawnerAsyncTest` 3 tests 全通過。編譯及 `:leaf-server:assemble` 成功。
- 本地 server JAR：`leaf-server/build/libs/double-server-26.2.local-SNAPSHOT.jar`，SHA-256 `9AEFCE21A567422A690515EF1400D29C4AB1283959C468AD5EF806C21B4271F3`；manifest 顯示 branch `triple`。未實際啟動、未接受 EULA、未開啟世界。

## 診斷與測試版本對應

- `db438efe` r1 的 `DoubleDiagnostics` 回報 async mob-spawning、DFC 的**設定值**以及 BitSet pool hits/misses/bypasses/dropped/duplicate releases；該 JAR 沒有 DFC compile counters。2026-11-17 source diff 增加固定的 DFC compile success/failure/fallback counters。診斷命令需 OP；資料欄位固定、不含 player/world 資料，不做每 tick 輸出。設定值不是 runtime fallback 指標。
- `db438efe` 的 `:leaf-server:compileJava`、`:leaf-server:test --tests org.bukkit.support.suite.LeafTestSuite` 及完整 `:leaf-server:test` 均通過。完整 run 有 124 份 JUnit XML、20,843 tests、0 failures/errors、19 skips（FactoryItemMaterial 4、RegistryClass 9、RegistryConversion 6）；Gradle 回報 `BUILD SUCCESSFUL`，耗時 10m52s。
- 2026-11-17 recovery checkpoint `f245d5ba` 保存設定審核與 DFC counters；其當時 `:leaf-server:applyAllServerPatches` 成功（7m37s），定向 `LeafTestSuite` 為 55 tests、0 failures/errors/skips。這是歷史驗證，不取代上方 2026-11-19 工作樹的完整測試與建置結果。
- `:leaf-server:assemble :leaf-server:createLeafclipJar` 在 `db438efe` 成功，Java 25.0.4，7m26s。Leafclip 在全新暫存目錄載入 Double、輸出 startup diagnostics、發現 0 plugins，並因 `eula=false` 正常停止；沒有接受 EULA 或建立世界。

## 開發包識別

程式提交 `db438efe`：

| Artifact | SHA-256 |
| --- | --- |
| `double-server-26.2.local-SNAPSHOT.jar` | `6E5BC0C981735E8F5E80D97D9A0685BC32B6EAFBD2A70FEE7071C1AD3DA0C507` |
| `double-leafclip-26.2.local-SNAPSHOT.jar` | `4E9B3CA0CB82A7A8F9F6D673F7FD264ACF2DAEAC6A4B6A52E1A3323D4D7D880D` |
| `double-dev-26.2-db438efe-r1.zip` | `73EEE5EF822E4296D24A8F8801DA0BC27124D6DFED68F0C7FB66A6C8C46998D6` |

伺服器 manifest title/brand/version 為 `Double`、`doublemc:double`、`26.2-DEV-db438ef`；診斷命令 class 存在。開發包不是正式 release，也不證明 Paper plugin、世界讀寫、升級、安全回復或伺服器效能。

## 尚未完成

1. 442 個 patches 的逐項來源 revision、衍生內容、license、依賴 notices 與 SPDX/SBOM 審查；尤其確認 Leaf patch 0222 是否衍生或修改 Pufferfish GPL-3.0-only patch 0081 的程式。
2. 代表性 Paper plugins、Paper 26.2 disposable world 的啟動／存檔／停止／重啟／回復。
3. 固定 seed/datapacks worldgen NBT 比較及 gameplay、concurrency、shutdown stress。
4. Paper/Leaf/Double 同機同世界 workload 的 JFR、heap、GC、TPS/MSPT、chunk 與 save latency 對照。
5. 完整 fallback/config 開關驗收和 release candidate 操作演練。

未取得世界副本、plugins 與正式負載資料；不要把缺少的驗收寫成已通過。
