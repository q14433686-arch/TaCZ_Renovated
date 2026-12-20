# 26.2 NeoForge：已有 1.2.0 候选的增量全量审计教程

> **状态：目标已有未发布的 1.2.0 源码候选，本次尚未对其实施或验收。**
> 这里的“全量”是三棵树全部功能、资源与目标独有修复都有处置，不是把 26.3 覆盖过去，
> 更不是从头重复移植。先读[共用手册](README.md)。

## 1. 固定三方起点

| 角色 | 固定源码快照 | 起点 |
|---|---|---|
| 目标 NeoForge | [`adced5f143bf95687c04678cc52e21a0f1097217`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/adced5f143bf95687c04678cc52e21a0f1097217) | MC 26.2、NeoForge 26.2.0.64、Java 25、Gradle 9.2.1、ModDevGradle 2.0.144；**未发布** `1.2.0+neoforge.26.2.R1`。已有 overlay、分片、卸弹和可注册弹源。 |
| NeoForge 26.3 | [`6c5ddd3cf0e6197b90e978580f0015f427270980`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/6c5ddd3cf0e6197b90e978580f0015f427270980) | 后续未发布候选，含新增 LR/HUD/事件与 26.3 专属渲染适配。 |
| 对应 Fabric 姊妹 | [`0fcc64e3749d9d9d9846c2d90e327cd865d23d69`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/0fcc64e3749d9d9d9846c2d90e327cd865d23d69) | 仓库 `main` 的 26.2 快照；MC 26.2、Java 25、Loader 0.19.3、Fabric API 0.155.2+26.2，源码 `1.2.0+fabric.26.2.R1`。 |

重新核查 HEAD 后，按[全树账本](README.md#1-生成三方全树账本不漏同字节和单侧路径)执行：

```bash
export TARGET_SHA=adced5f143bf95687c04678cc52e21a0f1097217
export SISTER_SHA=0fcc64e3749d9d9d9846c2d90e327cd865d23d69
```

目标对姊妹按相同 / 不同 / 仅目标 / 仅姊妹计：Java `349 / 495 / 69 / 444`，主资源
`4576 / 47 / 12 / 148`；两者固定树均无独立 LR 资源根。目标对 26.3 NeoForge：Java
`482 / 407 / 24 / 350`，主资源 `4550 / 76 / 9 / 158`。这些只是路径与 blob，非功能
或验收计数；目标主默认包 4,185 个物理文件也不等于有效索引。姊妹较早快照缺 26.3 后续
`Backstab` / `FlashShieldItem` 和独立 LR 资源：同时对照 26.3 逐项决策，不能因为旧姊妹
缺席就遗漏新增内容，也不能忽视本线独有文件。

## 2. 增量审计与实施顺序

1. **先做现状回归。** 保持 26.2 的构建、网络协议、事件、旧世界、mask 和可选集成；
   冻结已存在的枪包加载、`GunPackOverlayResolver`、`GunAmmoUnloadHelper`、库存/卸弹、
   两种 reload、测试与生产 jar。逐个比较目标已实现、26.3 后续修正和同版本姊妹语义，
   标 `target-preserved`/`ported`/`blocked`，不再整体搬一次 1.2.0。
2. **枪包和同步差量。** 盘点默认包差异、额外 9 项目标独有物理路径、转换规则、目录/
   ZIP 优先级、配方、分片与旧协议；姊妹转换器 `TARGET="26.2"`、`OVERLAY="compat_26_2"`，
   默认包谓词 `[26.2]`。保持目标 metadata，不把 26.3 的版本或协议直接盖上。测试损坏
   资源、部分/重复/超限/乱序分片、旧连接与换服，确认服务端权威和完整接收才替换索引。
3. **Transfer/弹源和 Lua 差量。** 固定目标 [`AmmoSourceRegistry`](https://github.com/q14433686-arch/TaCZ_Renovated/blob/adced5f143bf95687c04678cc52e21a0f1097217/src/main/java/com/tacz/guns/api/item/ammo/AmmoSourceRegistry.java)
   已有 `ResourceHandler<ItemResource>`、provider 注册、退款快照和显式 `AmmoBoxSlotHandler`
   替换契约；保留其旧 addon 二进制兼容，不把它误判为空实现。比较 26.3 对占用枪膛、
   缩容、FUEL、INVENTORY、无限动画/重生和四份默认 Lua 的后续处理。实际槽/组件替换、
   容量变化、取消、第三方 provider 和退款重入必须测；五个 26.3 XFAIL 不等于本线已修。
4. **内容、LR、HUD 和可选集成。** 在现有目标功能上增量审显示柜/弹药库/工作台全链、
   配方书和 JEI/REI 刷新；再审新 LR 的事件/盾牌/背刺、连接版本/来源、粒子/声音、
   PAL 与输入。单独记录目标已有逻辑及它与 26.3/姊妹的差异，不用类型名相同替代语义对照。
   新 LR ARR 资源和四份 Lua 的权利未确认前应 blocked；HUD3 回退前备份用户视角配置。
5. **保留 26.2 渲染结构。** 它使用目镜 mask/PIP 与 Feature Rendering；对照本线姊妹的
   `ScopeMaskRenderer`、`ScopePipRenderer` 和目标渲染阶段来移植行为，不复制 26.3
   RenderPearl、Screen/GUI wrapper 或 Iris phase descriptor。比较目标既有 GUI/世界重入、
   mesh、材质、眼镜遮挡及粒子/光照 extract→submit；取证目标字节码与 GPU 实机，热像
   实验和共享世界状态的风险未解决不能写修复。

## 3. 目标 API、现有测试与新增门禁

- 目标源码 `AmmoSourceRegistry#hasAmmo(ResourceHandler<ItemResource>, ItemStack): boolean`
  在泛型擦除下预期 descriptor 为
  `(Lnet/neoforged/neoforge/transfer/ResourceHandler;Lnet/minecraft/world/item/ItemStack;)Z`。
  这是目标项目源码推导，不是已实查的发布 class；对本线产物和 NeoForge 26.2.0.64
  实际解析构件分别用 `javap -p -s` 核验，再记录事务、组件与回调生命周期。26.3 同名类
  或 NeoForge 源码 tip 均不是该构件 ABI 的替代。
- 固定目标 `check` 已接多项专用 JavaExec：`gunPackVersionPredicateTest`、
  `gunPackLayersTest`、`gunPackSyncTest`、`gunPackWireTest`、`sisterAmmoProviderTest`、
  `sisterAmmoLegacyBinaryTest`、`sisterAmmoRefitTest`、`sisterAmmoUnloadSettlementTest`、
  `sisterAmmoUnloadPayloadTest`、`sisterLuaAmmoTest`、`sisterRenderPolicyTest` 等。先看
  `./gradlew tasks --all` 和 `check` 全依赖，不删旧任务；对新增功能补失败反例与变异测试。
- 该快照已有正式 `OemItemComponentTest`，`verifyOemComponentTestResults` 要求指定
  三个用例执行且无 skipped/failure/error。运行 JDK 25 `./gradlew clean build --console=plain
  --stacktrace --no-daemon`，检查此报告**和所有**其他测试 XML；该任务只守 OEM，不能
  代表其余集成已测。适配 26.3 的隔离/资源/jar 审计时不得降低既有测试门槛。
- 固定工作流为 `.github/workflows/build.yml`、`compile-check.yml`、`consistency.yml`；
  build/compile 会忽略纯文档，且旧 build 可向 `arena/**` 回写日志。确认最终 HEAD 没被
  改变、PR 虚拟 merge 和真实 SHA 及每个 run；按[共用矩阵](README.md#4-每条线自己的-ci真实-jar-和人工验收)
  记录真实生产 jar、专服双客户端、可选 Mod、GPU 和授权，不能继承 26.3 的 192/192。

**回执：**目标基线/最终 SHA、26.3 和 Fabric SHA、三方全量清单、保留的 26.2 修复、
增量 API 与测试、CI 和 jar、旧档及多人/GPU、许可和所有 OPEN。
