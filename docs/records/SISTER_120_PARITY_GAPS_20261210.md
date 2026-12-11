# 姊妹 1.2.0 等价移植复核：已确认缺口（2026-12-10）

## 结论

本线 `1.2.0+neoforge.26.2.R1` **不能据现有证据称为姊妹 Fabric 26.2 `1.2.0+fabric.26.2.R1` 的全量等价移植**。此前 `CHANGELOG.md`、`PORTING_STATUS.md` 和 `SISTER_120_PORT_262_20261027.md` 的“全量”表述超出了实际落码范围，现予更正。

对照基准采用姊妹仓库 `q14433686-arch/TaCZ_Refabricated_Unofficial` 的 26.2 1.2.0 成品记录（提交 `0df51ea`、标签提交 `67c05f32`）；`67c05f32` 之后至当前姊妹 HEAD 的变更经核对仅为维护状态文档。只核对游戏行为，不照搬 Fabric API、注册表/网络表面、MUKSC 渲染代码或其通过结论。

## 静态确认的缺口

| 域 | 证据（本线现状） | 用户可见影响 / 下一步 |
|---|---|---|
| Snowstorm / Molang 枪口粒子 | 已移植姊妹线保留 LGPL 通知的 Bedrock/Molang runtime 数据层（136 Java 文件），接入 NeoForge 资源重载与客户端 tick；新增 renew 配置、枪口附件倍率/方向解析；客户端 `GunFireEvent`（LOWEST 且未取消）建立 shot，再由模型 muzzle locator 创建粒子；`SubmitCustomGeometryEvent` 接 level immutable submit，第一人称 flash 走手持模型 submit；新增并注册 add/emissive 管线。Molang 编译器改用 `MethodHandles.Lookup.defineHiddenClass` 定义生成函数，规避子类加载器下反射读不到生成方法/构造器的问题。提交 `35125c1a` 的 build、compile-check、consistency CI 全通过；除了 Molang 编译求值和默认 flash/smoke 定义解析，还新增 `MuzzleDefinitionContractTest`，用生产 `ParticleEffectDeserializer`、`ParticleMolangEnvironment`、`ParticleEmitterInstance` 执行真实烟雾定义，验证附件参数绑定、粒子数/尺寸/速度、世界空间及方向锥体。它是 26.3 分支 `tests/isolated` 的 headless 契约测试思路在本线 Gradle/JUnit 下的针对性落实；不执行 Minecraft 客户端、枪口 locator/事件、submit collector、GPU 或 Iris。 | **仍为部分适配**：`flash_light_level` 现用于第一人称枪械模型的短时 packed block-light 提升（只抬 block 分量、保留 sky light 与原本更亮环境；限制于同枪/同 display 的 50ms shot 窗口），并有 headless 边界契约测试；这不是对周围世界/实体投射真实动态光，亦未证明视效等价。没有实机验证；取消后续最低优先级事件、不同实体类型/视角切换、动画粒子触发与烟雾生命周期仍需审计；材质管线虽已对齐基础混合/裁剪语义，Iris/其他 shader 下行为和最终视觉等价未证。继续补运行时边界测试及 multiplayer/资源包验收，不得称全量等价。 |
| 命中附加粒子 | 2026-12-11 批次（详见 `docs/records/HIT_ATTACH_PARTICLE_PORT_20261211.md`）：`HitSurfaceParticleSpawner` / `HitSurfaceParticle` / `BulletHoleParticle` 集成 / `RenderConfig` 三个门禁 / 弹孔 decal 独立性 / 离线契约测试均已落本线（`GunDisplayInstance` / `ClientAmmoIndex` 新增 `getHitSurfaceParticles()` / `getHitBlockParticleCount()` / `isBulletHoleEnabled()` / `getBulletHoleEnabled()`）。本线仍无 Bedrock/Molang 粒子运行时，且未经实机/专服/GL/GPU 验收；仅证代码存在与静态门禁。 | 逐项移植（已做，见上）；剩余：实机/专服/双端与 GPU 矩阵证据 + 火焰 sub-channel 网络范围移植（见 HIT_ATTACH_PARTICLE_PORT_20261211.md）。 |
| 弹药储存方块与展示系统 | **已移植（2026-12-11，两批提交，CI 三工作流全绿）**：Batch A 弹药箱（`ResourceHandler<ItemResource>` + `SnapshotJournal`、菜单/屏幕/升级配方/交互键拾取/3 个 payload、存档与战利品）见 `docs/records/AMMO_STORAGE_PORT_20261211.md`；Batch B 显示柜 + 枪械挂板（方块/方块实体/槽位辅助/Ber 渲染器/锁定与弦交互/染色/高亮/压力测试命令/黑白名单配置）见 `docs/records/DISPLAY_RACK_PORT_20261211.md`。最终绿提交 `d2a7aad`（consistency/compile-check/build 全部 success，30 个 JUnit 含 13 个新契约测试通过）。 | **仍为部分适配**：挂格高亮降级为原版 `RenderTypes.lines()`（无 ALWAYS_PASS/Iris 管线）；挂架枪口闪光溢光与预览半透明封装未移植（依赖本线没有的 muzzle-flash/热成像层）；Rotations 存档类型 byte[]→String（跨加载器需迁移）；挂板着色直读 BE int 字段（保留一帧竞态说明）。游戏内交互手感、专用服务器、光影下表现见两份移植记录的未测清单，不得称全量等价。 |
| 账号级视图调校 | 本线没有姊妹线 `ViewTuningScreen`、`TuningProfileStore`、`TuningShare` 等账号配置界面/档案系统对应类。 | 需先确认本线既有按键/位置配置边界，移植账号切换隔离、保存/取消、分享码和 HUD 语义；不能用全局设置替代账号隔离。 |
| 姊妹 26.2 末期瞄具/热像变化 | 本线虽有自己的 scope mask、PIP 与 Iris/Voxy 路径，但缺少姊妹线末期新增的 `ScopeThermalCapture`、`ThermalSceneDepth`、`ScopeFinalOverlayState`、`ScopeLensFrame` 等行为模块。 | 这是“尚未完成逐项语义对照”，不能仅凭类名缺失直接认定所有行为缺失；需按移植接收单复核场景遮挡、最终合成、深度恢复和真实目标测试，再判断哪些由本线机制等价覆盖、哪些需重做。 |

## 已核对的部分

- 本线已包含枪包覆盖层/版本谓词、GZIP 分片、扩展附件数据的协商门禁、弹药源与快捷卸弹、材料分配、附件变体/槽适配器、OEM、暂停感知计时，以及 2026-11-27 姊妹线 gap-fill 的 C1–C8 对应落点。后者只能证明这些列出的增量有源码，不代表姊妹 1.2.0 全功能已完成。
- 默认枪包目录文件数统一按“包含 `gunpack.meta.json`”计：本线基线 3,322、当前 4,185，姊妹 26.2 为 4,176；排除 manifest 后分别为 3,321、4,184、4,175。原移植记录的“现在 4,184”漏计 manifest，已更正。文件数本身不能证明运行时已支持其中的数据格式。

## 验证结果与限制

本次执行：

- `bash scripts/check_release_consistency.sh --strict`：通过。
- `python3 tests/test_sync_guards.py`：13 项通过。
- `python3 tests/test_default_pack_refit_resources.py`：6 项通过。
- `python3 scripts/verify_sister_recipe_sync.py`：4 项通过。
- `java -version` 与 `./gradlew --version`：当前沙箱无 Java/JDK，故未执行编译或 Gradle 测试。

上述是静态检查，不代表运行测试。姊妹 CI、JAR SHA、实机/专服/GPU 结果均不移植为本线证据。

## 完成条件

在把本线称为“1.2.0 全量等价适配”之前，至少应完成上述代码域的逐项移植/适用性判定、更新生产代码与资源解析的一致性测试、NeoForge 构建和 `check`、专用服务器/双端网络测试，以及适用渲染矩阵。后续工作应分批提交，每批保留目标 API 证据和未测清单；未完成前，状态保持 **OPEN / 部分移植**。
