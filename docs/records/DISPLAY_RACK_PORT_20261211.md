# 显示柜 + 枪械挂板 移植记录（gap-3 第二批 / Batch B）

日期：2026-12-11 · 分支 `arena/f75bc2f1-tacz-renovated` · 参照：sister `26.2(main)` @ `67c05f3`（`.refs/refab`）

对应队列：`docs/records/SISTER_120_PARITY_GAPS_20261210.md` gap-3 的 display case / gun pegboard 半区
（第一批弹药箱见 `docs/records/AMMO_STORAGE_PORT_20261211.md`）。

## 1. 移植清单

### 1.1 原样复制（sister 源无 Fabric 依赖，逐字节 cp）

| 文件 | 说明 |
| --- | --- |
| `block/GunDisplayCaseBlock`（409 行） | BaseEntityBlock，FACING/LOCKED/LEFT/RIGHT/UP/DOWN，组切换 ≤512，useItemOn/useWithoutItem → interact() |
| `block/GunDisplayCaseSlotHelper`（77 行） | 命中 → 槽位 / 槽位 AABB（4×4 网格） |
| `block/GunPegboardBlock`（246 行） | FACING/SHAPE/DYED，双面 16 格 |
| `block/GunPegboardSlotHelper`（117 行） | 同上（挂板版） |
| `block/PegboardShape`（29 行） | StringRepresentable STRAIGHT/CORNER_LEFT/CORNER_RIGHT |
| `client/gui/overlay/DisplayCaseLockHint`（53 行） | show/tick/render + onEmptyHandUse |
| `client/renderer/block/DisplayRackRenderer`（101 行，含 2 处剥离，见 §2.5） | 双方块共用 BER |
| `command/sub/PegboardStressCommand`（114 行，1 处 `.get()`，见 §2.8） | `/tacz debug pegboard` |
| `config/util/GunPegboardItemConfigRead`（58 行） | SyncConfig GUN_PEGBOARD_{WHITE,BLACK}LIST_ITEMS + 标签 `tacz:gun_pegboard/{whitelist,blacklist}` |
| `event/DisplayRackInteractions`（54 行） | use（压枪+枪在副手+空主手的被抑制和弦 → toggleLockFromInteraction）、attack（左键取物，服务端 CONSUME/客户端 SUCCESS，空槽 PASS 放行原版破坏） |
| `item/GunPegboardItem`（66 行） | DYED_COLOR 组件 + 放置时颜色继承 + 2 条 tooltip |
| `util/ContentPackOrder`（21 行，PegboardStressCommand 依赖） | 命名空间 + sort 的确定性排序 |

### 1.2 NeoForge 改写

| 文件 | 改写点 |
| --- | --- |
| `block/entity/DisplayRackBlockEntity` | sister 忠实 API（`setItem`/`rotateItem`/`removeItem(slot,drop)`/`removeSlot`/`getRotation`/`changedAndSync`/`preRemoveSideEffects(pos,state)` 26.2 签名，`StatueBlockEntity` 先例）；物品载荷走 26.2 `childrenList`/`store`/`read` + `ItemStack.CODEC`；**Rotations 无 byte 数组 ValueIO → String 每槽一位 `0..7`**（见 §2.1） |
| `block/entity/GunDisplayCaseBlockEntity` | 静态 `TYPE` → `ModBlocks.GUN_DISPLAY_CASE_BE` deferred holder |
| `block/entity/GunPegboardBlockEntity` | 同上 → `GUN_PEGBOARD_BE`；**删 `RenderDataBlockEntity`/`getRenderData`**（§2.2）；镜像加载、SlotShape 更新标签裁剪逻辑保留 |
| `client/init/GunPegboardColors` | **Fabric `BlockColorRegistry` → `RegisterColorHandlersEvent.BlockTintSources` + 原版 `BlockTintSource`（color/colorInWorld）**（§2.2） |
| `event/DisplayRackEventHooks`（新） | **Fabric `UseBlockCallback`/`AttackBlockCallback` → `PlayerInteractEvent.RightClickBlock/LeftClickBlock`**（§2.3） |
| `client/event/DisplayRackHighlight`（新） | **Fabric 抽取+渲染两段事件 → 单一 `SubmitCustomGeometryEvent`**；自定义 ALWAYS_PASS 管线 → 原版 `RenderTypes.lines()`（§2.4） |
| `client/renderer/block/DisplayRackRenderer` | 剥离 WorldFlashFrame/RackSurfaceLight 枪口闪光溢光与 RackPreviewCollector 65% 预览封装（§2.5） |

### 1.3 注册与接线

| 位置 | 内容 |
| --- | --- |
| `ModBlocks` | `GUN_DISPLAY_CASE`（GLASS 0.5/1200）、`GUN_PEGBOARD`/`GLOW_GUN_PEGBOARD`（`display` = METAL 5/6 noOcclusion DESTROY，sister `displayProperties` 等价）；BE ×2 |
| `ModItems` | `gun_display_case`（普通 BlockItem）、`gun_pegboard`/`glow_gun_pegboard`（GunPegboardItem） |
| `ModCreativeTabs` | STATUE 之后按 sister 顺序插入 3 项 |
| `SyncConfig` | `gun_pegboard` 配置节（Whitelist/Blacklist） |
| `LoadingConfigEvent` | `GunPegboardItemConfigRead.init()` 挂入 tacz-server.toml 分支 |
| `ModEntitiesRender` | DisplayRackRenderer 注册到两个 BE 类型 |
| `ClientSetupEvent` | HUD 层 `display_case_lock_hint`（heat_bar 之后、interact_key_text 之前，sister 顺序） |
| `ClientGameEvents` | `onKey`：use 键按下 → `DisplayCaseLockHint.onEmptyHandUse`（sister GunInputHandler L72 等价）；`onClientTickPost` → `LockHint.tick` |
| `InteractKey.interactBlock` | LOCKED 显示柜 → `DisplayCaseLockHint.show(mc,true)`（不 return，sister 语义） |
| `InteractKeyTextOverlay.renderBlockText` | 显示柜分支（未锁 + 持枪 + 白名单 + 槽位检查）插在弹药箱分支之前 |
| `DebugCommand` | `debugCommand.then(PegboardStressCommand.get())` |

### 1.4 资源

- blockstates ×3、item 定义 ×3（`assets/tacz/items/`，含 dyed 条件模型 + `minecraft:dye` tint）、方块模型 ×36、纹理 ×21。
- data：recipe ×5、recipe advancement ×5、loot_table/blocks ×3、tags `gun_pegboard/{whitelist,blacklist}`。
- `display_case_place_gun`/`pegboard_place_gun` 默认包 advancement 在基线已存在（与 sister 逐字节一致），无需复制。
- lang：21 个键 × 20 文件（tr-TR sister 为 0，跳过）。

## 2. 适配说明（API 证据）

1. **Rotations 存储**：NeoForge 26.2 `ValueInput`/`ValueOutput` 无 `putByteArray`/`getOptionalByteArray`
   （gh api 代码搜索空结果）；改为 String 每槽一位 `('0'+rotation&7)`，读写对称，槽位语义不变。
   **与 sister 存档 NBT 类型不同**（byte[] → string），跨加载器搬存档时该字段需迁移。
2. **挂板着色**：sister 经 Fabric `RenderDataBlockEntity#getRenderData`（chunk mesher 快照）+
   `BlockColorRegistry`。NeoForge 无 render-data 附件等价物；26.2 事件是
   `RegisterColorHandlersEvent.BlockTintSources`（`patches/.../BlockColors.java.patch`：`postEvent` 证据），
   注册原版 `BlockTintSource`（`colorInWorld(state, BlockAndTintGetter, pos)` 直读已同步 int 字段；
   包名 `net.minecraft.client.renderer.block.BlockAndTintGetter`，参考 NeoForge `FluidTintSource`）。
   竞态说明：换色与 chunk mesh 构建撞车时最多一帧旧色，`changedAndSync` + 方块更新会触发重建。
3. **交互事件**：sister `TaCZFabric.java` L120-121 把 `DisplayRackInteractions::use/attack` 注册到 Fabric
   回调。NeoForge 等价为 `PlayerInteractEvent.RightClickBlock/LeftClickBlock`：
   - 右键：`setCancellationResult(SUCCESS/CONSUME)` + `setCanceled(true)`（26.2 RightClickBlock 有该方法）；
   - 左键：**26.2 `LeftClickBlock` 没有 `setCancellationResult`**（源码检查：仅 EntityInteract/RightClickBlock/
     RightClickItem 有），只 `setCanceled(true)` —— 按 `PreventGunClick` 注释，取消即把 useBlock/useItem 置
     FALSE，完整阻断本次左键方块行为，效果等同 sister 的 CONSUME；
   - 左键监听用 `EventPriority.HIGH`，抢在 `PreventGunClick`（默认优先级）之前取消，否则持枪取物会被
     本线的防误触策略吞掉。
4. **挂格高亮**：sister 用 Fabric `LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION`（数据抽取）+
   `LevelRenderEvents.BEFORE_BLOCK_OUTLINE`（提交）+ `RenderStateDataKey` 两段架构。NeoForge 26.2 无
   `AFTER_BLOCK_OUTLINE` 阶段（`RenderLevelStageEvent` 子类仅 AfterSky/AfterOpaque*/AfterTranslucent*/
   AfterWeather/AfterLevel），改为单一 `SubmitCustomGeometryEvent`（本线 `RenderHeadShotAABB` 同款
   `submitShapeOutline` 先例）在渲染线程直读 hitResult/BE —— 与原版方块轮廓同线程读取，无需跨阶段快照。
   管线：sister 自定义 `tacz:pipeline/rack_cell_outline`（depth ALWAYS_PASS）+ `IrisCompat
   .assignRackOutlinePipeline` —— 本线 `compat/iris/IrisCompat` 无该方法，降级为原版 `RenderTypes.lines()`
   （标准深度测试；被陈列物品可能遮挡自家格线，属已知视觉差异）。
5. **DisplayRackRenderer 剥离**：
   - `WorldFlashFrame`/`RackSurfaceLight`（枪口闪光在架面的溢光）依赖本线不存在的
     `client/render/light/*` 子系统与 `NativeMuzzleEffects`（未移植，gap 队列明示不移植）→ 删除调用；
   - `RackPreviewCollector`（预览 65% alpha + 热成像材质重映射）依赖本线没有的
     `ThermalRenderTypeAccessor` 等 mixin 访问器（属 gap-5 热成像范围）→ 预览经常规 collector 提交，
     不做半透明。
   两处均在源码内留 Port note 注释。
6. **HUD/输入**：`HudElementRegistry.addLast` → 本线 `event.registerAboveAll`（ClientSetupEvent 既有模式）；
   sister `GunInputHandler.dispatch` 的 use 键分支 → `ClientGameEvents.onKey`（`InputEvent.Key` + GLFW_PRESS
   + `mc.options.keyUse.getKey().getValue()` 比对）。
7. **BE 类型**：sister 静态 `new BlockEntityType<>(..., Set.of(...))` → 本线 `DeferredRegister` lambda +
   `DeferredHolder`，实体构造经 `ModBlocks.*_BE.get()` 取类型（与 `AMMO_STORAGE_BE` 同模式）。
8. **`ContentPackOrder`**：sister util（纯 Java，无 Fabric）直接复制；`PegboardStressCommand` 的
   `ModBlocks.GUN_PEGBOARD.defaultBlockState()` → `.get().defaultBlockState()`（DeferredBlock 解引用）。

## 3. 验证

- 门禁（本地，全绿）：`test_sync_guards.py`、`test_default_pack_refit_resources.py`、
  `verify_sister_recipe_sync.py`、`check_release_consistency.sh`。
- CI（最终绿提交 `d2a7aad`）：**consistency / compile-check / build 三工作流全部
  success**；`build` 内 30 个 JUnit 全过（含本批与弹药箱批次的 13 个新契约测试）。
  迭代中修复的 CI 面（均有 26.2 API 证据）：
  1. `RegisterColorHandlersEvent.Block` 不存在 → `BlockTintSources` + 原版
     `BlockTintSource`（`color`/`colorInWorld`，`net.minecraft.client.renderer.block
     .BlockAndTintGetter`）；
  2. `LeftClickBlock` 无 `setCancellationResult`（仅 EntityInteract/RightClickBlock/
     RightClickItem 有）→ 只 `setCanceled(true)`（PreventGunClick 同款阻断）；
  3. `gameRenderer.getMainCamera()` → `mainCamera().position()`
     （WorldEmitterManager/MuzzleParticleDispatcher 先例）；
  4. `compileSisterClientPayloadTest` 受限源集补桩（AmmoStorageMenu、
     ServerMessageAmmoStorageContents、LocalPlayer.containerMenu）；
  5. 测试修正：`getUsedStacks()` 语义为堆数（128 轮 = 2 堆）、满仓比较器信号 15、
     EMPTY 组件引导下 `getMaxStackSize()` 回落为 1（补 `MAX_STACK_SIZE` 栈）、
     ItemStack 流编码需要 `RegistryAccess.fromRegistryOfRegistries
     (BuiltInRegistries.REGISTRY)`。
- 未复跑 `tests/isolated`（其契约面不覆盖本批新文件）。

## 4. 未测清单（诚实记录）

- 游戏内：柜/板的放置、取物、旋转、上锁和弦（shift+副手枪+空主手）、组切换（≤512 方块联动）、
  柜门/玻璃连接模型逐状态渲染、挂板转角镜像换向。
- 高亮与预览：格线颜色/深度遮挡（§2.4 降级）、预览幽灵物品不再半透明（§2.5）。
- 染色：dyed 模型 tint、邻接继承色、染缸去色、`gun_pegboard` 黑白名单配置热重载。
- 提示：锁定/解锁 HUD 提示的触发时机与文本替换（`[%s]` 键位填充）。
- 命令：`/tacz debug pegboard <count>` 的摆放与失败回滚路径。
- 发光挂板：表面光照（与被剥离的溢光系统无关，但 BER 的 glowing 光照值未实机确认）。
- 配方书解锁 ×5、advancement 触发 ×4（其中 place_gun ×2 在默认包，基线已存在）。
- 专用服务器启动（BE 类型、命令注册、SyncConfig 同步）。
- 存档往返：Rotations String 格式、Items codec 载荷与 sister byte[] 存档的互操作（§2.1）。
- Iris/光影下高亮表现（§2.4 已降级为原版管线）。
