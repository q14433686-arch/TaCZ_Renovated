# 命中附加粒子移植记录（2026-12-11）

姊妹仓 `26.2(main)` 的 `HitSurfaceParticleSpawner` / `HitSurfaceParticle` 与 `BulletHoleParticle`
的集成，逐项对照到本线 `1.2.0+neoforge.26.2.R1`。语义从姊妹仓核对引用，落地为本线
`com.tacz.guns.client.*` 包下的 NeoForge 结构（类名、语义、配置键名与姊妹仓一致，
Fabric API / `DeferredHolder` 注册表表面不照搬）。

## 移植内容

| 项 | 本线落点 | 备注 |
|---|---|---|
| 表面粒子配置解释器 | `HitSurfaceParticleSpawner`（`client/particle/`） | 逐项语义移植：HIT_PARTICLE_ENABLE / HIT_EXTRA_PARTICLE_ENABLE / HIT_PARTICLE_MAX_DISTANCE 开关与距离门禁；基础方块碎屑受弹药 `hit_block_particle_count` 配置与 `HIT_PARTICLE_ENABLE` 约束，display 粒子（气流/碎片/稀有效果）受 `HIT_EXTRA_PARTICLE_ENABLE` 约束；上限 MAX_BLOCK_PARTICLE_COUNT=32 / MAX_DISPLAY_PARTICLE_COUNT_PER_HIT=64；火焰（incendiary）将基础方块碎屑替换为 LAVA |
| 表面粒子 POJO | `HitSurfaceParticle`（`client/resource/pojo/display/ammo/`） | 与姊妹仓字段与上限一致（count/countMin/countMax/countRange/life_time/color/alpha/scale/surface_offset/random_offset/normal_speed/random_speed/spread_angle），getter 侧做边界钳制相同 |
| 枪械/弹药显示读取 | `GunDisplayInstance.getHitSurfaceParticles()` / `getBulletHoleEnabled()`；`ClientAmmoIndex.getHitSurfaceParticles()` / `getHitBlockParticleCount()` / `isBulletHoleEnabled()`；`AmmoDisplay` / `GunAmmo` 新增 `hit_surface_particles` / `hit_block_particle_count` / `enable_bullet_hole` | 枪械前端优先，弹药为回退；空 gun 级列表主动抑制弹药默认（与姊妹仓一致） |
| 弹孔 Provider 集成 | `BulletHoleParticle`（Provider + 构造器） | `ImpactStyle.resolve(...)` 构造 ammo/gun 引用； Provider 先 spawn 表面粒子 + 播放 step 音效，再返回 decal（在 `style.decal()` 与 `BULLET_HOLE_PARTICLE_LIFE > 0` 双闸门后）；禁用 decal 不得抑制 step 音效或表面碎屑 |
| `BulletHoleOption` 火焰标志 | `particles/BulletHoleOption.java` | 新增 `incendiary` 布尔字段（默认 false），映射 `dir/pos/ammo_id/gun_id/gun_display_id/incendiary`（MapCodec 与 StreamCodec 均编码）；`EntityKineticBullet` 用 `igniteEntity` 传入 |
| 离线测试 | `src/test/java/com/tacz/guns/client/resource/HitSurfaceParticleTest.java` | 同姊妹仓的边界钳制契约测试（count=999 → 32，count_range → [0,32]，life_time=0 → 1，surface_offset NaN → 0，spread_angle=120 → 89，alpha=2 → 1，scale=20 → 4，normal_speed=-8 → 0，random_speed=15 → 2） |

## 未移植 / 未验证

- 姊妹仓的 `ServerMessageBulletHitBlock` 网络事件（距离同步 `BULLET_HIT_BLOCK_EFFECT_SEND_DISTANCE`
  + 火焰 sub-channel）**未移植**：本线仍使用 vanilla `sendParticles` + 服务器端 LAVA 粒子的既有路径；
  火焰标志通过 `BulletHoleOption` 的新编码字段直传客户端（与姊妹仓的 wire 兼容性策略不同，
  本线 server/client 同源同版本构建，保留单路径语义）。若未来要对齐姊妹仓的可配置网络范围，
  需另行移植该网络通道与 SyncConfig 字段，并补专服/双端回归。
- **未实机/GPU**：本次移植没有实机验证、专服或 GL/Iris/Vulkan/GPU 矩阵证据；客户端 boot smoke
  不等于 L0–L4 或 GPU 通过。CI 构建/测试是唯一可执行的门禁。
- 未覆盖：`NativeMuzzleEffects` 的 Bedrock/Molang 运行时（已是姊妹线 HitSurfaceSpawner 的前置条件，
  姊妹线虽说明存在 Bedrock 粒子运行时，本线 26.2 分支的烟雾渲染仍走本线 AmmoParticleSpawner 与
  Muzzle 路径，不在本批次）。

## 验证

- `git log` 与 `check_release_consistency.sh --strict` 通过（本批末）
- 本批 CI（`.github/workflows/build.yml` 与 `compile-check.yml`）：**全绿**
  （compile-check success、build success、consistency success；`:test` JUnit 测试套件包含本批
  `HitSurfaceParticleTest` 并在 build 中通过）
- 沙箱无 JDK，编译/测试以 CI 为准；本批未经实机/专服/双端/GL/GPU 验收。
