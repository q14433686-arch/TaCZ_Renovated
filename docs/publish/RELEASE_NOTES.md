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

### 这是什么

TaCZ（Timeless & Classics Guns: Zero）面向 Minecraft 1.21.11 的 **NeoForge** 非官方移植。
本版 `1.2.0` 将游戏内容与玩法基线对齐姊妹 Fabric 线的 `1.2.0+fabric.1.21.11.R2`，
同时保留 1.21.11/NeoForge 自己的渲染与加载器实现；此前 1.1.8 时代的 R3 / R3-hotfix1~4 修复全部包含在内。

### 本次更新（相对 1.1.8 R3 线）

| 方面 | 本次改动 |
|---|---|
| **内置配件 OEM** | 枪械可定义虚拟 OEM 配件（`defaults` / `builtin_attachments`）；改装界面直接出现「（内置）」/「内置原厂配件」选项，无需背包持有实体配件即可安装/卸载；服务端校验槽位、锁、类型、同名/同型冲突后写入 NBT，旧件回包或掉落。 |
| **附件变体 / 槽位适配器** | 接入 `attachment_variants`（replace / overlay，含 zoom、viewsFov、views、mount_offset）与 `slot_adapters`（按槽位替换可装附件集合并附带 mount_offset）；改装界面可选择变体与适配器，第一人称定位、开镜 FOV/倍率、模型与配件渲染随之生效。 |
| **挂板 / 展示柜** | 挂板与发光挂板支持染色 tint（按方块实体颜色着色）；准星指向挂板/展示柜时高亮对应槽位格（占用红 / 空位黄，潜行高亮全部已占用格）；**手持枪械对准挂板、枪柜时显示悬浮文本提示**（含锁定提示）；展示柜关光影玻璃透明度修复。 |
| **准星与瞄具** | 新增 **HUD3 准星、四段弧、独立描边/外线、CS2 / CS:GO / 无畏契约准星码近似转换**，保留 HUD1/HUD2 读取与配置；修正主透明度为零时外线/描边被隐藏；接入 **热成像、火控与瞄具镜片特效（畸变、偏色滤镜、暗角、镜内放大）**；保留 1.21.11 的 depth-aperture 深度孔径瞄具（不把 26.x PIP 搬进来），`PictureInPictureRenderer` 仅用于工作台 GUI 预览。 |
| **枪口 / 粒子 / 光效** | 接通枪口火光、烟雾、抛壳；枪口与爆炸近场**面光源**（`SurfaceLights` / `SurfaceProjection` / `RackSurfaceLight` / `WorldFlashFrame`）照到墙面、地面、实体，并扩展支持**草、树苗等 cutout/cross 模型方块**；修复部分情况下枪口火光消失；修复曳光弹最远判定/消失距离过短，与其他线对齐。 |
| **LRTactical 26.3 R2 全量对齐** | `flash_shield` 举盾/盾击/受击/破防、`Backstab` 背刺附魔、`BurnedEffect` 易燃与火焰伤害、铁砧异类合修拦截、LR 投掷物/近战/消耗品索引与配方、LR 工作台与三页创造栏、LR 网络包（音效/盾反馈/近战动画/震屏）、LR 近战键与手持提示、PAL 手臂姿态支持；**原作资源包随 jar 打包**（`src/lrtactical_assets/resources/` 274 个文件，另含 5 项主资源覆盖、3 项语言/音效键合并、7 项 `c:leathers` 配方适配）。 |
| **枪包与配方查看** | 默认枪包 70 枪 / 25 弹药 / 126 配件条目 + 5 项槽位适配器；新增枪包识别与旧布局 `.minecraft/tacz_backup/` → `/tacz convert` 转换链路；远程枪包同步后刷新 JEI/REI 配方缓存（集成服不触发）。 |
| **语言与提示** | 补齐新物品、挂板/枪柜、展示柜、成就、枪包信息与锁定提示等中英文本，修复大量缺语言键。 |
| **1.21.11 线独有修复** | Iris 白名单补入 **1.10.8**，修复开光影时热成像完全失效、镜片畸变/偏色滤镜不生效；无光影下展示柜玻璃在 `ItemBlockRenderTypes` 注册 `ChunkSectionLayer.TRANSLUCENT` 恢复透明；草/树苗面光源接入；修复 CI 静态脚本 `verify_bullet_hole_orientation.py` 对 1.2.0 弹孔 `surfaceOffset` 的误报。 |

### 本线与姊妹 Fabric 线的差异（发布口径）

- **加载器与依赖**：本线是 **NeoForge 21.11.x**，不需要 Fabric API / Forge Config API Port；配置/网络/事件走 NeoForge 原生接口。
- **Java**：本线构建与运行基线是 **Java 21**（26.3 线才用 Java 25）。
- **瞄具渲染**：1.21.11 线是 **depth-aperture（深度孔径）单次世界渲染** + `GREATER_DEPTH_TEST`，没有 26.x 的 `ALWAYS_PASS` 与 PIP 瞄具二次渲染；Iris 下通过单独的 HAND shader / final composite 接线工作。
- **Iris 版本**：本线只验证 **Iris 1.10.7 / 1.10.8**（1.10.8 + Complementary 实测）；其他版本走安全回退，不等同于已适配 Iris 1.12 / 26.x 新扩展。
- **枪包版本谓词**：本线 mod 版本 `1.2.0+neoforge.1.21.11.R1` 中 `1.2.0` 是 SemVer 核心；`>=1.1.8` / `>=1.2.0` 照常通过，**只写死 `[1.1.8]` 的精确约束不再匹配**。`~`/`^`/`*` 不支持，裸版本按精确匹配；`minecraft` 谓词只告警不阻止加载，非 minecraft 依赖不匹配仍拒绝。
- **行为差异（升级需知）**：`GunLodRenderDistance <= 0` 现在语义为「始终使用 LOD 模型」；充能中不再打开改装界面；`RefitKey` 去掉了 `screen == null` 守卫（对齐姊妹语义）。1.2.0 中 `tacz:modern_kinetic_gun` 的 `GunId` 与消耗品 `ConsumableId` 走 `minecraft:custom_data` 组件，`/give`、`/item replace` 写法需按组件语法调整。
- **本线渲染配置默认值**：`MuzzleSurfaceLight`、`LegacyMuzzleLight`、`ExplosionSurfaceLight` 默认开启，可在客户端配置中按需关闭（不要照搬姊妹线/其他版本的「默认关闭」说明）。
- **LR 原作资源**：已随 jar 附带，但美术/音频是 **All Rights Reserved**、仅基于非正式意见随非官方移植附带，不是正式授权；禁止单独提取/转发/售卖；如作者异议会按 [NOTICE](https://github.com/q14433686-arch/TaCZ_Renovated/blob/1.21.11/LICENSES/LRTactical-Assets.NOTICE.md) 撤回。

### 验证范围（如实分级）

**已通过（2026-12-25，tag 前最终代码）**
- GitHub Actions `build` #850、`compile-check` #834、`consistency` #1195 全绿；
- **真实专用服务器 + 正版客户端 9 项常规回归全部 PASS**：工作台 3×3 合成、AK-12 实弹射击、对牛造成伤害、闪光盾受击、炼乳食品、布洛芬药物、JEI 查询配方、新枪包识别（70→71）、旧枪包 `/tacz convert` 转换；
- 单机 **Iris 1.10.8 + Complementary**：REAP-IR 热成像白热开镜、1873 6x 镜内放大/偏蓝暗角/暗角滤镜正常；无光影近距离 2×2 展示柜玻璃可透视；AK-12 连发可见烟雾/弹壳/火光。

**已实现但未做该级别验证 / 未测**
- 枪口/爆炸面光源照亮草、树苗等模型方块：已编译进 jar，肉眼可观察，但本轮**未做像素级亮暗采样对比**；
- REI 配方查看器、Carry On、PAL、Punchy、FirstPerson Model 等可选 Mod 未在本轮重新逐项实机；
- 面板服、Velocity 代理、混合服（Youer / Arclight 等）、Geyser 未测；
- 世界空间枪口烟雾/火星在快速甩枪或后坐时略有滞后属预期行为（第一人称局部火光逐帧贴枪口）；若观感不适可在设置中调低粒子/光效。

### 已知问题与边界

- 1.21.11 线没有 26.x 的 `minecraft:cauldron_can_remove_dye` 物品标签，挂板洗色改接原版皮革靴的炼药锅交互，行为与 26.3 线可能有细微差别；
- 仅支持与 Fabric 版 TaCZ 二选一，不能混装；本 mod 无必装前置；
- LRTactical 框架与资源为内置集成，不保证所有第三方 `lrtactical` 内容包/旧版配置都能直接兼容，请先备份世界与 `tacz/` 目录；
- 本线移植坑与代码级差异记录见 [PITFALLS_1_21_11_20261225.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/1.21.11/docs/records/PITFALLS_1_21_11_20261225.md)、完整变更见 [CHANGELOG.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/1.21.11/CHANGELOG.md)、兼容状态见 [docs/COMPATIBILITY.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/1.21.11/docs/COMPATIBILITY.md)。

### 安装与升级

1. 安装 Minecraft 1.21.11 + NeoForge 21.11.x（Java 21 由启动器/NeoForge 安装器提供）；
2. 将本 Release 的 `tacz-1.2.0+neoforge.1.21.11.R1.jar` 放入 `.minecraft/mods/`（先删除旧版 TaCZ jar；不需要 Fabric API）；
3. **升级前请备份存档与 `.minecraft/tacz/`**；旧布局枪包会进入 `tacz_backup/`，进游戏后由 OP 执行 `/tacz convert`；
4. 反馈请到 [本仓库 Issues](https://github.com/q14433686-arch/TaCZ_Renovated/issues) 并附 `logs/latest.log`、完整版本号、枪包/可选 Mod/光影列表与复现步骤。

本项目按「原样」提供，不附带任何明示或暗示担保；GPL-3.0 源码随本仓库公开发布。