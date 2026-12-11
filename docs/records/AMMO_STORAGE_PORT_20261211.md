# 弹药库存储系统移植记录（SISTER_120 差距 #3 · Batch A）

日期：2026-12-11 · 分支 `arena/f75bc2f1-tacz-renovated` · 参照：sister `26.2(main)` @ `67c05f3`（`.refs/refab`）

## 范围

Batch A = 弹药库方块/方块实体/菜单/网络/客户端 GUI/tooltip/配方/语言/资源。
**不含**（= Batch B，展示系统）：`GunDisplayCase*`、`GunPegboard*`、`DisplayRack*`、`DisplayCaseLockHint`、
`PegboardStressCommand`、`InteractKey` 的 display-case 锁分支。
**不含**（= 差距 #1/#4/#5）：枪口粒子审计、账户级视角调优、热成像/瞄具后期范围。

## 移植清单（sister → 本线）

| Sister (Fabric) | 本线 (NeoForge 26.2) | 说明 |
|---|---|---|
| `block/AmmoStorageBlock` | 同名 | 逐字，`openMenu` 改 2 参重载（见适配） |
| `block/entity/AmmoStorageBlockEntity` | 同名 | `ExtendedMenuProvider`→vanilla `MenuProvider`；`SidedStorageBlockEntity`→capability（见适配） |
| `inventory/AmmoStorageInventory` | 同名 | `Storage<ItemVariant>`+`SnapshotParticipant`+sh1rocu `IItemHandler` → `ResourceHandler<ItemResource>`+`SnapshotJournal<Entry[]>`（见适配） |
| `inventory/AmmoStorageMenu` | 同名 | `ExtendedMenuType`→`IMenuTypeExtension`；`ServerPlayNetworking.canSend`→`connection.hasChannel` |
| `inventory/AmmoStorageEntry`、`util/AmmoStorageHelper`、`util/AmmoStorageInteractionHelper`、`item/AmmoStorageBlockItem`、`crafting/AmmoStorageUpgradeRecipe`、`inventory/tooltip/AmmoStorageTooltip`、`client/tooltip/ClientAmmoStorageTooltip` | 同名 | 仅 `DeferredHolder#get()` 解引用差异（sister 是裸注册值） |
| `network/message/ClientMessageAmmoStorageClick` | 同名 | record 保留；`ServerPlayNetworking.Context`→`IPayloadContext.enqueueWork` |
| `network/message/ClientMessageAmmoStorageInteract` | 同名 | class→record（编解码值相等）；sh1rocu `IEntityPersistentData` 标签→服务端 `WeakHashMap`（见适配） |
| `network/message/ServerMessageAmmoStorageContents` | 同名 | client-only 处理经 `ClientPacketBridge`（双端常量池无 client 类型） |
| `client/gui/AmmoStorageScreen` | 同名 | 仅 `ClientPlayNetworking.send`→`NetworkHandler.sendToServer`+`hasChannel` 守卫 |
| `init/ModBlocks/ModItems/ModRecipe` 注册 | 本线 DeferredRegister 风格 | `metal` 属性助手 = sister `METAL/2f/DESTROY` |
| 资源 30 件（blockstates/items/models/textures `_n`/`_s`/loot_table/recipe/advancement） | 逐字节复制 | `recipe/ammo_storage{,_gold,_diamond}.json`，升级配方 type=`tacz:ammo_storage_upgrade` |
| lang 18 键 ×20 语言 | 合并进本线 21 语文件中的 20 个 | `tr-TR.json` sister 无键，靠 en_us 回退 |

本线新增注册点：`ModContainer.AMMO_STORAGE_MENU`、`ModRecipe.AMMO_STORAGE_UPGRADE`、
`CapabilityRegistry.onRegisterCapabilities`（GunMod mod-bus `addListener`）、
`ModContainerScreen` 第二个 screen、`ClientSetupEvent.onRegisterTooltips` 第五个工厂、
`ModCreativeTabs.OTHER_TAB` 三个物品、`NetworkHandler` 三条 `registrar.optional()` 载荷。

## 关键适配与证据

1. **库存 = NeoForge transfer API**：`RegisterCapabilitiesEvent#registerBlockEntity(BlockCapability,
   BlockEntityType, ICapabilityProvider)` + `Capabilities.Item.BLOCK`（= `BlockCapability
   <ResourceHandler<ItemResource>, @Nullable Direction>`），源：NeoForge `26.2.x`
   `capabilities/RegisterCapabilitiesEvent.java`、`capabilities/Capabilities.java`
   （`.tooling/neoforge/` 存档）。实现形状对照 NeoForge 自家
   `transfer/item/ItemStackResourceHandler`（`extends SnapshotJournal<T> implements
   ResourceHandler<ItemResource>`；`Objects.checkIndex` + `TransferPreconditions.
   checkNonEmptyNonNegative` + 变更前 `updateSnapshots(tx)` + `onRootCommit` 回调）。
   **语义警示**：NeoForge `Transaction` = `close()` 未 `commit()` 即**回滚**（与 Fabric
   相反）——本线 `GunSmithTableMenu` 既有注释一致。
2. **批量语义不变**：合并槽位规则（变体只占一个 index）、`getRemainingCapacity` 全局预算、
   比较器信号、`moveToInventory` 两遍扫描、`save/load` NBT 形状 —— 均逐字保留 sister。
   未移植 sh1rocu `IItemHandler` 表面（本线无消费者；hopper 走 capability）。
3. **菜单开启动数据**：sister `getScreenOpeningData(pos)`（Fabric）→
   `serverPlayer.openMenu(storage, buf -> buf.writeBlockPos(pos))`（本线 `AbstractGunSmithTableBlock`
   同款 2 参重载）；客户端工厂读到 pos 后丢弃（sister 客户端菜单同样不持有 BE，
   内容只走 `ServerMessageAmmoStorageContents`）。
4. **交互节流/累加**：sister 用 sh1rocu `IEntityPersistentData` 持久标签（5t 冷却 +
   20t 累加窗口）→ 本线服务端 `WeakHashMap<ServerPlayer, PickupState>`（`enqueueWork`
   单线程；重登丢失属可接受差异，记录在案）。`AmmoStorageInteractionEvent`
   （Fabric `UseBlockCallback`，sister `TaCZFabric` L118 注册）**不移植**：NeoForge
   侧逻辑天然在 `useItemOn/useWithoutItem` 内，无需重复事件。
5. **InteractKey（add-only）**：sister 结构（`hasWorldTarget`/`sharesUseBinding`/
   `dispatchingUse`/`vanillaUse` 参数）晚于本线，**不整体替换**；只在本线
   `interactBlock` 头部加弹药库分支（`hasChannel` 守卫 + `sendToServer` +
   `return`，不落入 `startUseItem`），`InteractKeyTextOverlay` 加持枪弹药库提示分支
   （`gui.tacz.interact_key.text.ammo_storage_pickup`），`renderText` 拆出
   Component 重载（与 sister 同构）。
6. **网络**：三条新载荷 `registrar.optional()`（本线新功能的既定约定，对齐
   `ClientMessagePlayerUnloadGun` 注释），发送端全部 `hasChannel` 守卫；
   clientbound 处理走 `ClientPacketBridge`（对齐 `ServerMessageCraft` 模式）。

## 验证

- 本地门禁（全绿）：`tests/test_sync_guards.py` 13、`tests/test_default_pack_refit_resources.py` 6、
  `scripts/verify_sister_recipe_sync.py` 4、`scripts/check_release_consistency.sh`（非 strict）。
- 新增 `src/test/java/com/tacz/guns/inventory/AmmoStorageInventoryTest.java`（13 用例）：
  批量插入/抽取/模拟/`moveToInventory` 容量边界、transfer 插取 + **提交通知一次 / 不提交回滚**、
  合并槽位规则、容量/合法性契约（越界、空资源、负数抛错）、save/load NBT 形状、
  三个载荷编解码往返 + 恶意条目数拒绝。引导方式同 `OemItemComponentTest`（空默认组件绑定）。
- NeoForge `build`/`check`：以本 commit 的 CI 结果为准（见后续 ci-log）。

## 未实测清单（诚实声明）

- 实机（或 CI gametest/smoke 覆盖前）：菜单开合与虚拟格点击手感、hopper 推/拉实际行为、
  interact 键拾取与 5t/20t 节流观感、升级配方在合成书中的解锁、战利品表掉落保留库存、
  PBR `_n/_s` 纹理在 NeoForge 材质管线的显示、`AmmoStorageBlockItem` 掉落物 tooltip 组件读取
  （pick-block 路径）。
- 与 sister 的行为差异（预期、已记录）：交互状态重登清零；无 sh1rocu IItemHandler 消费者。
