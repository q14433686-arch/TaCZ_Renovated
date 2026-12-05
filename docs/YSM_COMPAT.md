# Yes Steve Model / TaCZ（NeoForge 26.3）

**状态：源码接口已接线，候选曾通过 CI `compileJava`，但完整构建尚未通过，未验证发布构件或与 YSM 进游戏联调。** 本页不是兼容性 PASS。

## 目前两侧

本线在 `com.tacz.guns.compat.ysm.YsmCompat` 提供读枪械 ID、类别、开火模式与
射击/瞄准/换弹/近战/切枪状态的方法，及可选的第一人称枪械归属握手。它从本仓历史
NeoForge 实现适配到 26.3：使用 `ModList.isLoaded("yes_steve_model")`，第一人称
调用点是 `FirstPersonHandsAndItemsRendererMixin`，超时清理接在
`ClientTickEvent.Post` 和登出事件上。不直接依赖或修改 YSM。

本仓 `IGunOperator.fromLivingEntity` 已对未实现接口的实体返回 NoOp；门面自身也做
类型检查。部分索引查询与本地冷却读取的异常会返回中性值并限次记日志；不保证第三方
`IGun`、实体或操作接口的所有异常都被吞掉。`beginSelfFlashPass` / `endSelfFlashPass`
只是成对设置两个公开的 self 标志，不保存嵌套调用的旧值，调用者必须保证配对。

此前“YSM 26.3 仅有 TaCZ 存根”的历史说明已经过时。2026-12-03 核对
[ModernYSM `port/26.3` 的 `61cbf45c`](https://github.com/hongshaoluobotou/ModernYSM/tree/61cbf45ca4767d076bb936d8013c2e0c89445af7)：
[NeoForge 源集](https://github.com/hongshaoluobotou/ModernYSM/blob/61cbf45ca4767d076bb936d8013c2e0c89445af7/neoforge/build.gradle)
选择 common 里的 TaCZ 实现；[TacCompat](https://github.com/hongshaoluobotou/ModernYSM/blob/61cbf45ca4767d076bb936d8013c2e0c89445af7/common/src/main/java/rip/ysm/compat/gun/tacz/TacCompat.java)
通过 [TaczAccess](https://github.com/hongshaoluobotou/ModernYSM/blob/61cbf45ca4767d076bb936d8013c2e0c89445af7/common/src/main/java/com/elfmcys/yesstevemodel/client/compat/tacz/TaczAccess.java)
**反射 TaCZ 原有公开 API，而不是调用本门面**；其
[TaczRenderScope](https://github.com/hongshaoluobotou/ModernYSM/blob/61cbf45ca4767d076bb936d8013c2e0c89445af7/common/src/main/java/com/elfmcys/yesstevemodel/client/compat/tacz/TaczRenderScope.java)
反射 self/main-hand 字段并成对恢复。源码还包含第一人称手臂注入。这些是固定源码快照，
不是已验证的发布 jar 或两模组实机结果；不能断言当前安装版本是否有动画或调用握手。

YSM 源码的 [离线 ABI 清单](https://github.com/hongshaoluobotou/ModernYSM/blob/61cbf45ca4767d076bb936d8013c2e0c89445af7/common/src/regressionTest/java/com/elfmcys/yesstevemodel/client/compat/tacz/TaczApiContractTest.java)
要求 `IGun#getGunId/getFireMode`、`IGunOperator` 的五个状态 getter、
`IClientPlayerGunOperator#getClientShootCoolDown`、`ReloadState#getCountDown`、
`CommonGunIndex#getType`、`TimelessAPI#getCommonGunIndex`。本仓源码存在这些签名；
尚未对最终发布 jar 运行其 ABI 测试。

## 显式握手（可选）

只有 YSM 模组存在、`YsmCompat` 配置为 true 且外部调用方主动声明时才生效；不因
“装了 YSM”而自动隐藏枪。26.3 TaCZ 渲染入口仅对 `IGun` 视模让出提交，不会因此
隐藏其他 LRTactical 动画物品。

```java
YsmCompat.setExternalGunRender(true);
try {
    // 外部渲染器在自己的 pass 中提交这把枪
} finally {
    YsmCompat.setExternalGunRender(false);
}
```

客户端 tick 结束和登出清理是防止永久残留的兜底，不是帧边界；一个 tick 可以跨多帧，
因此绝不能省略 `finally`。此布尔握手不支持嵌套作用域。已检查的 YSM 快照使用自身的
反射实现，没有证明会调用这个握手；是否需要该握手取决于实际第一人称渲染路径。

## 验收仍需

- 真实 Gradle build / 产物 ABI：使用实际 26.3 NeoForge/YSM 构件检查 API 和类加载。
- YSM 有/无、握手有/无、配置 on/off、脱手和多帧、切服/登出、枪与非枪视模；
  双枪、漏绘、手臂/枪口火光/抛壳的恢复必须实际观察。
- 本地与远端玩家的持枪、开火、瞄准、换弹、近战、切枪和第三人称挂枪；带 Iris/PIP
  时单独验证。静态源码检查和隔离替身不证明 mixin 应用、GPU 或跨模组行为。
