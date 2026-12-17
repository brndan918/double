# 已實作的效能優化

本文記錄目前 Double 版本中已合併的效能相關改動，讓讀者分辨「已實作功能」與「待 profile 的研究方向」。它不把候選研究或合成微基準當成已證明的伺服器效能提升，也不涵蓋 Leaf、Paper 所有上游功能。

## 區塊與元件資料結構

- **壓縮 block-state face-support cache（Minecraft patch 0333）**：把固定 18 個方向的 boolean cache 改用 packed `long` 表示。隔離 JOL 測量的可達大小從 56 bytes 降至 24 bytes；這是 cache 表示法的大小，不是完整 Minecraft block-state 物件的大小，也沒有證明查詢變快。
- **重用空的 item-component patch map（0333）**：一般 `set`／`remove` 後保留可重用的 owned map，只在 bulk/reset 邊界共用空 map，避免後續 copy-on-write 反覆配置。模型基準約為每次 mutation cycle 0 B/op（每次 canonicalize 約 120 B/op）；此為模型結果，非完整遊戲物件的實測。
- **減少 goal-selector 擴容（patch 0249）**：新增 goal 前先檢查重複項目，避免重複 goal 觸發不必要的 backing-array 擴容。
- **有界 BitSet pooling（patch 0166）**：每個 thread 最多保留四個 BitSet；超過 65,536 bits 的需求不進 pool，歸還時清除內容，限制 thread-local 保留量。

## 實體查詢與生成工作

- **收斂實體查詢及重複掃描（patches 0337–0340）**：把目標篩選提早套用於 entity 查詢、避免重複掃描附近村民、對沒有 spawn candidates 的 chunk 重用 immutable 空結果，並以固定陣列處理 glider durability，取代 stream/list 路徑。
- **重用每世界計算緩衝區**：entity activation、despawn 與 natural-spawn 路徑重用 scratch buffers；KD-tree 建置重用 primitive-array stacks。相關 Leaf optimization 設定目前預設關閉，需由管理員明確啟用。
- **單一合資格玩家距離查詢**：對應實驗性 entity-activation／despawn 功能啟用，且只有一位合資格玩家時，跳過 KD-tree 建置與遍歷，使用相同 FMA 設定的單點平方距離計算；多人情況維持原 KD-tree 路徑。等價性測試覆蓋距離上限邊界；尚無代表性伺服器 profile 或 TPS/MSPT 效益數據。
- **限制 player-spawn 搜尋並行工作（patch 0341）**：同時最多保留八個候選工作在途，仍依原候選順序消費結果。這限制排隊工作數並改變排程，不代表已證明降低伺服器延遲。
- **略過確定不會改變方塊的 random-tick 路徑（patch 0343）**：只有在所有 chunk sections 都含 air 且 chunk 沒有 block entities 時才略過該路徑。
- **可選的遠距 mob-look 抑制（patch 0339）**：可避免 mob 對遠距目標取得或維持 look target；預設關閉。它不會凍結導航或身體移動，因此屬可選行為，不宣稱是通用效能增益。

## 其他已採用的資料配置減量

- **Bukkit inventory mutation snapshot（Paper server patch 0084）**：一次 add/remove 操作重用同一份 inventory contents snapshot，而不是重複建立；相關回歸測試覆蓋此行為。
- **自然生成 BFS 合併（Double commit `Optimize natural spawn BFS expansion`）**：同一 chunk center 若出現在多個 spawn-radius buckets，只按最大 radius 展開一次 BFS，減少重複 offset 與 set 插入。合成 JMH 的 same-center workload 在 10、100、500 players 分別快 50.8%、56.1%、47.6%；但高玩家數 unique workload 慢 6.4%，clustered workload 在 100／500 players 慢 5.6%／7.2%。這是特定合成輸入的結果，不代表整體 TPS/MSPT 提升。

## 效能宣稱與驗證界線

上述內容描述已合併的程式行為及局部資料配置目標。除列出的隔離 JOL/JMH 結果外，尚無代表性正式伺服器 workload 的對照 profile；不據此宣稱整體 TPS、MSPT、heap 或 GC 改善。未採用的 BFS 替代方案與其他待量測方向另見[效能研究紀錄](PERFORMANCE-RESEARCH-ZH.md)。
