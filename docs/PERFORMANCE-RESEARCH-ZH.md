# 待驗證的效能候選與 BFS 實驗

日期：2026-12-17

## 範圍與閱讀方式

本文件列出 **44 個效能候選方向**，並記錄已做過、但未採用的 BFS 實驗。它不是已完成優化清單，也不代表 44 個已證明的瓶頸；目前沒有目標伺服器的 JFR、Spark profile 或代表性負載數據，因此除已有合成 JMH 的項目外，均應先剖析、再決定是否實作。下方另記錄本次從候選中實作的單一玩家距離查詢路徑；這不構成端到端效益證據。

文中的「已確認」只描述程式碼中確實存在的工作量、配置或同步；「假設」是尚待 profiler/JMH 驗證的成本或收益。**本次沒有確認到可重現的功能 bug**；不把效能假設當成 bug。

## 優先盤點

| # | 優先度 | 程式碼證據與候選方向 | 如何確認收益／注意事項 |
|---:|:---:|---|---|
| 1 | P1 | `world/EntityActivation.java#getEntities()`：每位合資格玩家分別呼叫一次 `leaf$getEntities()`。可評估減少重疊玩家範圍重複查詢。 | 記錄玩家數、查詢時間、觸及/重複命中的 chunk/entity。合併範圍前必須保留每玩家啟用距離及 plugin hook 語義。 |
| 2 | P2 | 同一方法每位玩家建立擴張 AABB，並呼叫 `PlatformHooks.addToGetEntities()`。可量測 AABB/hook 的配置與呼叫成本。 | 比較 allocation profile；不可重用可能被 hook 保存的可變物件，也不可省略 hook。 |
| 3 | P1 | `EntityActivation.activateEntities()` 多人時仍每次 `kdTree2.build(...)`；單一合資格玩家已改用單點距離，略過建樹。 | 多人情況仍需以玩家數分組量 build/query；單人分支以 KD-tree 單點結果做精確等價測試。 |
| 4 | P2 | 同處在 `DynamicActivationofBrain.enabled` 時另建 `kdTree3`。 | 分別量有/無 DAB 的樹建置比例；兩棵樹的維度與查詢條件不同，不可直接假定可共用。 |
| 5 | P1 | `EntityActivation.activateEntities(int, ...)` 對每個候選 entity 查 2D 最近玩家距離；單一合資格玩家時改為直接單點平方距離。 | 記錄候選 entity 數及查詢次數/耗時；直接路徑僅覆蓋單一玩家，尚未量測實際 workload 比例。 |
| 6 | P2 | `EntityActivation` 每 tick 重設 activation ranges、複製玩家座標並建立索引。 | 分段量測範圍整理、snapshot、座標整理、樹建置；只改 profile 指出的佔比。 |
| 7 | P1 | `world/DespawnMap.java#tick()` 多位合資格玩家時重建 3D KD-tree；單一玩家時已略過建樹。 | 多人情況需量玩家數對 build 成本的影響；保留 `PLAYER_AFFECTS_SPAWNING` 篩選語義。 |
| 8 | P1 | `DespawnMap#checkDespawn()` 對每個被訪問 mob 執行最近玩家距離查詢；單一玩家時改為直接單點平方距離。 | 記錄 tick list mob 數、eligible mob 數與查詢次數；尚未量測不同 entity 密度下的收益。 |
| 9 | P3 | `DespawnMap#tick()` 每 tick 讀取 despawn range 設定、走訪 map 並解讀 `OptionalInt`。 | 先確認此段在 profile 中有可見比例；若有，才評估在設定變更時預計算，不能漏掉 fallback 設定。 |
| 10 | P2 | `world/RandomTickSystem.java#tickBlock()` 每個抽中的 block 建立新的 immutable `BlockPos`；已有 `MutableBlockPos` 分支。 | 比較兩分支 allocation 與吞吐；mutable 位置可能被 state/plugin 保留，需先檢查 API/事件契約並跑相容測試。 |
| 11 | P2 | `RandomTickSystem#collectTickingChunks()` 在四 chunk 批次與尾端路徑分別對 `samples`、`weights` 呼叫 `LongArrays.grow()`。 | 暖機後量陣列擴容量與配置次數；`grow()` 容量足夠時不配置，不能以呼叫次數當作 GC 證據。 |
| 12 | P2 | `RandomTickSystem#populateChunkTickingCount()` 先走訪 sections 計數，再走訪一次填陣列，dirty 時配置新的 `int[]`。 | 追蹤 ticking-list dirty 頻率及配置量；考慮重用緩衝時需另存有效元素數，避免把陣列容量誤當元素數。 |
| 13 | P3 | 同一 helper 兩次呼叫 `chunk.getSections()`，並在計數/填值各自走訪 sections。 | 比較將 sections 參照保存在 local 是否有可測量差異；僅屬低風險微優化，沒有 profile 證據時不值得增加複雜度。 |
| 14 | P2 | `RandomTickSystem#sampling()` 依累積權重逐項前進，並將樣本逐筆加入可成長 queue。 | 在 section 數量與權重分布不同的世界量測抽樣成本、queue 擴容；任何改寫都須維持機率分布及 RNG 消耗順序。 |
| 15 | P3 | `RandomTickSystem#iceSnow()` 走訪 entity-ticking chunks 並執行降雪/結冰抽樣。 | 分開量 precipitation 分支與一般 random tick；檢查常見設定下的呼叫比例，避免減少必要的天氣更新。 |
| 16 | P1 | `world/NatureSpawnChunkMap.java#buildMergedBfs()` 多 radius bucket 時更新 `maxRadiusByCenter`，即使中心完全不重複也需彙整。 | 現有合成 JMH 在 500 unique/clustered 分別慢 6.4%/7.2%；量實際中心重複率，再評估自適應策略並把偵測成本算入。 |
| 17 | P2 | 同類別單 radius bucket 仍對中心排序再去重。 | 以每 bucket 玩家數、重複率比較 sort/deduplicate 與 primitive set；避免先入為主地認定 hash set 更快。 |
| 18 | P2 | `NatureSpawnChunkMap#tick()` 每次建立 player KD-tree 並整理座標。 | 量 BFS、座標、KD-tree 各自耗時；和 EntityActivation/DespawnMap 的玩家過濾條件不同，只有一致資料才可考慮共用。 |
| 19 | P2 | `collectSpawningChunks()` 對 BFS 集合中的每個 key 查 `fullChunksNonSync` 並檢查 chunk status。 | 量 unique BFS key、miss/hit、status 通過數；探索能否在集合建立時減少不必要 key，須維持輸出 chunk 集完全相同。 |
| 20 | P2 | BFS offsets 對每個中心逐筆插入 `LongOpenHashSet`。跨中心重疊會重複做 hash 插入，即使最後集合會去重。 | JMH 加入貼近真實的相鄰中心/不同 radius 分布；更積極的覆蓋消除只有在 set-equivalence 測試後才考慮。 |
| 21 | P2 | `world/ChunkCache.java#clear()` 在非空時清除整個 key/value backing arrays。 | 量 clear 前容量、size 與 clear 時間；若大容量、低佔用且頻繁 clear，再比較 occupied-slot 清除或 generation-stamp。 |
| 22 | P3 | `ChunkCache` 初始容量固定為 `arraySize(1024, 0.5)`。 | 先確認實際建構數及各實例 size 分布；低佔用實例多時才比較較小初始容量與 resize 成本。 |
| 23 | P2 | `ChunkCache#get()` 在成功的非快取查找後更新最近 key/value 快取。 | 用真實 key trace 比較高重複讀、均勻讀與寫入比例；快取對連續同 key 有利，不能用隨機 trace 單獨下結論。 |
| 24 | P3 | 同類別採 0.5 load factor 與線性探測，空間/探測次數取捨固定。 | JMH 測不同佔用率、hash 分布、miss 比例；同時記憶體與查找延遲，勿只看平均 hit。 |
| 25 | P1 | `async/tracker/AsyncTracker.java#tick()` 每次 clone 整份 tracker entity array。 | 量 entity 數與 clone bytes；比較快照必要性及鎖/版本化替代方案，需避免 worker 遍歷時主執行緒改動資料。 |
| 26 | P1 | 同方法依 slice 數建立 `EntitySlice[]`、`Future[]`、`TrackerTask` 與 `FutureTask`。 | 量每 tick allocation、worker 數及每 slice 工作量；以可重用 task/buffer 或批次大小做 JMH，保留錯誤傳播與完成順序。 |
| 27 | P2 | 每個 `TrackerTask.call()` 新建一個 `TrackerCtx`，其中含 map 和多個 list。 | 量 slice/task 數與每個 context 的實際使用量；可以評估 worker-local context 重用，但 reset 必須清除所有引用且不能跨 task 洩漏封包。 |
| 28 | P2 | `TrackerCtx#send()` 首次遇到 connection 時建立一個有 16 格 backing array 的 packet list。 | 量每批 connection 數、平均 packet 數與閒置容量；按觀察分布調初始大小，避免小批次浪費或大批次頻繁擴容。 |
| 29 | P2 | `collectStartSeenByPlayer()` / `collectStopSeenByPlayer()` 會建立記錄物件和每組玩家 list。 | profile tracking churn 及每 entity 多玩家分布；考慮合併相鄰重複記錄或池化，需保留每一玩家順序及 event 呼叫時機。 |
| 30 | P2 | `TrackerCtx#handleStartTrack()` 每位開始追蹤的玩家建立 pairing packet list/Bundle，註冊 listener 時另建 event。 | 量新追蹤 churn 及每個 bundle 的封包數；封包內容與事件是必要行為，不可僅為少配置而合併不同玩家資料。 |
| 31 | P2 | `TrackerCtx#handleItemFrame()` 對每個追蹤中的玩家執行 `tickCarriedBy()` 並查詢 update packet。 | 量 item frame/map 數、viewer 數及產生封包比例；先確認更新是否重複，不能略過玩家 cursor/map 狀態更新。 |
| 32 | P2 | `TrackerCtx#handleSyncAttribute()` 為 dirty attributes 建立 snapshots/list/packet。 | 量 dirty entity 比率、同步 attribute 數與配置量；只在 profiler 指出封包組裝顯著時調整，保留 dirty 清除與 scaled health 行為。 |
| 33 | P2 | `TrackerCtx#flush()` 對每個 connection 走訪 packet list，並可能按 bundle 限制建立多個 bundle。 | 收集每 connection packet 數與 bundle 數；benchmark 不同封包批次，保留 protocol fix、bundle 上限與送出次序。 |
| 34 | P2 | `AsyncTracker#onEntitiesTickEnd()` 先逐個 `Future.isDone()`，完成後 `handle()` 再逐個 `get()`。 | 量 slice 數及每 tick polling 成本；如需 completion signal，驗證不會讓 main thread 等待或改變提交時機。 |
| 35 | P1 | `async/path/NodeEvaluatorCache.java` 的 take/return/remove 都是 class-wide `synchronized`，取用/產生 evaluator 共用鎖。 | 量不同 pathfinding worker 的鎖等待；若存在競爭，再比較依 feature 分鎖或 thread-local pool，不能重複租出同一 evaluator。 |
| 36 | P1 | `async/path/AsyncPath.java` 在背景執行與同步 fallback 都 `synchronized(finder)`。 | 量同一 finder 的排隊/鎖等待比例；確認 finder 狀態是否必須序列化，避免未經證明就移除同步造成資料競爭。 |
| 37 | P2 | `AsyncPathProcessor` 使用有界 `LinkedBlockingQueue`；工作提交/取出涉及 queue node 和同步操作。 | 在常態與高排隊壓力下比對不同有界佇列的 throughput/latency/配置；需保留容量、FIFO、拒絕策略語義。 |
| 38 | P1 | `AsyncPathProcessor` 的 `FLUSH_ALL` 拒絕策略建立 `ArrayList`、drain queue 並在拒絕執行緒同步跑 pending tasks。 | 現有 rejection counters 可用來看觸發率；量 queue depth 與 fallback latency。若很少發生，保持策略；改動需維持拒絕後不丟任務。 |
| 39 | P2 | `async/FixedThreadExecutor.java#Worker` 無工作時 `yield()`、檢查 queue 再 park。 | 量 idle CPU、喚醒率與任務延遲；比較 park/backoff 策略，需測試避免丟失喚醒及 shutdown 卡住。 |
| 40 | P2 | `util/queue/MpmcQueue.java` 的 send/recv 使用 CAS 重試與 spin/yield。 | 以實際 producer/consumer 數及 queue 滿載率做對照 benchmark；檢查 tail latency 和 CPU，而非只看吞吐。 |
| 41 | P2 | `world/block/OptimizedPoweredRails.java#powerLane()` 每次 power transition 建立 map 和 `int[2]`；搜尋路徑遞迴建立 immutable `BlockPos`。 | 建立長 rail/頻繁切換 workload 量配置及 neighbor-update 時間；地圖 key 不可直接換成被重用的 mutable position。 |
| 42 | P3 | `OptimizedPoweredRails#updateRails()` 對每段 rail 逐一發多次 neighbor/shape update，並建立位置物件。 | 記錄每次 transition 的 update 次數及成本；只有確認引擎可安全合併時才調整，更新順序可能影響 block shape/redstone 行為。 |
| 43 | P3 | `util/cache/IterateOutwardsCache#getOrCompute()` miss 時生成並 trim 完整 Manhattan position list；超容量時隨機掃描/移除 key。 | 先以全 repo call-site/profile 確認是否實際使用，再量 miss 與 eviction 成本；若沒有實際呼叫，不列為優化目標。 |
| 44 | P3 | `util/cache/CachedOrNewBitsGetter` 每次命中/失敗都更新 process-wide `LongAdder` 診斷計數；目前檢視的 Java sources 未找到 getter/release 的呼叫點。 | 先確認 generated/upstream call-sites 是否使用此 pool；若有，再用多執行緒 worldgen workload 比較 counters 成本，確認診斷用途後才調整。 |

## 已有基準：自然生成 BFS 合併

證據：`benchmarks/results/nature-spawn-bfs-jmh.json`，JMH 1.37、JDK 25.0.4、3 forks、5 次 1 秒 warmup、8 次 1 秒 measurement、GC profiler。

| Players | Layout | 逐 radius (ns/op) | 合併 (ns/op) | 合併差異 |
|---:|:---|---:|---:|---:|
| 10 | unique | 10,780.5 | 5,793.9 | -46.3% |
| 10 | same-center | 3,706.6 | 1,823.6 | -50.8% |
| 100 | unique | 93,940.8 | 79,483.8 | -15.4% |
| 100 | same-center | 3,603.4 | 1,580.6 | -56.1% |
| 100 | clustered | 26,420.8 | 27,902.7 | +5.6% |
| 500 | unique | 746,756.6 | 794,825.5 | +6.4% |
| 500 | same-center | 3,815.8 | 1,997.6 | -47.6% |
| 500 | clustered | 291,086.1 | 312,099.6 | +7.2% |

同中心 workload 在 10–500 players 時，中心擴展由 9 次降為 1 次，offset 插入由 637 次降為 197 次；無跨 radius 重複中心的高玩家數案例則出現回退。這些是合成輸入，誤差區間在部分組合偏大，不能推論伺服器 TPS/MSPT。

## 後續實驗：primitive map 聚合與走訪

較早的可重用 center-list 試驗也只降低配置，延遲結果混合：10 players 各分布快約 1.1–9.1%；100 players 的 unique/clustered 慢 35.8%/5.6%，same-center 快 12.1%；500 players 三種分布則慢 8.3–26.5%。因此同樣不採用。原始 JMH 輸出是一次性生成檔，已從版本控制移除；本文件保留關鍵數據。

測試將 `getOrDefault`/map iterator 改為 `putIfAbsent`/primitive `forEach`，用 JMH 比較 100 與 500 players 的三種中心分布（3 forks、3 次 1 秒 warmup、5 次 1 秒測量，JDK 25.0.4，含 GC profiler）。結果為 ns/op，括號是相對原 iterator 版本的變化；B/op 是配置量：

| Players | Layout | Iterator ns/op | Primitive ns/op | Primitive B/op |
|---:|:---|---:|---:|---:|
| 100 | unique | 67,992 | 55,225 (-18.8%) | 16.4 |
| 500 | unique | 560,741 | 617,339 (+10.1%) | 20.3 |
| 100 | same-center | 2,044 | 2,355 (+15.2%) | 0.0 |
| 500 | same-center | 2,222 | 2,438 (+9.7%) | 0.0 |
| 100 | clustered | 32,118 | 26,901 (-16.2%) | 10.9 |
| 500 | clustered | 331,375 | 304,364 (-8.2%) | 18.1 |

結果依負載而異，且測量誤差不小；高玩家數 unique 與兩組 same-center 都變慢。雖然多數場景的測得配置量較低，整體沒有一致延遲收益，因此**不保留 production 改動**。實驗基準保留供重跑；原始 JMH 輸出已移除，這些合成數據也不構成伺服器效能改善證據。

另測試由大 radius 往小 radius 掃描，並以 `LongOpenHashSet` 去重、首次遇到中心時立即擴展。雖然 B/op 降至 0.0–4.4，unique 100/500 分別慢 38.1%/10.1%，same-center 100/500 慢 10.6%/59.0%；clustered 100 幾乎相同、500 快 2.2%，但誤差範圍很大。這個方向也不保留為 production 改動；原始 JMH 輸出已移除。

## Bug 確認狀態

本次閱讀的程式路徑沒有找到以測試或可重現案例確認的功能 bug，所以不建立 bug 條目。以上候選皆是效能調查/基準方向，不代表現有行為錯誤。

## 本次實作：單一合資格玩家距離查詢

- `OptimizeEntityActivation.enabled` 啟用時，`EntityActivation` 在只有一位合資格玩家時略過 2D KD-tree 建置；啟用 Dynamic Activation of Brain 時也略過 3D KD-tree 建置。每個 entity 直接計算到該玩家的平方距離。
- `OptimizeDespawn.enabled` 啟用時，`DespawnMap` 在只有一位 `PLAYER_AFFECTS_SPAWNING` 玩家時略過 3D KD-tree 建置，mob 查詢使用同一距離上限。
- 單點計算重用 KD-tree 的 FMA/非 FMA 距離函式與 `Math.min` 上限語義；多人及零玩家仍使用原路徑。測試覆蓋 2D/3D 距離上限的下方、相等、上方與無限上限。
- 此改動只減少單玩家情況的建樹及樹遍歷工作；沒有 JFR、Spark 或代表性伺服器測量，因此不宣稱 TPS/MSPT 改善。

## 驗證限制與建議流程

- 先對目標版本與代表性世界跑 Spark/JFR，記錄 MSPT、CPU profile、allocation/GC、玩家/實體/區塊負載及設定；優先處理被 profile 證實的項目。
- 每項實作前建立基準與行為測試，至少涵蓋單玩家/多人、常見設定與邊界情況；比較吞吐、尾延遲、配置量及伺服器 tick 指標。
- 自然生成等價性 JUnit 測試目前仍未能在此環境執行：Leaf 編譯缺少由 Paper/Moonrise 上游來源產生的類別；先前 `applyAllPatches` 在 Paper checkout 階段失敗。
- 不在此文件中宣稱測試通過或正式伺服器效能已改善。任何後續 bug 條目需先附重現步驟及測試證據。
