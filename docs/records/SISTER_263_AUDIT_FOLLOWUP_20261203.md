# 26.3 姊妹生产差异：加载器适配跟进（2026-12-03）

## 范围与结论

比较固定 Fabric 树 [`31ebae52ee49eabb89d0934503f70aa5e6caabba`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/31ebae52ee49eabb89d0934503f70aa5e6caabba)，不把 Fabric API 直接搬到 NeoForge。此前的 [blob 清单](SISTER_263_PRODUCTION_INVENTORY_20261203.tsv) 和[热像/清单记录](SISTER_263_THERMAL_AND_INVENTORY_20261203.md)是修补前快照：Java 676 相同、453 不同、姊妹独有 168、本线独有 68；资源 4,737 相同、26 不同、双方各独有 8。路径差异不是遗漏数量，**尚未逐一完成语义审计**。

本轮处理下面的 mesh、可选手柄、REI、LR 重载与同步、身份键和转换器问题；其余网络、版本、资源与 Mixin 只按本文注明的范围抽查。构建、合成测试或旧 CI 不能代替游戏内、专服、多人、外部模组或 GPU 验收。热像实验 `render.ScopeThermalExperimentalDepthCompensation` 仍**默认关闭**：开启时已有合成遮挡反例，不是修复，见[专项记录](THERMAL_EXPERIMENT_OPT_IN_20261203.md)。

## 本轮源码和隔离回归

| 项目 | 改动及测试边界 |
|---|---|
| mesh 重载 | `TaczMeshyIntegration` 的监听器在 apply 屏障后使 geo 解析与纹理预触碰记录失效；`PolyMeshTextureState` 从 GPU renderer 拆出，避免初次资源重载仅为清缓存而初始化 GPU 管线。24 项 mesh 合成契约含屏障、重载前后触碰、异常重试和不初始化 renderer 的探针；GPU、纹理管理器及真正的执行器仍是替身。 |
| Controllable | 恢复 `0.26.2+26.3` NeoForge 可选源码桥，`compileOnly`，不内嵌 Controllable 或其所需 Framework；客户端存在模组时才调用内部实现。按真实绑定的 accepted pressed 状态持续轮询，兼容 radial 虚拟绑定；区分设备更换与新设备首按。10 项替身契约覆盖无模组、注册、门禁、虚拟绑定、重绑定/断连、新设备和震动。实际 `InputProcessor`/`InputHandler` 的事件先后、旧 pressed 在回调前短路、热插拔/断连与真实设备仍待验；本地**未取得官方 signed jar**进行 ABI/hash 验证。 |
| REI | `GunSmithTableDisplay` 的 location 使用配方 ID，而非同台配方共用的工作台 ID。2 项替身检查不同配方位置、类别和输入；不声称已在 REI 中复现或验证显示问题。 |
| LR 资源 | 在一个 `AddClientReloadListenersEvent` 入口先注册 TaCZ、后注册 LR 三种 display，并为模型、动画、脚本到每个 display 声明 9 条依赖。消耗品动画 context 继承共享 Lua 查询；服务器索引安装后刷新创造栏，同时保留实际玩家 operator 权限。监听器及数据管理器以替身测依赖、顺序和查询，不代表真实资源加载、界面或权限实测。 |
| LR 同步 | LR 索引与冷却 S2C 在入队前记录来源 `Connection`，执行时核对当前玩家连接对象和 `isConnected()`；旧连接及断开后的排队消息不应修改新玩家。集成服务器保留共享索引但仍刷新创造栏。8 项 LR 同步替身契约不运行真实网络或事件队列。 |
| 实体数据身份 | `DataHolderCapabilityProvider` 使用 Guava `MapMaker.weakKeys()`：同网络 ID 的不同实体不再共享 provider。两项合成实体测试的修前反例先失败、修改后通过；合成 `MapMaker` 为**强引用身份表**，不测真实 Guava 弱键 GC。新增正式 JUnit 用未构造的真实 `ArmorStand` 只测 ID/equality 和真实 Guava map；它不加入世界，不能证明实体生命周期或持久化，正式构建结果须单独报告。 |
| LR 玩家状态 | 冷却/战斗四张表改用弱身份键，server Clone 清理旧玩家、登出清理 server 状态，客户端实体离开及本地玩家/世界切换清旧身份和旧世界，保留提前创建的新对象状态。11 项替身生命周期契约覆盖同 ID、两端、远端离开和切世界。值本身强引用玩家，弱键本身不能防止泄漏；异常路径若绕过清理仍可能残留。真实 Guava、事件总线及多人时序待验。 |
| 目镜框 | `ScopeBodyRenderTypes` 的 ocular-ring 管线与姊妹一致，深度比较 always-pass 且不写深度。7 项 HAND 材质合成契约包含管线属性断言；无真实 Iris/GPU 验收。 |
| 转换条件 | Fabric 的根键 `fabric:load_conditions` 和 `condition` 判别格式不能当作 Forge 的 `conditions`/`type`。显式识别后保守拒绝：旧 `recipes/` 的受条件保护配方被记为 skipped，并在目标路径生成 `neoforge:never` 遮罩；其他已识别根条件阻止导出。旧 Forge 支持的条件仍转换并交给目标 codec 验证；不再伪称能翻译 Fabric 条件。 |
| 不透明数据 | 以前原样复制的未知 `data` 类文件，若无法解析或超过 16 MiB，继续原样保留并报告 `CONDITION_SCAN_SKIPPED`；`complete` **不表示条件安全**。已知目标资源的无效 JSON 仍阻止导出。8 项实际转换器合成包测试使用源码编译的 Gson 及 no-op codec/升级器、overlay、服务器替身，未执行真实目标 codec、真实数据修复器或加载。 |

测试清单和每组数量以 [`tests/isolated/README.md`](../../tests/isolated/README.md) 与 `SuiteLauncher` 为准。此前相关反例在修补前观察到失败，修补后对应替身通过；这不等价于游戏中已复现或已修复。

## API 和时序依据

- [MC 26.3 `Entity`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/world/entity/Entity.java) 的构造器从 level 分配 ID，`setId(int)` 可修改，`equals(Object)` / `hashCode()` 按 ID；[Guava `MapMaker#weakKeys()`](https://github.com/google/guava/blob/f06690fa3e874f65515e8fd338a74d636e2c792f/guava/src/com/google/common/collect/MapMaker.java) 文档规定键按身份比较。真实实体测试不能使用 `server.overworld()`：NeoForge [临时 JUnit 服务器](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/testframework/src/main/java/net/neoforged/testframework/junit/EphemeralTestServerProvider.java)没有 level；因此新测试反射 `Unsafe#allocateInstance` 并只读写 ID/进行 map 断言，不能调用未初始化实体的其他状态。
- NeoForge [`PlayerEvent.Clone#getOriginal()`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/event/entity/player/PlayerEvent.java)、`EntityLeaveLevelEvent#getLevel()/getEntity()`、`PlayerTickEvent.Pre` 分别提供旧玩家、离开世界与两逻辑侧 tick；[PlayerList 补丁](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/patches/net/minecraft/server/players/PlayerList.java.patch)及 `ServerPlayer#restoreFrom` 路径显示 Clone 早于重生完成。实际事件的模组组合和异常路径仍需游戏测。
- NeoForge [`SortedReloadListenerEvent#addDependency(Identifier, Identifier)`](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/event/SortedReloadListenerEvent.java) 要求两个 ID 已注册，参数依次为 prerequisite、dependent；本轮合成事件也在缺少 prerequisite 时失败。MC 的 prepare 可能并发，依赖用于排序 apply，不证明全链路不会读到其他未声明依赖。
- Controllable 上游固定源码 [`0541fd21`](https://github.com/MrCrayfish/Controllable/tree/0541fd21d842e422c5e08695f1ab27b326d885f6) 可核 `Controllable#getBindingRegistry/getController/getInputHandler`、`ButtonBinding#resetPressedState/isButtonDown/isUnbound/getButton`、`InputHandler#getActiveVirtualBinding` 和 `Controller#isButtonPressed/rumble`；Framework `0.13.27+26.3` 由该模组自行要求。源码和替身并未验证发布 jar 的实际解析、签名或 ABI。
- [Fabric 26.3 `ResourceConditions`](https://github.com/FabricMC/fabric/blob/45a89ffcc529960aec8fe52bb0b63b5da21eb50b/fabric-resource-conditions-api-v1/src/main/java/net/fabricmc/fabric/api/resource/conditions/v1/ResourceConditions.java) 定义根 `fabric:load_conditions`，单对象或数组；[Fabric 1.20.1](https://github.com/FabricMC/fabric/tree/a22a1bea304054623419fdfb6a62c39c29d2060c) 的根条件为数组。[Forge 1.20.1 条件](https://github.com/MinecraftForge/MinecraftForge/tree/c974df523e776da36f436433e8623307d433f381/src/main/java/net/minecraftforge/common/crafting/conditions)与 [NeoForge `ICondition`](https://github.com/neoforged/NeoForge/tree/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/common/conditions) 是不同 codec；源码对照不证明所有第三方自定义 data 均由 Fabric 扫描。

## 其他已查差异与未处理风险

- **网络**：两线多数旧 payload 名不同，例如 Fabric `tacz:s2c_sound` 与 NeoForge `tacz:server_sound`；前者实体 ID 用 VarInt，后者用固定 int。旧 NeoForge `server_sync_gun_pack` 保留此前 NBT type-key 格式，新压缩分块单独用 ordinal，扩展结构走可选通道协商。`GunDraw` 与可空合成内容使用 `ItemStack.OPTIONAL_STREAM_CODEC`，其他事件仍须按其非空前提验证。没有做真实旧版客户端/服务端兼容或 Fabric↔NeoForge 跨加载器联机，不能把类似类名当作协议互通。
- **版本/overlay**：`GunPackVersions` 用本线 Fabric 风格谓词移植，Minecraft 主版本不匹配为警告后尝试 overlay；`GunPackOverlayResolver` 在目录和 ZIP 下按版本选择层并由单一 owner 关闭 ZIP，当前检查不证明所有第三方包、热重载和并发关闭正确。姊妹显式在枪包目录读取 `tacz-pre.toml`，本线用 NeoForge `ModConfig.Type.STARTUP` 注册配置，路径/旧配置迁移差异和加载顺序未在真实实例验证。
- **工作台结果**：本线 `GunSmithTableResultSerializer` 的 gun/ammo/attachment `group` 按配方书分组处理，仅 custom 作为 tab override，且本线对多种 custom item JSON 形状做归一；这不是固定姊妹的逐字逻辑。现有合成与旧 CI 仅覆盖部分形状，完整第三方包显示、返回物品和同步待验。
- **同步持久化**：`SyncedDataKey.saveToFile()` 所暗示的实际持久化在本线未实现；当前内置键未启用它。固定姊妹 provider 有 NBT 读写方法，但未发现仓内内部调用；NeoForge [attachment 实现](https://github.com/neoforged/NeoForge/blob/4dfee609dfebecf1200c29d5ef34674714955fb4/src/main/java/net/neoforged/neoforge/attachment/AttachmentHolder.java)仅序列化注册时带 serializer 的 attachment，不能据此断言本线 provider 已存盘。dirty 标记覆盖与 Clone 浅复制也和姊妹相同，尚未证明其对第三方键安全。
- **资源与独有路径**：抽查 9 份 JSON 去注释后等价，三语言未见姊妹 core/ammo-query 键缺失；默认包四份不同 Lua 主要是弹药转移和时间参数防护，不能据此认定其余资源均等价。姊妹 `FeatureRenderer` 入口及 `aimingSwayScale` 未发现仓内调用；本线 KubeJS 桥未实现，固定姊妹也将其源码排除构建。单独出现的类不能仅因加载器不同就自动判为无用。
- **Mixin 与渲染**：已针对部分 Iris、跨维度及资源路径做静态或合成目标检查，未逐一证实所有运行时目标、优先级及第三方版本；GPU、真实光影、帧间资源寿命和完整专服类加载均待验。

## 本地复验（2026-12-03）

- `scripts/run_isolated_tests.py --with-static --converter-gson-classpath <classes>`：**410 PASS、0 skipped，另有 5 个既有 XFAIL**；其中默认 402，显式 converter 8。已知失败不计入通过；严格模式预期非零。9 个 JUnit/ASM/support jar 在执行前按固定 SHA-512 校验；使用 `jdk4py` 25.0.5.1 运行时和从 npm 包提取的 javac 25.0.5 类，校验 PyPI/npm 元数据散列但非完整 JDK。
- 本次 Gson 是从 [2.13.2 源码提交 `686fad78`](https://github.com/google/gson/commit/686fad782d969d8f15c7581a5435a208b810caa7) 用临时注解/版本常量编译的 **unverified classes 目录**，不是 Maven 发布 jar。可选 runner 对提供的官方 jar 要求 SHA-256 `dd0ce1b55a3ed2080cb70f9c655850cda86c206862310009dcb5e5c95265a5e0`；该值由 [Kotlin](https://github.com/JetBrains/kotlin/blob/5425c10739d7b14f00825c6ddb74cfcc14c22334/gradle/verification-metadata.xml) 与 [OpenSearch](https://github.com/opensearch-project/OpenSearch/blob/391f7a2ae7a00f871326a96a57be0bea3c3efdac/gradle/verification-metadata.xml) 清单交叉记录。本地未取得官方 jar，不声称已验证其内容。
- `scripts/test_isolated_runner.py` 15/15、`scripts/test_release_jar.py` 13/13、`scripts/test_ci_logging.py` 12/12，`scripts/check_release_consistency.sh --strict` 和 `git diff --check` 通过。release-jar 单测使用合成 jar，不是生产构件审计。
- `--with-static` 另执行 block/recipe 基线及变异 20/20、同步接线 30/30、标签合成契约 6/6、清单工具 5/5、热像静态 4/4 和严格版本门禁。它们不是实际资源重载。

这些结果不包括完整 Gradle 构建、官方 NeoForge codec/实体正式测试、真实 Controllable/REI jar、游戏、多人或 GPU；实际 CI 运行须按提交另行核对，历史 CI 不覆盖本候选。后续按 `docs/DEDICATED_SERVER_TEST.md` 做当前构件 L0–L3、L2.5，另测同 ID 重生/两端、LR 断连与换世界、手柄仲裁及 GPU 光影遮挡矩阵。
