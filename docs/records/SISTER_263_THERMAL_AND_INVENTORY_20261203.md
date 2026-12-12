# 姊妹线热像及生产差异复核（2026-12-03）

> 后续：用户选择默认关闭的实验移植；其配置、已知遮挡风险及新测试见[实验选项记录](THERMAL_EXPERIMENT_OPT_IN_20261203.md)。下文的「未移植」是本复核时的历史状态，不描述后续候选。

## 结论与范围

查询时 Fabric 姊妹 `26.3` HEAD 仍为 [`31ebae52ee49eabb89d0934503f70aa5e6caabba`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/31ebae52ee49eabb89d0934503f70aa5e6caabba)，与之前固定的比较树相同，**不是又出现了一个更新的 HEAD**。本线基线为 `5ede7c9825d1fe25488d149daa1630bb6c4de4a0`，再加本次白名单、测试和文档修改。本记录不是发布或真实游戏验收。

此前没有把热像遗漏足够醒目地告知用户：姊妹的 `b3ee261`、`f9cff37`、`d16cd4e` **没有移植到本线**。先前本线实验已撤回，但那个实验并非姊妹的实际实现，不能用其失败冒充对姊妹代码的测试。本次读取、固定并单独试验了姊妹原始 shader，结果见下；当前本线**仍没有修复经典/PIP 的史莱姆暗面**。

另发现并修正互动键船只白名单的 26.3 缺口：旧固定名单没有 `minecraft:poplar_boat`，也不会继承其他数据包添加到 `#minecraft:boat` 的类型。此前 [26.2 审计](REFAB_SYNC_262_MAIN_1B4AF9F_20260909.md)所说集合等价，只能限定在当时固定的原版成员集合；即使在 26.2，显式名单也不等价于会被数据包修改的嵌套标签，更不能自动外推到 26.3。

## 全量路径清单，但不是全量语义审计

这次把固定姊妹树 `src/main/java/` 和 `src/main/resources/` 的 **6,068 个文件**逐个核对 Git blob SHA 后，与本线工作树逐路径比较。全部不同路径及双边 SHA 在 [TSV 清单](SISTER_263_PRODUCTION_INVENTORY_20261203.tsv)：

| 范围 | 同路径、同 blob | 同路径、不同 blob | 仅姊妹路径 | 仅本线路径 |
|---|---:|---:|---:|---:|
| 生产 Java | 676 | 453 | 168 | 68 |
| 生产 resources | 4,737 | 25 | 9 | 8 |

共列出 731 条不同路径，SHA 栏的 `-` 表示该侧没有此路径。路径独有可能是加载器入口、换名或代码移动；同路径 blob 不同也可能仅是格式、注释或 NeoForge 改写。**不能把 731 当作 731 个遗漏**；反过来，blob 相同也不能证明运行语义相同。453 个不同 Java 文件与 168 个姊妹独有 Java 文件仍未全部逐文件完成人工语义审计，因此不能保证再无隐形遗漏。

后续对上述 453 个路径中的 `resource/modifier/custom/` 13 个不同文件做了完整文本差异复核：将姊妹的两个 Fabric 环境注解 import 和 `@Environment(EnvType.CLIENT)` 归一为本线 NeoForge 对应写法，另移除本线 `InaccuracyModifier` 中未使用的 `JsonObject` import 后，13 个文件均逐字相同。未发现这 13 个文件内的其他源码差异；这不是专服类加载或配件计算实测，也不能用 `@OnlyIn` 单独证明双端安全。其他路径仍未全部审完。

清单由 `scripts/inventory_sister_production.py` 从工作树生成；本次 target 列反映上述基线加本次标签修改。脚本要求未截断且 SHA 为固定提交的 Git tree JSON，对每个姊妹文件验 hash 后才比较，不访问网络。另有 5 个脚本单元测试。要重现可先在仓库外下载并解压固定提交、用 `gh api repos/q14433686-arch/TaCZ_Refabricated_Unofficial/git/trees/31ebae52ee49eabb89d0934503f70aa5e6caabba?recursive=1` 保存 JSON，再传 `--sister-dir`、`--tree-json` 和 `--output`；不要把大快照放进仓库。

按 [姊妹从 `820a1065` 到 `31ebae52` 的 33 条增量路径](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/compare/820a1065e26a85703c21ee01ac5cfa8f5be9037f...31ebae52ee49eabb89d0934503f70aa5e6caabba)及之前已定点核查的功能，现有处置如下。表中「已适配」是代码路径层面的描述，不是实机 PASS：

| 领域 / 姊妹变化 | 本线状态 | 未验证或仍缺失 |
|---|---|---|
| Iris 新手部单例 `9c69602` | 已适配为每次读取旧/新字段句柄；保留本线 hand phase 策略 | 替身测试；真实 hand phase/所有版本未验 |
| Vulkan 无 GL context `0acfec9`–`b69f62f` | 已适配为后端及线程 capabilities 守卫、嵌套和恢复；不在 Vulkan 发裸 GL | 仅防上下文调用，不提供 Vulkan 深度补偿，也不证明原 GL slope 安全 |
| 视野/WorldShader 掩码 `e5ab6d2`、`de3b7a1`，纹理句柄 `23babfb` | 已按 NeoForge 与固定 Iris 1.12 形状重写；部分用户日志能证明 hook 加载和 sampler 登记 | GPU 最终像素、所有 shader 和闭合/异常资源寿命未验 |
| HAND phase `2991a0a`、`c2765f1`、`d934f32` | 已有不同实现：对本线已指派的 HAND 管线按实际 pass 选 key | 姊妹 `IrisPhaseGuard` 及其 direct/indirect/multiDraw catch-and-skip 安全网**未移植**；未知 key 等仍可能崩溃。它是跳过几何的降级，不是根因修复，吞异常后的 pass 状态尚未安全论证 |
| 热像 `b3ee261`、`f9cff37`、`d16cd4e` | **未移植**坡度偏移、固定窗口深度微调、史莱姆/鸡的 face shift；本次仅增加独立探针和原始 shader 测试样本 | 姊妹已有 Vulkan 玩家正反馈；本线真实 Vulkan/GL、近遮挡和其他包均未验，见下文实测合成反例 |
| 原 `820a1065` 中的 OIT、粒子与 scope | 多数已有本线实现或 NeoForge 对应路径；Iris 1.12 的 World/HAND 粒子有专门接线 | OIT 与所有透明/第三方组合未获验收，具体限制见 [Iris 跟进](SISTER_IRIS_112_FOLLOWUP_20261203.md)；不能按文件名宣称等价 |
| 阴影比例热更新 | 已适配未命中 hook 的诊断；更改配置需等待 scope pipeline 重建 | 姊妹销毁/重建管线的热更新未移植；本线不同维度共享缓存，重建和实际阴影尺寸未验证 |
| 工作台条件、资源重载 | 已补 NeoForge 条件、旧路径及 staged tags 处理；有实际 codec/无世界加载链测试 | 不等于 Fabric 条件格式互通、完整服务器 reload、玩家同步或合成验收 |
| 伤害抗性、跨维度、属性 | 已补姊妹属性 ID 的本线别名及生物成功跨维度后的初始化 | 姊妹伤害抗性在护甲前、本线在护甲/魔法后，**不等价且未统一**；真实存档/网络/游戏未验 |
| 互动键船只 | 本次改为继承 `#minecraft:boat`，10 个旧箱船条目改为 optional；额外加入 26.3 白杨木箱船 | 标签测试和游戏实际使用是不同证据；新增白杨木箱船是本线补全，不是声称姊妹已有 |
| Java 入口/注册、CI 和发布 | Fabric 专有入口按 NeoForge 机制处理，Fabric workflow、版本与日志不照搬 | 不能仅因加载器不同将所有姊妹独有类标为无须移植 |
| KubeJS 等可选集成 | 本线 KubeJS 事件镜像是 no-op、插件/脚本桥未实现；固定姊妹树也将其保留源码排除在构建外 | 两边均不能仅凭源码存在宣称该桥可用；本线原生 NeoForge 事件不受此 no-op 影响，外部发行版另论 |
| 资源与默认枪包 | 资源逐 blob 列表已提供；已知默认枪包 4 个 Lua 差异继续保留 | 语言、模型、配方、默认包差异仍需按各自语义与许可处理，不能默认全是平台差异 |

更完整的既有功能、证据和未覆盖范围分别见 [姊妹差异跟进](SISTER_263_DIFF_FOLLOWUP_20261203.md)和 [Iris 跟进](SISTER_IRIS_112_FOLLOWUP_20261203.md)。

## 热像：实际姊妹实现

- 两线的 `ScopeThermalCapture` 在固定快照逐字节相同：在场景深度复制到私人 mask 后重放实体。经典和 PIP 共用此热捕获；合成探针不执行这两种实际镜具路径。
- 姊妹 [`ScopeThermalMaterial`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/blob/31ebae52ee49eabb89d0934503f70aa5e6caabba/src/main/java/com/tacz/guns/client/render/scope/ScopeThermalMaterial.java) 在有光影时，对可取得 `Sampler0` 的模型使用 `DepthStencilState(..., 2f, 2f)` 和 shader 固定 `clip.z += 1e-6 * clip.w`；史莱姆、鸡在**任何**光影包下还选 `PACK_SHIFTED_FACE`，零到一裁剪范围加 `0.5 * 0.0003`，另一范围加 `0.0003`。没有 `Sampler0` 的节点保留原管线。无光影不选这些变体。
- 本线仍只有旧 `scope_body` coverage 和 `IrisThermalDepthBias` 的 OpenGL 守卫；Vulkan 不提供对应补偿。姊妹 [交接单](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/blob/31ebae52ee49eabb89d0934503f70aa5e6caabba/docs/lineage/26.3-backports/R1_HOTFIX_IRIS_VULKAN.md)记录 Vulkan + Complementary 玩家对姊妹线的正面反馈，这是真实但跨加载器/构建不可直接继承的证据。

### 对原始姊妹 shader 的独立合成测试

[`sister_31ebae52_thermal_coverage.vsh`](../../tests/thermal/fixtures/sister_31ebae52_thermal_coverage.vsh) 是姊妹固定版本未修改的原始文件，Git blob `c4ff5b8ad070bb1531c81be9265c9f9a9072ac83`、SHA-256 `fe17dff6ca70584de75b9a60cdc12505ffe0009f192a77f83f440dcfc4bac626`；**只是测试样本，不是生产 shader**。`scripts/test_sister_thermal_depth.py` 校验 SHA 后替换测试绑定/GLSL 版本、设置姊妹相同的 shader define，并模拟 reverse-Z、`GREATER_OR_EQUAL`、写深度、slope 2 / constant 2。负一到一裁剪范围以 Vulkan shader 中的最终变换模拟，**不是运行 OpenGL**。fragment 使用本线生产 coverage；它与姊妹对应 blob 相同。

在 64×64、D32F、near=0.05、SwiftShader 软件 Vulkan 的受控模型中：

1. 合成光影深度偏移场景下，普通无偏移重放的正面可见区域为 0/1024 热像素，姊妹 face-shift 为 1024/1024，遮挡半边与 alpha 孔均为 0。说明本探针可以复现**姊妹方案试图解决的收益**，不是只测负例。
2. 另用直接投影、没有包 face shift 的合成场景作为对照，以隔离**重放本身**的偏移；距离 20、表面与较近平面间隔 0.01 时，普通无 bias 为 0/2048，姊妹 face-shift 为 2048/2048 热像素。两种裁剪范围均如此。史莱姆/鸡在任意光影包均会选这一变体，不限于带对应偏移的包。
3. 非目标实体、距离 160、间隔 0.1 时，普通无 bias 为 0/2048，姊妹通用 `1e-6` nudge 为 2048/2048；即使关闭硬件 bias，固定 nudge 的反例仍在。距离 20、斜面坡度参数 1、间隔 0.01，单独 slope 2 为 128/2048，而无 bias 为 0。
4. 距离 320、平面深度间隔 1 的 face-shift 为 2048/2048（普通无 bias 为 0）；这是**无厚度平面、无限远投影近似的合成例子**，并非证明用户世界一定透过一整块墙，也说明不能仅凭「远小于一格墙」推断所有距离安全。同一探针中距离 160、间隔 0.1 的独立非地形遮挡平面被通用 nudge 漏出 1024/1024。

正控、两种裁剪约定各五个 XFAIL 和无硬件 bias 诊断均已运行；默认退出 0 意为**已准确复现已知反例**，`--fail-on-known-issues` 返回 2。探针场景不运行 Minecraft、Iris、真实 Complementary、经典/PIP 合成、OpenGL、实体动画或用户 GPU；它既不否定姊妹玩家的正面反馈，也不量化用户硬件的实际透墙频率。相反，先前被撤回的本线实验和同 ID 合批反例不用于证明姊妹代码行为，本次已独立对姊妹 shader 给出可重复的收益和风险。

因此不能把三条偏移无条件称为「安全、完整的移植」；目前没有把它们悄悄塞进生产路径，也没有把 GL bias 说成已经安全。需要决定是否接受明显的遮挡容差，或继续研究能区分自身深度和独立遮挡物的方案，再在本线真实 GL/Vulkan、经典/PIP、近墙、薄遮挡、长距离和非目标实体上验证。

## 互动键修正与边界

固定 MC 26.3 [原版 boat tag](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/data/minecraft/tags/entity_type/boat.json) 包含白杨木船；[EntityTypes](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/entity/EntityTypes.java) 另注册白杨木箱船，但前述普通 boat tag 不包括箱船。固定姊妹 whitelist 有嵌套 boat tag 和 10 个 optional 箱船，但**没有白杨木箱船**；本线额外将它作为 optional 单独列出，属于按 26.3 实体补全，而非声称逐字复制姊妹。

本线 `InteractKey#doInteractLogic` 在持枪、命中实体且不由同键 vanilla use 接管时，经 `InteractKeyConfigRead.canInteractEntity` 查询标签并触发 use；配置或标签黑名单仍先于白名单。新标签受服务端/数据包实际内容与黑名单影响，不等于保证任意模组船只可交互；只有加入 `minecraft:boat` 的实体才自动继承，箱船或其他新类型不在该标签时仍需另列。不存在必需的 `minecraft:boat` tag 时，该嵌套引用会使白名单加载失败；固定 MC 26.3 提供该 tag，第三方完全移除它的环境没有测试。

`scripts/test_interact_key_tags.py` 的 6 项是合成解析器/实际生产 JSON 的静态契约；修改前 3 FAIL + 1 ERROR、修改后 6 PASS。额外发现白杨木箱船未被姊妹列出后，新增断言先 FAIL，再添加 optional 项通过。`InteractKeyBoatTagTest` 使用实际 Minecraft `TagLoader`、生产 JSON 和两个临时 pack，但实体 lookup 及 boat tag 是替身；`ad4fe6e` 的正式 Gradle 3/3 通过，它不启动游戏或测试按键。

## 本次验证

- Java 25 运行时 + 独立提取 compiler 类运行隔离套件：348 PASS、0 跳过，另有 5 个既有 XFAIL；静态接线 30/30、block 变异 20/20、新船标签 6/6、清单工具 5/5、运行器自检 13/13，版本严格检查通过。这不是完整 Gradle 或 NeoForge 集成。
- 姊妹 shader 专项 SwiftShader：每种裁剪约定正控通过、各 5 个已知遮挡 XFAIL；严格模式按预期退出 2。旧候选探针也重新运行：62/90/150 受控用例通过并报告 5 个既有 XFAIL，不代表任何修复。
- 源码 `ad4fe6ef965e313ee0a00d79eeac2d8d553259be` 的 [完整 build](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48927928519)、[compile-check](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48927928459)、[consistency](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/48927930025) 全部成功；正式 JUnit **129/129**，包含新 `TagLoader` 3/3，另有隔离套件 348 PASS / 5 XFAIL。构建日志报告 jar SHA-256 `14787db8e537cb40e03a891c5224eedb20a0df3b0498742a109a44a1251e05ec`、artifact ID `16596935272`，其 4,176 个默认枪包文件与 checkout 一致；artifact 未本地下载复核。CI 不是实机验收，实际 Minecraft/NeoForge 游戏、真实 Iris 和用户 GPU 尚未运行。
