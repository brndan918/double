# Double 26.2：隔離測試、操作與回復

## 版本與驗證狀態

Double 是基於 Leaf 26.2 的開發中伺服器核心，不是正式發行版，也沒有官方下載／更新通道。基線是 Leaf `727618ad52de0c892e9fbea22e3107a4d1506d2d`、Paper `e4d6dfd1597968e78a3d405dce73d1d1f14a4b81`、Minecraft 26.2、Java 25。

目前開發包程式版本為 `db438efe`。server JAR 的 manifest brand 是 Double，版本 `26.2-DEV-db438ef`；Leafclip 可載入此 Double build。此版本的 compileJava、目標 LeafTestSuite（54 tests）及完整 `:leaf-server:test`（20,843 tests）均通過；完整測試有 0 failures、0 errors、19 skips。

已驗證 Leafclip 在隔離目錄載入 Double、輸出一次 startup diagnostics，接著因 `eula=false` 停止；沒有接受 EULA、載入 plugins 或開啟世界。這只是啟動至 EULA 門檻的 smoke test，不代表世界或外掛相容。

**不要將開發包用於唯一的正式世界或正式伺服器。測試前先取得完整備份並使用可丟棄副本。**

## 套件與啟動方式

在伺服器核心目錄執行以下命令，會建置可執行的單一伺服器 JAR：

```powershell
.\gradlew.bat :leaf-server:assemble
Get-FileHash .\leaf-server\build\libs\double-server-26.2.jar -Algorithm SHA256
```

使用 `double-server-26.2.jar` 啟動。它是 Leafclip runnable launcher 的單檔包裝；首次執行仍會下載執行所需 libraries、建立 `config\leaf-loader.yml`，並輸出 review 提示。確認設定後再執行。伺服器目錄不需要另外放置 `double-server-26.2.local-SNAPSHOT.jar` 或 Leafclip JAR。

首次下載可能需要時間及網路連線。若依賴下載中斷，保留日誌並在同一隔離目錄重新執行；不要從不明來源手動下載或替換 library。啟動前檢查 loader 設定，確認 `auto-update.enabled: false`。

伺服器要求閱讀並接受 Minecraft EULA 才能繼續。**EULA 是操作者本人需審閱及決定的事項；Agent 不會代替操作者將 `eula=true` 或接受條款。** 在未接受 EULA 時應維持 `eula=false`，不會載入或建立世界。

## 安全測試流程

1. 停止原伺服器，備份整個目錄：所有 worlds、`plugins\`、plugins 資料、Paper/Spigot/Bukkit/Leaf/Gale 設定、啟動腳本、JAR 與 JVM 參數。確認備份可讀。
2. 複製備份到新的隔離目錄。Double 不得與正式 Paper 共用可寫入的 world 或 plugin data。
3. 記錄 bundle SHA-256、server／Leafclip JAR SHA-256、程式 commit、Java 版本、作業系統、設定與 plugin 清單。
4. 只在操作者自行審閱並接受 EULA 後，才從 Leafclip 啟動隔離副本；保留完整 console/log。啟動成功不等於相容性認證。
5. 依序測試 plugin 載入、登入／登出、常用指令、玩家資料、inventory、事件、scheduler、chunk tickets、entity lifecycle、世界生成與 chunk 載入／卸載、存檔、正常停止、重啟及資料比對。
6. 對照 Paper 的原始備份副本；檢查 region、player data、DataVersion、datapacks、外掛資料及警告。記錄失敗案例，不要在唯一副本上「順便」測試。
7. 若發現未知資料格式、DataVersion 回退、region 警告、資料差異、deadlock 或外掛例外，停止測試，保留兩份目錄及日誌供調查。

## 設定檔與功能預設

Double 沒有新增 `double-global.yml` 或新的世界設定優先序。品牌變更不代表設定檔遷移。

- Paper、Spigot、Bukkit 維持各自原有設定檔名稱與語意。
- Leaf 相容設定仍由 `config\leaf-global.yml` 和 `config\leaf-world-defaults.yml` 管理；Gale 設定沿用其既有全域、world-defaults 和 world-level 檔案。
- `async.async-mob-spawning.enabled` 在 Double 預設為 `false`。舊設定中明確寫入 `true` 會保留；這是操作者選擇，不是安全性或相容性認證。
- Leaf DFC 使用既有設定鍵、啟動時讀取且預設關閉；尚未證明完整 worldgen 等價。
- 修改需重啟的設定後必須重啟隔離伺服器並保存前後設定，不要猜測未列出的 Double 開關。

## 即時診斷

OP 管理員可執行 `/leaf diagnostics`。它列出 async mob-spawning 和 DFC 的設定值，以及 BitSet pool 固定欄位累計計數。輸出不包含玩家或世界資料，不會每 tick 記錄。

設定值不表示功能在整個執行期間沒有 fallback；目前沒有 DFC 編譯成功／失敗計數。診斷不是 TPS/MSPT、記憶體、世界生成或相容性測量。

## 支援狀態與已知限制

| 項目 | 狀態 |
| --- | --- |
| Java 25、Double build identity、Leafclip 載入至 EULA 檢查 | 已 smoke-tested |
| compileJava、focused LeafTestSuite | 已通過；54 項、0 failures/errors/skips |
| 完整 `:leaf-server:test` | `db438efe`：20,843 項、0 failures/errors、19 skips |
| Paper plugin binary compatibility | 未驗證；沒有代表性 plugin matrix |
| Paper 世界載入、存檔、重啟、升級或回復 | 未驗證；沒有可用的 disposable world |
| 生產負載 TPS/MSPT、JFR、heap／GC 收益 | 未驗證；不宣稱效能提升 |
| 逐 patch 來源／授權及正式發布 | 未完成；Leaf patch 0222 修改先前由 GPL-3.0-only Pufferfish patch 0081 引入的程式路徑，授權／衍生關係須專門審查 |

## 回復至 Paper

1. 停止並確認 Double 程序完全退出。
2. 若 Double 曾開啟或寫入世界，不要只換回 Paper JAR。封存該測試目錄，從**未被 Double 開啟過**的備份還原 worlds、設定、外掛資料及原 Paper JAR。
3. 用與備份相符的 Paper 版本及原參數啟動還原副本，檢查日誌、玩家資料、區塊及外掛資料。
4. 不要將可能已遷移的測試世界直接複製回正式環境。保留故障目錄與日誌。

只有在 disposable copy 完成插件、世界往返、效能比較、回復演練、來源／授權審查及正式套件驗收後，才可重新評估發行。現階段只能稱為 Double 26.2 開發測試版本。
