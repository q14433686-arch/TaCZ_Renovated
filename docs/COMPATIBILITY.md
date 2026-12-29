# 兼容性

当前版本：`1.2.0+neoforge.1.21.11.R1-hotfix`（2026-12-27 热修；2026-12-29 BURST 第二轮同版本重发）。适用版本：Minecraft 1.21.11 + NeoForge 21.11.x（基线 21.11.45，实机使用 21.11.48）。本 mod **无必装前置**。

> 当前版本说明：1.2.0 R1-hotfix 的 2026-12-29 BURST 第二轮重发只做了本地构建/回归与维护者节奏复测，未新做游戏内/专服/GPU/光影实机。下文较早的实测记录用来说明已验证过的范围，不代表后续热修重新全部实测；当前口径以根 [`README.md`](../README.md) §7 与 GitHub Release 为准。

## 枪包

- 本线按 TaCZ **1.2.0** 枪包核心版本构建：`tacz >= 1.1.8` / `>= 1.2.0` 依赖检查照常通过；
  **只写死 `[1.1.8]` 的精确版本约束不再匹配**（1.2.0 内容基线的预期语义）。
- 默认枪包（70 枪 / 25 弹药 / 126 配件条目 + 5 项槽位适配器）随 jar 附带，首次启动解压到 `游戏目录/tacz/`；
  2026-12-25 专服+客户端已验证新增枪包识别（70→71）与旧布局枪包 `/tacz convert` 转换。
- 旧布局枪包请先参考 [README §5](https://github.com/q14433686-arch/TaCZ_Renovated#5-第三方枪包) 备份到
  `tacz_backup/` 再执行 `/tacz convert`；转换器不保证修复所有旧脚本/资源差异。
- **依赖 `lrtactical` 的内容包**：1.2.0 R1 已对齐姊妹 26.3 R2，LRTactical 框架与原作资源
  （`src/lrtactical_assets/resources/` 274 个文件，ARR 美术随 jar 附带）内置；
  2026-12-25 专服+客户端实测覆盖闪光盾受击、炼乳食品、布洛芬药物（PASS）；投掷物/近战等其余 LR 内容
  未在本轮逐项重测，详见 [`records/LR2_INVENTORY.md`](records/LR2_INVENTORY.md) 与
  [`records/PITFALLS_1_21_11_20261225.md`](records/PITFALLS_1_21_11_20261225.md)。
  原作资源许可/撤回条件见 [`LICENSES/LRTactical-Assets.NOTICE.md`](../LICENSES/LRTactical-Assets.NOTICE.md)。

## 可选 mod

| Mod | 状态 | 验证版本 | 说明 |
|---|---|---|---|
| Cloth Config | ✅ 可用 | 26.1.154 | 图形配置界面（T 键 / Mods 菜单）。缺席时 T 键给下载链接，Mods 页显示提示屏 |
| Player Animation Library | ✅ 可用 | 1.2.5+26.1 | 第三人称持枪/换弹动画 |
| Controllable | ✅ 可用 | 0.26.0 | 手柄开火/瞄准/换弹按键 |
| Shoulder Surfing Reloaded | ✅ 可用 | 5.0.10 | 越肩视角插件与准星 |
| Iris | ✅ 可用 | **1.10.7 / 1.10.8** | 光影下的瞄具、热成像与第一人称渲染（反射接入，不装则不加载）；2026-12-25 单机 Iris 1.10.8 + Complementary 实测热成像白热、1873 6x 镜内放大/偏色/暗角 PASS；其他版本走安全回退，不宣称兼容 |
| JEI | ✅ 可用 | 27.30.0.76 | 配方查看（native `RecipesReceivedEvent` 生命周期；枪匠台弹药配方与 Ammo Query 见 `records/RECIPE_VIEWER_SYNC_12111_20260908.md`；2026-12-25 专服回归 JEI 查询 PASS，完整矩阵见 `DEDICATED_SERVER_TEST.md`） |
| REI | ⚠️ 未验证运行期 | 21.11.816 | 已改用 native recipe-update START/END（不再反射 `reloadPlugins`），CI 编译通过；双查看器/实际界面/数据同步未实测 |
| Carry On | ✅ 可用 | — | 搬运枪械工作台等方块 |
| FirstPerson Model | ✅ 可用 | — | 第一人称身体模型共存 |
| Punchy! | ✅ 可用 | 2.7d | 可选 mixin 让出；持枪/近战/手雷时 Punchy 独立手臂与位移让出给 TACZ |
| ImmediatelyFast | ✅ 无需适配 | — | 本线兼容层为 no-op，装了也不冲突 |
| Just Zoom | ❌ 不适配 | — | 无上游先例，项目决定不做原创适配 |
| Zoomify | ❓ 未验证 | — | 本线兼容层为 no-op（历史结论基于 26.1 线）；1.21.11 是否存在 NeoForge 版未核实，待实机 |
| Accelerated Rendering | ❓ 未验证 | — | 兼容层禁用；1.21.11 线是否可用未核实，待实机 |

「✅ 可用」= 在真实客户端环境通过用户实测（PASS），或为无 GUI 依赖的纯逻辑层。
Iris 的状态仅覆盖表中列出的 1.10.7 / 1.10.8 版本与已测 shader pack 场景。

## 已知问题

- **联机覆盖面**：LAN 与真实专用服务器（生产 jar + 双客户端）已实测通过
  （2026-08-21 R1 双客户端；2026-12-25 1.2.0 专服+客户端 9 项常规回归 PASS，覆盖合成、开枪、
  伤害、闪光盾受击、食品、药物、JEI 查询、新枪包识别、旧枪包转换）；面板服、代理网络、混合服未测试，
  进度见 [`DEDICATED_SERVER_TEST.md`](DEDICATED_SERVER_TEST.md) L4 形态矩阵。
- **1.2.0 渲染边界**：枪口/爆炸面光源对草、树苗等 cutout/cross 模型方块已接入（`SurfaceLights` / `SurfaceProjection`），
  但未做像素级亮暗采样对比；世界空间烟雾/火星在快速甩枪时略微滞后属预期；其他 shader pack / 其他 Iris 版本
  共用回退路径，不保证与已测丝滑场景一致。
- 启动日志中原版 `RecipeManager` 对工作台配方报 `empty ingredients` 警告：R3-hotfix 起已通过 `isSpecial()`
  退出配方书同步消除该刷屏（见 `CHANGELOG.md` 1.1.8 R3-hotfix4 记录）。
- 发现新问题请按 [README](../README.md#反馈) 的格式反馈。