# 26.2 R1-hotfix：散弹可用性探测事务泄漏修复与复测（2026-12-21）

## 触发与根因

2026-12-21 对 26.1.2 线的并行运行时审计发现，26.2 R1 的
`AmmoSourceRegistry.hasAmmo(ResourceHandler<ItemResource>, Player, ItemStack)`
在判断普通散弹（`IAmmo`）是否真实可提取时，把 `Transaction.openRoot()` 直接作为
`extract` 参数传入，从未关闭该根事务，也没有提交。

NeoForge 26.1/26.2 的官方事务实现把提取放进事务日志；探测后不关闭根事务会遗留
打开状态和暂存变更。在事务式库存替身中，这会使紧接的 `Transaction.openRoot()`
抛出已打开错误，并让查询路径留下暂扣状态。它不影响此前已跑过的 AKM 创造弹测试，
所以第一轮冒烟没有覆盖到；发现后已将 26.2 R1 Release 标记为撤回，不允许其继续
作为最新稳定版分发。

26.1.2、1.21.11 的目标源码也含同一行实现，将在各自版本按同样方式修复和验证。

## 修复

采用 Arena 独立热修补丁（来源分支 `arena/0b072820-tacz-renovated`，
提交 `b1a4898d`；其中 `loose-ammo-hotfix/changes.patch` 的 Git blob SHA-256 为
`956f89b7874a472e3083beeb56e0fff68014b237d60296112b4af184842a7f01`）。
`src/main/java/com/tacz/guns/api/item/ammo/AmmoSourceRegistry.java`：

```java
int extractable;
try (Transaction probe = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
    extractable = itemHandler.extract(i, itemHandler.getResource(i), 1, probe);
}
if (extractable > 0) {
    return true;
}
```

- 探测仍走真实的资源处理器与事务化 `extract`，因此只读/拒绝提取的槽仍返回 false；
- 不调用 `commit()`；try-with-resources 在正常结束或异常时都会 `close()`，回滚暂存
  扣减。`getCurrentOpenedTransaction()` 是 NeoForge 官方为“签名没有 transaction
  参数但需要加入当前事务链”提供的桥；无外层事务时 `open(null)` 开根事务，已有外层
  事务时嵌套子事务，不破坏外层之前的修改；
- 真正消费仍由 `consumeAmmo` 的单个根事务完成，成功后 `commit()`，没有改变结算语义。
- 有限弹药盒的整格替换不是通用 NeoForge 事务参与者；本热修只修普通散弹可用性探测，
  不宣称所有第三方 handler 或混合库存路径都能事务回滚。

## 回归夹具

新增 `tests/sister-transaction/probe/TransactionProbe.java` 与
`sisterTransactionTest` Gradle 任务：编译真实 `AmmoSourceRegistry` 和游戏/库存替身，
但运行时从目标 NeoForge 依赖加载真实的 `Transaction`、`TransactionContext` 与
`SnapshotJournal`，不是自证式的事务替身。覆盖：

- 普通可提取散弹：探测返回 true，库存仍为 3，生命周期 `NONE`，随后可打开新根事务；
- 只读槽：返回 false，库存不变，不泄漏事务；
- handler 在记录日志后抛异常：异常传播，库存回滚为 3，不泄漏事务；
- 外层事务先扣 1 后再嵌套查询：子查询不扣减、不关闭外层，外层提交后仍只扣自己的 1；
- 连续查询两次再 `consumeAmmo(..., 2)`：余量 1，事务生命周期归零，查询不吞弹也不
  阻塞后续扣弹。

本机实际输出：

```text
readonly=false explode=false result=true thrown=false count=3 lifecycle=NONE nextRoot=true
readonly=true explode=false result=false thrown=false count=3 lifecycle=NONE nextRoot=true
readonly=false explode=true result=false thrown=true count=3 lifecycle=NONE nextRoot=true
nested parent retained and committed its own mutation
repeated queries then debit: remaining=1
PASS: transaction read probe
```

另有 26.2 的 `sisterAmmoComponentTest`、`sisterAmmoProviderTest`、服务端动作替身、
draw 替身与 LuaJ 换弹测试在同一 `check` 中继续通过。

## 完整构建与真实 jar

- Temurin JDK 25.0.3、Windows 11、Gradle 9.2.1、NeoForge 26.2.0.64。
- `gradlew clean build --console=plain --stacktrace --no-daemon`：`BUILD SUCCESSFUL`，
  96 个 actionable tasks（67 executed、29 from cache）；全部 `check` JavaExec/JUnit
  门禁通过，配置缓存条目保存成功。
- 生产文件：`tacz-1.2.0+neoforge.26.2.R1-hotfix.jar`，68,082,238 字节。
- SHA-256：`c2601bbf6e9f24fc9db3b4f5092491b37c5cf832f4d2357b174e06c261a172e9`。
- 26.2 专用 jar 审计器检查 metadata、7 个 mixin 配置、60 个声明类、AT、默认包 4,185
  文件、LR 47 文件、7 个 notice 与 Jar-in-Jar 嵌入库；结果通过。

## 实机复测

环境同 R1：Windows 11、AMD Radeon RX 7800 XT、OpenGL 3.3 Core、NeoForge 26.2.0.64，
无可选 Mod。日志确认加载 `tacz-1.2.0+neoforge.26.2.R1-hotfix.jar`，客户端升级映射显示
`1.2.0+neoforge.26.2.R1 -> 1.2.0+neoforge.26.2.R1-hotfix`。

### 独立专服

候选 jar 置入专服 `mods/`，`Done (...)!` 正常，枪包统计
`guns=70 ammo=25 attachments=126 blocks=4 recipes=215`，正常 `stop`，退出码 0。
仅有无害 netty kqueue/epoll appender 噪声。证据：
[启停日志](evidence/262-1.2.0-r1-hotfix/dedicated-server-start-stop.log)。

### 单人：真实散弹 + 背包散装弹

此次专门覆盖触发缺口的路径，而不是只测创造模式 AKM：

- `/gamemode survival`、清空背包后给出 M870 与 **64 发散装 `tacz:12g`**；
- 切到 M870 后 HUD 为 `000/0064`，证明`hasAmmo` 探测成功且没有吞掉散装弹；
- 按 `R` 后 HUD 为 `006/0058`，背包余量从 64 降到 58，证明探测释放事务后真实的
  换弹提取/结算仍正常；枪模、HUD 与版本串 `26.2-1.2.0+neoforge.26.2.R1-hotfix` 正常；
- 客户端日志未见 `Gun script failed`、mixin 或 TACZ 运行时异常。
- 证据：
  [换弹前 HUD 000/0064](evidence/262-1.2.0-r1-hotfix/survival-m870-loose-ammo-before-reload.png) ·
  [换弹后 HUD 006/0058](evidence/262-1.2.0-r1-hotfix/survival-m870-loose-ammo-after-reload.png) ·
  [客户端日志](evidence/262-1.2.0-r1-hotfix/client-survival-shotgun.log)。

### 独立专服 + 客户端联机

`MPDev` 加入 25565 专服；`gamemode creative` 后给 AKM，HUD `000/9999`；按 `R` 后
`030/9999`，左键两次后 `028/9999`，客户端与专服均未见 TACZ 运行时异常。证据：
[联机换弹后](evidence/262-1.2.0-r1-hotfix/multiplayer-akm-after-reload.png) ·
[联机开火后](evidence/262-1.2.0-r1-hotfix/multiplayer-akm-after-fire.png) ·
[专服日志](evidence/262-1.2.0-r1-hotfix/dedicated-server-multiplayer.log)。

## 范围说明

热修为 R1 撤回后的替换版本，不改变 R1 已验证范围之外的项目；Iris/Vulkan、可选 Mod
全矩阵、完整 L0–L4、LR 内容包与旧存档迁移仍未在本轮展开。R1 的记录保留作历史失败
边界：它证明了为什么创造模式冒烟不足以代替事务/散装弹路径的专门回归。
