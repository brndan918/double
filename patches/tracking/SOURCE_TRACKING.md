# Double 26.2 — 來源、補丁與驗證追蹤

**狀態日期：** 2026-12-16
**候選版授權盤點：** 2026-12-16
**用途：** 記錄 feature patches、已核對的上游來源、有限範圍的驗證及未解風險。這不是法律意見、完整 SBOM 或相容性認證。

## 基線與建置識別

- Leaf baseline：`727618ad52de0c892e9fbea22e3107a4d1506d2d`
- Paper baseline：`e4d6dfd1597968e78a3d405dce73d1d1f14a4b81`
- Minecraft：26.2；Java：25
- feature patches 儲存於 `leaf-server/minecraft-patches/features/`、`leaf-server/paper-patches/features/` 及 `leaf-api/paper-patches/features/`。Paperweight 套用來源是生成產物，不是額外的 patch 來源。

## Patch 清冊與機械稽核

| Patch series | 數量 | 機械稽核結果 |
| --- | ---: | --- |
| Minecraft | 345 | 編號連續；mail/hunk 結構有效；修改／重新命名／刪除目標與套用樹相符 |
| Paper server | 84 | 同上 |
| Paper API | 23 | 同上 |
| **總計** | **452** | 結構檢查通過；來源與授權未完成清權 |

2026-12-16 對候選 repo 執行 `scripts/audit-patch-series.py`：三組 patch 均無編號缺漏、結構錯誤或找不到的套用目標。另以 SHA-256 與 Leaf 基線 `727618ad52de0c892e9fbea22e3107a4d1506d2d` 的 452 個 patch 檔比對：415 個 byte-identical、8 個不同、29 個在 Leaf patch series 中不存在。

逐項分類如下：
- **415 個完全相同**：沿用 Leaf patch series；Leaf 的授權說明是 patch 預設 MIT，除非 patch header 另有標示。另對已識別的第三方來源及 license 例外列於下表。
- **8 個不同**：`0166`、`0222`、`0300`、`0327`、Paper/API `0002-Rebrand`、Paper `0008-Leaf-JUnit-test-suite`、Paper `0065-Optimize-block-entities-count`。其中 `0166`／`0327` 標 MIT，`0222` 標 Pufferfish GPL-3.0-only，`0300` 標 Lithium LGPL-3.0-only，兩個 rebrand patch 標 Gale GPL-3.0-only；`0008`／`0065` 沿用 Leaf patch，未在 header 另標 license。
- **29 個 Leaf series 沒有的 patch**：Minecraft `0333`–`0345` 共 13 個，以及 Paper server `0069`–`0084` 共 16 個；全部 header 都有 MIT 聲明。`0333` 另列 FerriteCore MIT 來源。

以上是對全數 452 個 patch 的檔案身分、header 授權聲明及差異範圍分類，不代表對 452 個 patch 的每個程式碼 hunk 都完成上游來源鑑定。已知的第三方來源疑點與證據邊界在下方逐項列出。

## 非活動 patch archive

`leaf-archived-patches/` 另有 224 個 tracked files：199 個舊 patch、25 個非 patch 檔；其中 192 個檔在 `removed/`，32 個在 `work/`。搜尋 build 設定、README 與文件未找到對該目錄的引用，故不屬於目前 452 個活動 patch series。Archive patch 的 header inventory 有 92 個未列 license、99 個未列來源、103 個至少缺其中一項。這些舊版本／未套用資料仍會隨 Git 發布；發布前應將 archive 從公開 snapshot 排除，或另做完整來源與授權審查，不能把活動 patch series 的結果套用到它們。

`scripts/audit-patch-series.py` 已對這些 series 執行結構與目標稽核。這只能證明補丁格式、順序及檔案目標檢查通過，不等於每項功能正確、來源授權無誤或 patch 重播涵蓋所有最新 source commits。

`scripts/patch-provenance-inventory.py` 以第一個 `diff --git` 之前的完整 mail header 做機械分類；候選版 452 個 patch 的結果為：

| Header 分類 | 數量 |
| --- | ---: |
| 同時標 license 與 upstream／非 license URL | 187 |
| 只標 license | 38 |
| 只標 upstream 或 URL | 30 |
| header 未標 license、upstream 或 URL | 197 |

其中 225 個 patch 有可辨識的 license 聲明：GPL-3.0-only 117、MIT 86、LGPL-3.0-only 20、MPL-2.0 1、Apache-2.0 1。新增的 Lithium LGPL 聲明來自 patch 0300；parser 也辨識出 patch 0146 中的完整 Apache-2.0 聲明。候選 repo 的 `licenses/` 包含 MIT、GPL、LGPL、Apache 與 MPL-2.0 文本。這些機械分類只反映 patch header，既不是完整來源清冊，也不是授權相容性判定。

與 pinned Leaf patch series 比較，415 個 patch 檔 byte-identical、8 個不同、29 個在該 series 中不存在；「不存在」不代表 Double 原創，差異也不代表有授權問題。0222 是不同檔之一，經比較其 patch body 與 Leaf 基線相同，差異只在後加的 GPL-3.0-only／Pufferfish 來源 metadata；Pufferfish 官方 `PATCH-LICENSE` 為 GPL-3.0。這項比對仍不能單獨判定衍生關係或授權相容性，尚未取得足以清權的來源確認或權利人確認。

**發布狀態：尚未完成逐項授權清權，不能宣稱已全數核准。** SparklyPaper README 明確建議建立自己的 Paper fork 並 cherry-pick patches，相關 patch 也有 GPL 標記，故不再單獨列為阻擋；發布時仍須保留 GPL／原作者 notices。RailOptimization 不是外部執行期依賴，但 `0219` patch 與 `OptimizedPoweredRails.java` 會隨伺服器建置；設定預設關閉，管理員仍可啟用。其 GPL-3.0-only 發行線與舊 FxMorin 程式碼相似，但 FxMorin pinned README 寫明未經許可不得合併，EasterGhost README 又稱現行版本已大幅重寫，因此後來版本的 GPL 標示不足以單獨清除 2024 年 FxMorin 程式碼的來源疑義。AntiXray SDK 也不是外部執行期依賴，且 repo 內沒有 `setAdapter` 呼叫；但 `0017` 加入 SDK API 類別、`0196` 加入可呼叫該 API 的 hook，且 API 類別會被打包進伺服器分發檔。Pinned SDK repo 沒有 license 檔、GitHub license metadata 或 POM license 欄位，README 的整合範例不是授權聲明。故「沒有外部依賴／預設未啟用」不等於程式碼未隨分發或已有再散布授權；仍需取得權利人確認或移除相關程式碼。根目錄 `LICENSE.md` 是多授權摘要，不是明確涵蓋整個 source tree 的單一授權文本；發布前需清楚說明 source、patch、生成伺服器各自適用的條款。Pufferfish、Lithium、MPL-2.0／Apache-2.0 等已標示來源仍需保留各自 notices，並逐段確認實際採用內容。這些是授權證據或條款範圍未完全確認，不是已證明侵權。

## 已核對的來源與採用決策

| 來源／範圍 | 已知改動 | 決策與缺少的證據 |
| --- | --- | --- |
| FerriteCore 26.1，MIT，`0cef1f2add1f1329aa6e690e8e292acd625c5c6d` | Empty component patch sharing 與 block-state face-support cache 設計 | Double 在 patch 0333 以 copy-on-write 共用空 map，並以 18-bit packed `long` 儲存固定 cache。FastMap 不疊加於 Paper/Moonrise 共用表；全域 shape intern map 未採用。結構大小有 JOL 證據，查詢速度／伺服器收益未證明。 |
| Lithium，LGPL-3.0，pinned `c42972b6e9d21c8ff45559df6b271802050a22e2` | 對 14 個有 `SYNC SOURCE` metadata 的 Leaf feature patch 做比較；13 組無 drift，0241 的 `EntityEquipmentMixin.clear()` hook 時點不同 | Leaf 保留清除前 invalidation，因為 `clear()` 會先把 slots 清空。`EntityEquipmentTrackingTest` 覆蓋 unsubscribe/resubscribe。Leaf 0328/0052 的嵌入來源 revision `01597fb879b7a6d17c2420ec4e25a98df3bc8e7b` 和 pin 的五個 tracked source files byte-identical；不是全 Lithium 子系統稽核。 |
| C2ME，repo MIT，但 `c2me-opts-accel-opencl` 為 All Rights Reserved | Leaf 0166、0171、0327 引用較舊 revision `8138acfb32daf5d1b264780b6436eb8ff958c1b9`；該 pinned revision 的 [LICENSE.md](https://github.com/RelativityMC/C2ME-fabric/blob/8138acfb32daf5d1b264780b6436eb8ff958c1b9/LICENSE.md) 明確將 OpenCL 子目錄排除於 MIT。C2ME pinned FlowSched submodule 是 `fae2126839607b68d4059e3933a492886fe8b8f5`，其 [LICENSE](https://github.com/RelativityMC/FlowSched/blob/fae2126839607b68d4059e3933a492886fe8b8f5/LICENSE) 為 MIT；0327 header 列出 `Assertions.java`，但 patch diff／applied source 未找到該檔或類別引用。 | 0166 是有容量上限的 thread-local BitSet pool，正常路徑會釋放。0327 DFC 修正了已找到的五項語意差異並保持 off by default。pinned C2ME 的 AquiferSampler 排序／插值差異未移植；完整 worldgen 等價仍未驗證。沒有採用 OpenCL 或第二套 chunk scheduler，也未找到實際複製 FlowSched 程式碼。 |
| Pufferfish／Leaf 非同步 mob-spawn 計數 | Pufferfish patch 0081 明列 GPL-3.0-only。Leaf patch 0222 修改 `ServerChunkCache` 的同一 mob-spawn 路徑並保留 Pufferfish 區段註記。候選版檔案 SHA-256 為 `7C6B0CAB4B0ED0886360142D0077BD505E278832090CF69A8E2F4A6F95BB0DF8`；與 pinned Leaf patch 的唯一差異是新加的 `Licensed under: GPL-3.0-only` 及 Pufferfish project URL header（Leaf 原檔 SHA-256 `F79C9A7AC0480BC6250E1535F3F99CF95ADF208AA1CB68E75D6D293A4D5B9E3D`）。這些新標頭是來源聲明，不等同於獨立證明衍生關係或授權相容。 | Double 將 Leaf async mob-spawning 預設改為 off；既有明確 `true` 設定仍保留。沒有完成 gameplay、plugin 或並發壓力驗收。0222 的上游衍生內容與授權需由逐段來源比對及合格審查確認；在釐清前不能視為已通過來源／授權 gate。 |
| Double patch 0333 | Empty component map sharing、packed face-support bitset | 測試覆蓋 copy-on-write、prototype、reset、cache 與所有 block-state face-support 結果；模型測到反覆 canonicalize 空 map 有約 120 B/op churn，改為只在 bulk/reset 邊界 canonicalize。這不是 live server allocation 或 TPS/MSPT 測量。 |

已對 452 個 patch 完成 patch-series 結構、header 聲明及與 pinned Leaf patch 檔的逐檔比對；沒有把 byte-identical 或 header 有 license 字樣誤當成完整的 hunk 級來源清權。需取得明確授權／確認的項目仍列在發布狀態及上表，尤其 RailOptimization 與 AntiXray SDK。

**Git history publish note:** 目前尚未公開的 6 個 commits 仍包含舊版追蹤文件中的本機開發環境細節。只修改目前檔案不會清除舊 commit；公開前應建立乾淨的初始／squash history，不要原樣推送目前歷史。

## 進一步來源核查（2026-12-16）

以下是依 patch mail header、差異內容及可查到的上游專案頁面補做的風險盤點。這些證據用於定位待辦，不構成法律結論或完整清權：

| Patch／來源 | 核查結果 | 尚缺證據／處置 |
| --- | --- | --- |
| Minecraft `0300-fixup-Leaves-Lithium-Sleeping-Block-Entity.patch` | Header 列出 Lithium commit `8b706c5c...` 及 13 個同步 commit；改動落在由 `0299` 帶入的 Lithium Sleeping Block Entity 功能。該 pinned commit 的 [LICENSE.md](https://github.com/CaffeineMC/lithium/blob/8b706c5c1bc27db217e548b6410ea23492fad896/LICENSE.md) 是 LGPL-3.0；現已在 patch header 明列 Lithium 與 LGPL-3.0。 | 仍需保留 notices，並確認它與 `0299` 所標 Leaves GPL-3.0-only 的混合來源及再散布義務。 |
| Minecraft `0299-Leaves-Lithium-Sleeping-Block-Entity.patch`、`0307-Replace-Lithium-tracker-list-with-array.patch` | `0299` 明列 Leaves GPL-3.0-only，同時列出多個 Lithium 檔案來源及「Powered by Lithium」。`0307` 在 pinned Leaf patch series 中原樣存在，改的是 tracker reference 的容器型別／使用方式，未發現複製 Lithium tracker 實作本身。Pinned [Leaf LICENSE.md](https://github.com/hayanesuru/Leaf/blob/727618ad52de0c892e9fbea22e3107a4d1506d2d/LICENSE.md) 說明 patch 預設 MIT，除非 header 另有聲明。 | 仍須審核 `0299` 帶入的 Lithium 實作及 LGPL notices；不能只依 Leaf 的 patch 預設規則覆蓋該明確標出的來源。 |
| SparklyPaper patches：Minecraft `0110`、`0111`、`0112`、`0174`、`0176`、`0177`、`0188`、`0189`；Paper server `0033`、`0046`、`0047` | 11 個候選 patch 全部存在於 pinned Leaf baseline，且 byte-identical。`0110` 與上游 [patch 0002](https://github.com/SparklyPower/SparklyPaper/blob/3a748f16e163feb4bc99ef8f717c943aceab284a/sparklypaper-server/minecraft-patches/features/0002-Skip-distanceToSqr-call-in-ServerEntity-sendChanges-.patch) 新增邏輯相同；`0189` 對應上游 per-world MSPT patch 0005；`0174`／`0046` 對應 block-entity patch 0004，且候選 header 明列 GPL-3.0-only；`0188`／`0047` 以 SparklyPaper PWT 為來源。其餘 patch 也對應 SparklyPaper README 列出的 MapItem、canSee、dirty stats/map 與平行 world ticking 功能。雖然 pinned repo 根目錄沒有獨立 LICENSE，[README](https://github.com/SparklyPower/SparklyPaper/blob/3a748f16e163feb4bc99ef8f717c943aceab284a/README.md) 明確建議建立自己的 Paper fork 並 cherry-pick 所需 patches。 | 這是公開的 reuse/cherry-pick 意圖證據；在 GPL-3.0-only 的 Paper/Leaf 衍生專案中使用時應保留 GPL 及 patch 作者 notices。此來源不再列為單獨授權阻擋，但不要把它標成 MIT-only。 |
| API／Minecraft `0017`、`0196` AntiXray SDK integration | 兩個 patch 均存在於 pinned Leaf baseline，且與候選版 byte-identical。`0017` 加入的兩個類別與 pinned SDK 原始碼有相同 API／方法內容；`0196` 在 block change 與 player left-click 路徑呼叫 adapter。Double 沒有 SDK 的 Gradle/Maven 依賴，也沒有 repo 內 `setAdapter` 呼叫；沒有 adapter 時 hook 不會呼叫外部實作。不過 API 類別仍被編譯並包含在 server 分發所帶的 Leaf API jar。SDK 的 [README integration examples](https://github.com/Imanity-Software/raytrace-antixray-spigot-sdk/blob/f51e089b451125f5d2df72fb9005ab6307de1eea/README.md) 說明整合方式，並將 Leaf 列為整合 fork；但 pinned SDK tree 沒有 license 檔、GitHub repo metadata 沒有識別 license，1.0.3 [POM](https://maven.imanity.dev/imanity-libraries/dev/imanity/antixray/antixray-sdk/1.0.3/antixray-sdk-1.0.3.pom) 也沒有 license metadata。 | README 的整合說明與 Leaf 列名是 intended-use／awareness 證據，但不是明確 license grant；「沒有外部依賴」及「沒有 repo 內 adapter 註冊」不會移除已打包的 API 程式碼。若要聲稱授權鏈完整，仍需向 SDK 權利人確認授權條款，或移除整合 patches。這不是已證明的禁止使用。 |
| Minecraft `0113-Polpot-Make-egg-and-snowball-can-knockback-player.patch` | `HaHaWTH/Polpot` URL 目前回應 404；相同檔案可在 pinned [Leaf patch series](https://github.com/hayanesuru/Leaf/blob/727618ad52de0c892e9fbea22e3107a4d1506d2d/leaf-server/minecraft-patches/features/0113-Polpot-Make-egg-and-snowball-can-knockback-player.patch) 找到，該 revision 的 [LICENSE.md](https://github.com/hayanesuru/Leaf/blob/727618ad52de0c892e9fbea22e3107a4d1506d2d/LICENSE.md) 將未另標的 patches 設為 MIT；候選 patch 與 pinned Leaf patch byte-identical。 | 這支持候選 Leaf patch 按 Leaf 政策採 MIT；但已無法從原 Polpot repo 驗證更早來源。線上未找到能證明 Leaf patch 內包含 Polpot 原始程式碼的資料，因此將其列為來源缺口而非已證實的未授權複製。 |
| Minecraft `0219-Rail-Optimization-optimized-PoweredRailBlock-logic.patch` 及 `OptimizedPoweredRails.java` | 此 patch 與 pinned Leaf baseline byte-identical，並非 Double 新增。Pinned Leaf [LICENSE](https://github.com/hayanesuru/Leaf/blob/727618ad52de0c892e9fbea22e3107a4d1506d2d/LICENSE.md) 確實規定 patches 預設 MIT，但也明定衍生自其他專案的 patches 保留原授權；本 patch header 明列 [FxMorin/RailOptimization](https://github.com/FxMorin/RailOptimization) 為 Original project，未明列 MIT 授權。設定模組的 `enabled` 初值為 `false`，但 patch 會在啟用時進入自訂 rail 更新邏輯，且類別會編譯進 server build；這不是外部模組依賴。FxMorin pinned [README](https://github.com/FxMorin/RailOptimization/blob/52ca530bfbf7d0d06f421006b161e47f17007a4b/README.md) 明確寫著不允許其他專案未經許可合併，該 pinned repo 也沒有 license metadata。對照發現 [EasterGhost 初始版 RailLogic.java](https://github.com/EasterGhost/RailOptimization/blob/eeddd14f524de1199f8507e28ea270284645b8a5/src/main/java/RailOptimization/RailLogic.java) 與 FxMorin `RailLogic.java` 的演算法／方法結構幾乎相同；該 revision 有 GPLv3 `LICENSE`。目前 [Modrinth listing](https://api.modrinth.com/v2/project/QSvN5pBU) 宣告 GPL-3.0-only，且現行 README 說該發行線起自 FxMorin fork、目前實作已大幅重寫。 | Leaf 的 MIT 預設是相關證據，但其 derived-patches 例外與 `0219` 的來源標註使它不足以證明這段 FxMorin 程式碼獲 MIT 授權。EasterGhost 的 GPL-3.0-only 也僅涵蓋其授權者有權授權的內容；其 README 承認初始來源為 FxMorin，不能解決 FxMorin 明示的 permission 要求。需取得 FxMorin／相關權利人對這段歷史程式碼的授權確認，或移除該實作，才可清除此項不確定性。 |
| Minecraft `0083-Fix-Pufferfish-and-Purpur-patches.patch`、Paper server `0068-Fix-Pufferfish-and-Purpur-patches.patch` | Patch 直接改動含 Pufferfish／Purpur 標記的程式，但 mail header 未提供來源與 license。[Pufferfish PATCH-LICENSE](https://github.com/pufferfish-gg/Pufferfish/blob/b98b265dae06fd59805c8811ea14f92b078e07a1/PATCH-LICENSE) 是 GPL-3.0；[Purpur LICENSE](https://github.com/PurpurMC/Purpur/blob/aa527e902dc11a5ff6f35d255f43babd6ee7d453/LICENSE) 是 MIT。 | 需按各 diff hunk 追到上游來源並保留 notices；以其中任一上游 repo 的整體 license 直接替整個混合 patch 定性並不充分。 |
| Minecraft `0239`、`0292`、`0324` Paper issue／PR references | `0239` 引用 Paper PR #11840（目前 open，且候選 patch 僅加一個取消時不生火的 guard）；`0324` 引用 PR #13376（open，候選實作與 PR 的 range clamp 方式不同）。`0292` 引用已合併的 [Paper PR #13455](https://github.com/PaperMC/Paper/pull/13455)，但候選 patch 明寫改用 `EvictingRingList` 重寫，不是把 PR 的 `ArrayListDeque` diff 原樣複製。Pinned [Paper LICENSE.md](https://github.com/PaperMC/Paper/blob/e4d6dfd1597968e78a3d405dce73d1d1f14a4b81/LICENSE.md) 說明未列名貢獻者採 GPL。 | 這些 issue／PR URL 本身不是 license；線上 diff 比較未發現 `0239`／`0324` 直接複製 PR 程式碼。`0292` 應維持 GPL 相容的發佈與 notices，並保留其對 Paper PR 的來源記錄。 |
| Minecraft `0146-Use-caffeine-cache-for-kickPermission-instead-of-usi.patch` | Header 有 Caffeine、Apache-2.0 完整聲明及 license 文本；這是先前 inventory parser 遺漏的格式。本次 parser 已納入統計。 | 確認發佈包保留 Apache-2.0 notice；本 patch 表面上是引用 Caffeine API 替換 cache 實作，並非將 Caffeine library source vendoring 進 repo。 |

目前可確認的公共 repo license 頁面還包括 Purpur MIT、Pufferfish GPL-3.0、Lithium LGPL-3.0；上游 repo license 只協助判斷其明確受授權的內容，不能證明候選 patch 一定取自該 repo／revision，也不能替代 hunk-level provenance 與 notice 核對。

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

1. 452 個 patches 的逐項來源 revision、衍生內容、license、依賴 notices 與 SPDX/SBOM 審查；優先釐清 0219（RailOptimization）、0017／0196（AntiXray SDK）、0110 等 SparklyPaper patches、0222（Pufferfish）、0299／0300／0307（Leaves／Lithium）、Polpot 與 0083／0068 的來源與授權。
2. 代表性 Paper plugins、Paper 26.2 disposable world 的啟動／存檔／停止／重啟／回復。
3. 固定 seed/datapacks worldgen NBT 比較及 gameplay、concurrency、shutdown stress。
4. Paper/Leaf/Double 同機同世界 workload 的 JFR、heap、GC、TPS/MSPT、chunk 與 save latency 對照。
5. 完整 fallback/config 開關驗收和 release candidate 操作演練。

未取得世界副本、plugins 與正式負載資料；不要把缺少的驗收寫成已通過。
