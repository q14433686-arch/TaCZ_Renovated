**环境：Minecraft 26.3 · NeoForge 26.3.0.51-beta（beta 通道钉选）· Java 25 · 无必装前置 · 具体支持范围以当前发布文件的兼容性标签为准**

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 问题请报本仓库 Issues，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.26.3.R1`
- **发布 tag**：`26.3的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.26.3.R1.jar`（由本 tag 在 GitHub Actions 用 Java 25 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/26.3>（GPL-3.0-only；默认枪包 CC BY-NC-ND 4.0；LRTactical 原作美术/音频 All Rights Reserved）
- **姊妹项目（Fabric 26.3）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>

### 这是什么

TaCZ（Timeless & Classics Guns: Zero）面向 Minecraft **26.3 / NeoForge** 的非官方移植。
本版 `1.2.0` 以 NeoForge 26.3 R1-hotfix3 源码为基础，同步姊妹 Fabric 26.3 的 1.2.0
游戏功能与默认枪包，同时保留本线自己的 NeoForge 注册、事件、配置、渲染与网络入口。
**这不是 1.21.11 线**：两线的 Java、NeoForge、渲染管线与验证状态不同，请按版本表选包。

### 本次更新（相对 26.2 R3-hotfix / 26.3 1.1.8 线）

| 方面 | 本次改动 |
|---|---|
| **1.2.0 内容基线** | 同步姊妹线 `820a1065` 的 1.2.0 游戏功能与默认枪包（4,176 文件：4,172 与姊妹快照相同，4 个换弹 Lua 经本线修改）；内置 OEM 虚拟配件、附件变体与槽位适配器、工作台/展示柜、弹药库与可扩展弹药来源、快速卸弹、枪包转换与版本谓词、overlay 支持、输入与粒子/模型/瞄具功能。 |
| **准星与视觉** | HUD3 准星、四段弧、独立描边/外线、CS2 / CS:GO / 无畏契约准星码近似转换，保留 HUD1/HUD2 读取与 NeoForge GUI 接口；修正主透明度为零时外线/描边被隐藏；本地视图/准星编辑器（暂停菜单进入，个人配置在 `config/tacz/view-profiles/`）。 |
| **瞄具 / 热成像 / Iris** | 保留 26.3 NeoForge 自己的 **PIP 多 pass** 瞄具与 slope-space scope hull，选择性跟进姊妹 `1e7d2fa5` 的 17 个展示柜玻璃模型半透明声明；适配 Iris 1.12 WorldShader 掩码桥、按 pass 选择 HAND phase、已知材质提前登记与失败退避；新增热像深度补偿开关（**默认开启**，可在配置中关闭；经典与 PIP 共用）。 |
| **LRTactical 26.3 R2** | 近战连击/缓冲/闪光盾/燃烧效果/声音/震屏/粒子及输入适配、LR 网络版本改为 `lr2`、`Flash Shield` 接入；导入原作资源（`src/lrtactical_assets/resources/` 273 个记录文件 + 6 项主资源覆盖、3 项 JSON 合并）并保留 `LRTactical-Assets.NOTICE.md` / `LRTACTICAL_ASSETS.tsv`；**移除 9 个内置 LR 测试物品**（见升级警告）。 |
| **枪包与资源加载** | 枪包枚举遇到非法资源路径/namespace 时告警并跳过，不再中断旧配方等数据包加载；转换枪包时保守拒绝无法迁移的 Fabric 根条件；保留旧 NeoForge 枪包同步通道 NBT key，大包与 1.2 格式走协商后的分块通道；修正 mesh 资源重载纹理缓存清理，恢复可选 Controllable `0.26.2+26.3` 源码桥；配方查看器加入 JEI 生命周期桥 + REI 定向刷新；枪包战利品注入接入 NeoForge global loot modifier。 |
| **联网 / 存档兼容** | 为第三方 `saveToFile()` 同步键接入 NeoForge 实体 attachment，修正待同步标记、玩家 Clone 共用、发送队列、class/data ID 映射与握手线程安全；客户端实体/弹药快照处理校验来源连接。**这是尽力兼容，不是完整跨加载器存档迁移，升级前必须备份。** |
| **构建 / 测试基础设施** | 移除 26.3 禁用的 `additionalRuntimeClasspath` 并按 NeoForge 26.3 API 修正接线；进度触发器移到 NeoForge 注册事件；Molang 生成类移到保留包；修复旧 CI 日志管道吞 Gradle 退出码并增加失败码测试；JUnit/隔离测试扩展。 |

### 2026-12-26 R1 重发布修订

同一版本号与 tag（`1.2.0+neoforge.26.3.R1` / `26.3的mod文件_1.2.0_R1`）在旧 Release 与 tag 下架后重新构建发布，源码包含：

- **热像深度补偿默认开启**：`ScopeThermalExperimentalDepthCompensation` 在 `RenderConfig`、Cloth 配置界面与三语文案中改为默认 `true`，解决光影下热成像实体漏标（鸡、史莱姆等）与白色片状闪烁；仍可在 `config/tacz-client.toml` 或 Cloth「渲染」页手动关闭。
  - 注意：若旧测试版配置已写入 `ScopeThermalExperimentalDepthCompensation = false`，改默认值不会覆盖已有配置文件，请手动改为 `true` 或删除该行重建。
- **剪枝植物受光叠加修复**：枪口火光/爆炸面光源照到草、树苗、花等非实心 `RenderShape.MODEL` 方块时，叠加受光模型按 `BlockState#getOffset(pos)` 对齐随机偏移；拆出 `surfaceModel` 背面剔除材质消除 cross 模型正反双曝光（按 26.3 的 `OitPipelineSet` API 适配）。
- **工作台配方修复**：`lrtactical:advancement/recipes/smith_table.json` 的触发字段由 `recipes` 修正为 `recipe`。

### 本线与姊妹 Fabric 26.3、1.21.11 线的差异（发布口径）

- **加载器与 Java**：本线是 **NeoForge 26.3（当前仅 beta，钉选 `26.3.0.51-beta`）+ Java 25**，无硬依赖，不需要 Fabric API / Forge Config API Port；1.21.11 线则是 **Java 21 + NeoForge 21.11.x**。
- **渲染管线**：本线保留 26.3 NeoForge 的 PIP 多 pass 渲染、第一人称 camera-basis 补偿默认与 0–3 模式对照、slope-space scope hull；**不是** 1.21.11 线的 depth-aperture 单次世界渲染，也不套用 1.21.11 线的 Iris 1.10.7/1.10.8 白名单修复。
- **Iris 1.12 适配是候选级**：隔离测试通过不等于 NeoForge + Iris 1.12 实机开镜/开火/粒子/重载不崩溃；热像深度补偿默认开启（可手动关闭）且仅做合成/静态测试，可能让遮挡物后的热源透出，**本版不宣称热成像光影问题已修复**。
- **PIP 时序边界**：PIP 先消费节点、粒子/烟雾晚期读取等时序问题仍在；烟雾/枪口世界粒子在快速甩枪时的观感未在 26.3 实机验收。
- **枪包谓词**：与姊妹线同口径使用 Maven 风格版本约束；`1.2.0` 是 SemVer 核心，`>=1.1.8` / `>=1.2.0` 正常通过，**只写死 `[1.1.8]` 的精确约束不再匹配**；不支持的谓词语法按告警跳过；转换报告 `complete=true` 不保证无法扫描的数据条件安全。
- **HUD3 配置**：旧版不认识 HUD3，回退旧版前请备份 `config/tacz/view-profiles/` 与个人配置。
- **LR 许可**：原作资源随 jar 附带但美术/音频为 **All Rights Reserved**，基于原作者非正式意见、不是正式授权；禁止单独提取、转发、售卖或放在付费下载后；如有作者异议按 [NOTICE](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.3/LICENSES/LRTactical-Assets.NOTICE.md) 撤回。

### ⚠️ 升级前必读：移除 9 个 LR 测试物品

1.2.0 移除了 9 个内置 LRTactical 测试物品的索引、工作台配方、创造栏后备项及中英名称；
正式 LR 内容和第三方数据包加载逻辑不变。**已有旧测试物品不会自动转换**：若没有其他数据包提供相同索引，
它们无法按原测试定义解析，名称、外观和功能可能退化或失效。**升级前请备份世界，并在旧版本中把这些测试物品换成正式装备。**

### 验证范围（如实分级）

**已通过（历史/隔离/CI 证据）**
- `a7eeefb0`（本次发版源码点）的 GitHub Actions：`build` #715、`compile-check` #709、`consistency` #1012 全绿（Java 25 完整构建 + L0 静态检查）；
- 2026-12-03 同步候选的隔离/替身测试：LR 安装/撤回资源各 637 项通过 + 5 项既有 XFAIL（撤回版另 1 项跳过）；
  后续 Iris 1.12 跟进候选隔离测试 **270 项通过 + 5 项已知合成 XFAIL**；
- `1cdf554` 历史完整构建 + 正式 JUnit 116/116 通过（**仅历史记录，不覆盖后续修改**）；
- 更早 26.3 的方块守卫静态测试、配置/资源 schema 检查等随仓库 CI 运行。

**本轮未验证 / 不宣称**
- **游戏内、GPU、Vulkan/OpenGL、Iris 1.12 实机、开镜/开火/粒子/重载**：本轮发版未执行；
- **可选 Mod**（Cloth Config/PAL/Controllable/SSR/JEI/REI/Iris/Carry On 等）：仅有历史编译或替身测试，未做完整运行期矩阵；
- **专服、多客户端、真实存档迁移、奖励箱/数据包重载**：未在本轮实测；
- 默认枪包许可标注与 4 个换弹 Lua 的脚本分发授权仍需人工核验；
- 1.21.11 线本轮完成的专服 9 项与 Iris 1.10.8 实机回归**不适用于 26.3 线**。

### 已知限制与运行提示

- NeoForge 26.3 尚处 beta，升级 NeoForge 版本可能触发 FML 破坏性变更；本线钉选 `26.3.0.51-beta`。
- 历史 Vulkan 启动 workaround：实例 `config/fml.toml` 中设 `earlyWindowControl=false`；当前 GPU 兼容性未实测。
- 第三方 `saveToFile()` 同步键若未注册/未知，升级后可能丢失；升级前备份存档，且不要用本版作为跨 Fabric/NeoForge 存档迁移工具。
- 转换旧枪包后请人工检查未知数据与根条件告警，不要只看 `complete=true`。
- 完整变更与逐项验证边界见 [CHANGELOG.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.3/CHANGELOG.md)、
  [docs/PORTING_STATUS.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.3/docs/PORTING_STATUS.md)、
  [PITFALLS_26_3_20261225.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/26.3/docs/records/PITFALLS_26_3_20261225.md)。

### 安装

1. 安装 Minecraft 26.3、NeoForge `26.3.0.51-beta` 与 Java 25；
2. 将本 Release 的 `tacz-1.2.0+neoforge.26.3.R1.jar` 放入 `.minecraft/mods/`（无必装前置；先删除旧版 jar）；
3. **升级前备份世界、`config/tacz*` 与 `.minecraft/tacz/`**；旧测试物品按上文换成正式装备；
4. 第三方枪包放入 `.minecraft/tacz/`（双端安装），服务端 `/tacz reload`，客户端 F3+T 重载；
5. 反馈到 [本仓库 Issues](https://github.com/q14433686-arch/TaCZ_Renovated/issues)，附完整 `latest.log`、MC/NeoForge/Mod 版本、可选 Mod/光影/枪包列表与复现步骤。

本项目按「原样」提供，不附带任何明示或暗示担保；GPL-3.0 源码随本仓库公开发布。
生产环境请先在隔离测试客户端验证本版；若遇到问题可回退 26.3 1.1.8 R1-hotfix3 或等待后续修复版。