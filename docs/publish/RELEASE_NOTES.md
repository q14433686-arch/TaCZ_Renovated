**环境：Minecraft 1.21.11 · NeoForge 21.11.x（release，开发基线 21.11.45，实机 21.11.48）· JDK 21 · 无必装前置 · 具体支持范围以当前发布文件的兼容性标签为准**

> **Unofficial NeoForge port of TaCZ (Timeless & Classics Guns: Zero). Not an
> official TaCZ release; not reviewed or endorsed by the TACZ Dev Team. GPL-3.0.**
>
> **非官方社区移植，不是 TaCZ 官方发布，也未获 TACZ Dev Team 审核或背书。
> 问题请报本仓库 Issues，不要打扰原作者（TaCZ / LRTactical / TML 作者）。**

- **版本**：`1.2.0+neoforge.1.21.11.R1`
- **发布 tag**：`1.21.11的mod文件_1.2.0_R1`
- **发布产物**：`tacz-1.2.0+neoforge.1.21.11.R1.jar`（由本 tag 在 GitHub Actions 重新构建、校验并附于本 Release；下方“资产世代记录”列出 commit 与 SHA-256）
- **源码**：<https://github.com/q14433686-arch/TaCZ_Renovated/tree/1.21.11>（GPL-3.0-only；默认枪包 CC BY-NC-ND 4.0；LRTactical 原作美术/音频 All Rights Reserved）
- **姊妹项目（Fabric）**：<https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial>
- **本线移植坑记录**：<https://github.com/q14433686-arch/TaCZ_Renovated/blob/1.21.11/docs/records/PITFALLS_1_21_11_20261225.md>

### 本次更新（2026-12-26 R1 重发布合并的渲染修正）

本版在 1.2.0 基线内容上合并了枪口/爆炸面光源照到草、花、树苗等剪枝植物时的叠加错位与双影修正（玩法、网络、配方、枪包格式与配置默认值与 1.2.0 初版完全一致）。同日旧 1.2.0 R1 / R2 Release 与 tag 已由维护者下架，统一以 R1 重新发布：

| 方面 | 1.2.0 R1 改动 |
|---|---|
| **植物受光位置对齐（随机偏移）** | 原版草、花、树苗等 `OffsetType` 模型会按方块坐标加一个确定性的随机位置偏移 `state.getOffset(pos)`，模型叠加若漏加这一步会导致受光副本相对原植物固定错开。本版在 `SurfaceProjection`（块中心增益、视线裁剪、quad 采样）与 `SurfaceLights.drawModel`（矩阵平移）统一使用同一个 `state.getOffset(pos)`，并用与区块渲染一致的 `state.getSeed(pos)` 随机序列生成模型部件，受光副本与原植物重合。 |
| **消除「前后调换的重合 / 双曝光」** | cross 植物模型的每个平面在 `BakedQuad` 中本来就包含正反两张 quad。双面（`withCull(false)`）的地形贴花管线 `surface(atlas)` 会让加色混合把镜像背面叠在正面上。本版拆出独立管线 `FlashMaterials.surfaceModel`（开启背面剔除 `withCull(true)`），植物模型改走该管线；普通墙面/地面贴花仍保持双面 `surface`。 |
| **1.21.11 管线适配说明** | 1.21.11 线没有 26.4 的 `OitMaterials`（未内置 Improved Transparency 三阶段），只需改 `FlashMaterials` 管线一处；瞄具仍是 1.21.11 的 depth-aperture 深度孔径实现，没有 26.x 的热成像深度补偿实验开关，未做任何瞄具默认值改动。 |

### 1.2.0 基线内容（继承自 R1，相对旧 1.1.8 R3 线）

| 方面 | 内容 |
|---|---|
| **内置配件 OEM** | 枪械可定义虚拟 OEM 配件（`defaults` / `builtin_attachments`）；改装界面直接出现「（内置）」/「内置原厂配件」选项，无需背包持有实体配件即可安装/卸载；服务端校验槽位、锁、类型、同名/同型冲突后写入 NBT，旧件回包或掉落。 |
| **附件变体 / 槽位适配器** | 接入 `attachment_variants`（replace / overlay，含 zoom、viewsFov、views、mount_offset）与 `slot_adapters`（按槽位替换可装附件集合并附带 mount_offset）；改装界面可选择变体与适配器，第一人称定位、开镜 FOV/倍率、模型与配件渲染随之生效。 |
| **挂板 / 展示柜** | 挂板与发光挂板支持染色 tint（按方块实体颜色着色）；准星指向挂板/展示柜时高亮对应槽位格（占用红 / 空位黄，潜行高亮全部已占用格）；**手持枪械对准挂板、枪柜时显示悬浮文本提示**（含锁定提示）；无光影展示柜玻璃透明度修复（注册 `ChunkSectionLayer.TRANSLUCENT`）。 |
| **准星与瞄具** | 新增 **HUD3 准星、四段弧、独立描边/外线、CS2 / CS:GO / 无畏契约准星码近似转换**，保留 HUD1/HUD2 读取与配置；接入 **热成像、火控与瞄具镜片特效（畸变、偏色滤镜、暗角、镜内放大）**；保留 1.21.11 的 depth-aperture 深度孔径瞄具（不把 26.x PIP 搬进来），`PictureInPictureRenderer` 仅用于工作台 GUI 预览。 |
| **枪口 / 粒子 / 光效** | 枪口火光、烟雾、抛壳；枪口与爆炸近场面光源照到墙面、地面、实体与草/树苗模型；曳光弹最远判定/消失距离与其他线对齐；Iris 白名单含 **1.10.8**（修复 Iris 1.10.8 开光影热成像与镜片特效失效）。 |
| **LRTactical 26.3 R2 全量对齐** | `flash_shield` 举盾/盾击/受击/破防、`Backstab` 背刺附魔、`BurnedEffect` 易燃与火焰伤害、铁砧异类合修拦截、LR 投掷物/近战/消耗品索引与配方、LR 工作台与三页创造栏、LR 网络包、LR 近战键与手持提示、PAL 手臂姿态支持；**原作资源包随 jar 打包**（274 个 LR 原作资源文件 + 主资源覆盖/语言音效合并/皮革配方适配）。 |
| **枪包与配方查看** | 默认枪包 70 枪 / 25 弹药 / 126 配件条目 + 5 项槽位适配器；新增枪包识别与旧布局 `.minecraft/tacz_backup/` → `/tacz convert` 转换链路；远程枪包同步后刷新 JEI/REI 配方缓存（集成服不触发）。 |
| **语言与提示** | 补齐新物品、挂板/枪柜、展示柜、成就、枪包信息与锁定提示等中英文本。 |

### 本线与姊妹 Fabric 线的差异（发布口径）

- **加载器与依赖**：本线是 **NeoForge 21.11.x**，不需要 Fabric API / Forge Config API Port；配置/网络/事件走 NeoForge 原生接口。
- **Java**：本线构建与运行基线是 **Java 21**（26.3 线才用 Java 25）。
- **瞄具渲染**：1.21.11 线是 **depth-aperture（深度孔径）单次世界渲染** + `GREATER_DEPTH_TEST`，没有 26.x 的 `ALWAYS_PASS` 与 PIP 瞄具二次渲染；Iris 下通过单独的 HAND shader / final composite 接线工作。
- **Iris 版本**：本线验证 **Iris 1.10.7 / 1.10.8**（1.10.8 + Complementary 实测）；其他版本走安全回退，不等同于已适配 Iris 1.12 / 26.x 新扩展。
- **枪包版本谓词**：本线 mod 版本 `1.2.0+neoforge.1.21.11.R1` 中 `1.2.0` 是 SemVer 核心；`>=1.1.8` / `>=1.2.0` 照常通过，**只写死 `[1.1.8]` 的精确约束不再匹配**。`~`/`^`/`*` 不支持，裸版本按精确匹配；`minecraft` 谓词只告警不阻止加载，非 minecraft 依赖不匹配仍拒绝。
- **行为差异（升级需知）**：`GunLodRenderDistance <= 0` 语义为「始终使用 LOD 模型」；充能中不再打开改装界面；`RefitKey` 无 `screen == null` 守卫。1.2.0 中 `tacz:modern_kinetic_gun` 的 `GunId` 与消耗品 `ConsumableId` 走 `minecraft:custom_data` 组件，`/give`、`/item replace` 需按组件语法调整。
- **本线渲染配置默认值**：`MuzzleSurfaceLight`、`LegacyMuzzleLight`、`ExplosionSurfaceLight` 默认开启，可在客户端配置中按需关闭。
- **LR 原作资源**：已随 jar 附带，但美术/音频是 **All Rights Reserved**、仅基于非正式意见随非官方移植附带，不是正式授权；禁止单独提取/转发/售卖；如作者异议会按 NOTICE 撤回。

### 验证范围（如实分级）

**2026-12-25 / 2026-12-26 构建与门禁已通过**
- 本地 JDK 21 `gradlew build` 全量构建与静态自检（弹孔朝向、姊妹配方同步、LR 资产账本等）通过；
- `check_release_consistency.sh --strict` 版本一致性门禁与全部 Markdown 相对链接核验通过；
- 由 GitHub Actions 在本 tag 上重新执行 `gradlew build` 与 L0 发布门禁（jar 内嵌 luaj/commons-math3、`neoforge.mods.toml` 版本一致、mixin 配置齐全、AT 存在）并上传 jar。

**专服与光影实机回归已通过（植物受光修正未改动相关代码路径）**
- 真实专用服务器 + 正版客户端 9 项常规回归：工作台 3×3 合成、AK-12 实弹射击、对牛造成伤害、闪光盾受击、炼乳食品、布洛芬药物、JEI 查询配方、新枪包识别、旧枪包 `/tacz convert` 转换；
- 单机 Iris 1.10.8 + Complementary：REAP-IR 热成像白热开镜、瞄具镜内放大/偏色/暗角；无光影展示柜玻璃透视；AK-12 连发火光/烟雾/弹壳。

**未在本轮重做 / 未测**
- 植物受光偏移与双影修正的逐像素亮暗采样：本次按 26.4 实机同因定位回移同源修复，1.21.11 实机观感请复核；如有残留请在 Issues 附截图；
- REI、Carry On、PAL、Punchy、FirstPerson Model 等可选 Mod 未在本轮重新逐项实机；面板服、代理端、混合服（Youer / Arclight）、Geyser 未测；
- 世界空间枪口烟雾/火星在快速甩枪时略有滞后属预期；第一人称局部火光逐帧贴枪口。

### 已知问题与边界

- 1.21.11 线没有 26.x 的 `minecraft:cauldron_can_remove_dye` 物品标签，挂板洗色改接原版皮革靴的炼药锅交互；
- 仅支持与 Fabric 版 TaCZ 二选一，不能混装；本 mod 无必装前置；
- LRTactical 已内置集成，不保证所有第三方 `lrtactical` 内容包/旧版配置直接兼容，请先备份世界与 `tacz/` 目录。

### 安装与升级

1. 安装 Minecraft 1.21.11 + NeoForge 21.11.x（Java 21）；
2. 删除旧版 TaCZ jar，将 `tacz-1.2.0+neoforge.1.21.11.R1.jar` 放入 `.minecraft/mods/`（不需要 Fabric API）；
3. **升级前请备份存档与 `.minecraft/tacz/`**；旧布局枪包会进入 `tacz_backup/`，进游戏后由 OP 执行 `/tacz convert`；
4. 反馈请到 <https://github.com/q14433686-arch/TaCZ_Renovated/issues> 并附 `logs/latest.log`、完整版本号、枪包/可选 Mod/光影列表与复现步骤。

本项目按「原样」提供，不附带任何明示或暗示担保；GPL-3.0 源码随本仓库公开发布。
