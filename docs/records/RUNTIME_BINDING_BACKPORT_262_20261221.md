# 26.2 运行时绑定与可重入边界回迁及实机验收（2026-12-21）

> **后续状态**：本记录对应的 1.2.0 R1 发布后，同日的跨线运行时审计在
> `AmmoSourceRegistry.hasAmmo` 发现未关闭的事务探测；R1 已撤回，由
> [R1-hotfix 事务修复记录](AMMO_QUERY_TRANSACTION_HOTFIX_262_20261221.md) 取代。
> 下文保留为 R1 当时的构建/冒烟快照，也是“AKM 创造弹冒烟未覆盖散装弹事务路径”的
> 失败边界记录。

## 来源与固定基线

- NeoForge 26.2 基线：`a4236c01f3e0286ad3282b8b04d0942c2adecb57`。
- 对照 Fabric 26.2：`0fcc64e3749d9d9d9846c2d90e327cd865d23d69`。
- Arena 回迁提交：`3845f396c2afd7707a9b5f60ee4cb0082a8aa48e`
  （仓库分支 `arena/0b072820-tacz-renovated`）；实际合入的是该提交
  `backports/neoforge-26.2-1.2.0/changes.patch`，其 Git blob SHA-256 为
  `9873741f6ed16de87708e6dd9fcbc903596d87b965f5b96fd108a65f48e53d04`。
  该分支以 26.3 工作树保存回迁材料；本文件所在提交把同一补丁应用到固定的 26.2
  基线，不把 26.3 源码合入 26.2。
- 首个远程验证运行
  [50648520437](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50648520437)
  暴露了 `compileSisterDrawBindingTest` 的 `fileTree` 映射无法写入 Gradle 配置缓存；
  后续提交修正为 `includes` / `excludes` 映射。该失败记录保留，不计作通过。
- 修正版远程验证运行
  [50649026319](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/50649026319)：
  `success`，head SHA 为 `3845f396c2afd7707a9b5f60ee4cb0082a8aa48e`。

## 本批行为改动

1. **持枪身份绑定**：`ShooterDataHolder` 同时记录 draw 代次、实际 `ItemStack`
   引用和枪械 ID；`LivingEntityDrawGun` 在触发 `GunDrawEvent` 后复核代次、主手栈
   与 supplier 结果，回调重抽或换栈时不把旧动作绑定到新枪。
2. **脚本故障隔离与旧回调失效**：`GunScriptGuard` 只隔离 `LuaError`，记录失败后暂停
   当前 draw 的脚本直到下一次 draw；旧 draw 的周期任务、换弹、拉栓、射击、卸弹、
   近战和服务端 tick 在弹源/Lua/事件回调后均复核同一 draw 上下文。已经提交的扣弹
   不宣称事务回滚，已经加入世界的弹丸也不能撤回，但旧流程不会继续生成剩余弹丸或
   发送旧动作通知。
3. **结算边界**：零容量 `FUEL` 换弹不再扣燃料；满仓不扣；`tick_reload` 的越界状态
   枚举以 `LuaError` 拒绝；服务端闭膛供弹改为只在真实成功提取后报告已扣弹，保留旧
   `void` 重载的二进制兼容。
4. **暂停感知周期任务**：`CycleTaskHelper` 使用 `GunTime.nowMillis()`，
   以回调和调度快照处理递归增删，限制单 tick 的补跑次数，`clear()` 以代次阻止
   在途旧任务，服务端停止时清理。26.2 的射击网络时间戳与换弹时间戳仍保留原墙钟域，
   没有套用 26.3 的 epoch 语义。
5. **审计与许可清单**：补充 LuaJ、Mocha、SimpleBedrockModel、Fabric Loader 的许可
   文本/来源说明，加入 26.2 专用真实 jar 内容审计器及合成归档变异测试。

## 自动构建与静态验证

环境：Windows 11；Temurin JDK 25.0.3；Gradle 9.2.1；NeoForge 26.2.0.64；
Minecraft 26.2。

- `gradlew clean build --console=plain --stacktrace --no-daemon`：
  **BUILD SUCCESSFUL**，94 个 actionable tasks（70 executed、23 from cache、
  1 up-to-date），配置缓存条目成功保存。
- JUnit：实际报告 2 个套件、5 个用例，0 failures / 0 errors / 0 skipped；
  `verifyOemComponentTestResults` 确认三个指定 OEM 用例均执行。
- 本轮新增/扩展的 `sisterDrawBindingTest`、`sisterCycleTest`、`sisterGunTimeTest`、
  `sisterSchedulerClockIntegrationTest`、`sisterLuaAmmoTest` 及全部既有 JavaExec
  门禁均通过。
- 静态与变异检查：`check_release_consistency.sh --strict`、`verify_262_candidate_jar.py`、
  `test_262_candidate_jar.py`（8 项）、方块掉落、方块实体持久化、LR 占位资源、
  配方同步、`test_sister_block_sync.py`（5 项）、`test_sync_guards.py`（13 项）、
  `test_default_pack_refit_resources.py`（6 项）均通过。Windows 默认 GBK 下
  `verify_sister_recipe_sync.py` 的源码读取需 `PYTHONUTF8=1`（CI 的 UTF-8 Linux
  环境默认通过）；该环境差异不是产品代码失败。
- 远程构建的同时，本机在同一补丁重建的独立目录重新跑完完整构建并得到同一内容审计。

生产 jar：

- 文件：`tacz-1.2.0+neoforge.26.2.R1.jar`，68,082,072 字节。
- SHA-256：`9494bab1c9cd8ac718bef6bba1ae0ca1e5e2a6a99e36defb5ce03b847dc0cc18`。
- 审计结果：metadata 为 1.2.0+neoforge.26.2.R1 / Minecraft 26.2 /
  NeoForge >=26.2.0.64；7 个 mixin 配置、60 个声明类与 AT 在位；默认枪包
  4,185 个文件、LR 命名空间 47 个文件、7 个 notice 均与目标根一致；Jar-in-Jar
  中 LuaJ 与 Commons Math 的 metadata、module name 和哨兵类通过。

## 实机验证

环境：Windows 11；AMD Radeon RX 7800 XT，OpenGL 3.3 Core；Temurin 25；
NeoForge 26.2.0.64；离线开发账号 `Dev` / `MPDev`；测试实例仅安装本候选 jar，
无 Iris、Vulkan 参数或其它可选 Mod。截图均由游戏内 F2 保存，日志为本轮实际运行。

### 独立专服

- 生产候选 jar 放入 `mods/`，专用服务端完成 `Done (...)!`，枪包加载统计
  `guns=70 ammo=25 attachments=126 blocks=4 recipes=215`，执行 `stop` 正常退出，
  退出码 0。
- 日志仅有无害的 netty kqueue/epoll appender 噪声；未见枪包数据、注册、配方或
  mixin 异常。证据：[专用服启停日志](evidence/262-1.2.0-r1/dedicated-server-start-stop.log)。

### 单人 quickplay

- 使用既有 `smoke` 创造世界直接进入；客户端枪包同步统计
  `displays=70 guns=70 ammo=25 attachments=126 blocks=4 recipes=215`。
- 手持 AKM：初始 HUD `028/9999`；按 `R` 后 `031/9999`；左键两次后
  `029/9999`，模型、HUD 与版本串正常。
- 给出 Lua 脚本枪 M870 并切到该槽：HUD 切为 `000/9999`；按 `R` 后变为
  `004/9999`；切回 AKM 恢复 `029/9999`。未见 `Gun script failed`、mixin 或
  运行时异常；离线账号的 Realms/证书 401 为已知环境噪声。
- 证据：
  [AKM 换弹前](evidence/262-1.2.0-r1/singleplayer-akm-before-reload.png) ·
  [AKM 换弹后](evidence/262-1.2.0-r1/singleplayer-akm-after-reload.png) ·
  [AKM 开火后](evidence/262-1.2.0-r1/singleplayer-akm-after-fire.png) ·
  [M870 换弹后](evidence/262-1.2.0-r1/singleplayer-m870-after-reload.png)。

### 独立专服 + 客户端联机

- 专用服务端以离线模式监听 25565；客户端 `MPDev` 加入同一世界，服务端记录
  `MPDev joined the game`，客户端标题为
  `Minecraft NeoForge* 26.2 - Multiplayer (3rd-party Server)`。
- 给枪并切创造：AKM 初始 `000/9999`，按 `R` 后 `030/9999`，左键两次后
  `028/9999`；服务端与客户端均无 TACZ 运行异常。联机路径覆盖了服务端权威换弹、
  射击同步、HUD 状态与专服控制台日志。
- 证据：
  [联机换弹后](evidence/262-1.2.0-r1/multiplayer-akm-after-reload.png) ·
  [联机开火后](evidence/262-1.2.0-r1/multiplayer-akm-after-fire.png) ·
  [专服日志](evidence/262-1.2.0-r1/dedicated-server-multiplayer.log)。

## 本轮未覆盖的范围

上述证据证明 26.2 R1 生产候选可构建、可加载并在本次 OpenGL 单人/独立专服联飞机动中
符合预期；没有重跑 Iris、Vulkan、光影、可选 Mod 全矩阵、完整 L0–L4 专服流程、
LR 内容包专项、旧存档迁移矩阵或所有第三方扩展。静态与替身门禁、归档审计也不替代
这些项目。`COMPATIBILITY.md` 未实测的行保持原标记，不从本轮结果外推。
