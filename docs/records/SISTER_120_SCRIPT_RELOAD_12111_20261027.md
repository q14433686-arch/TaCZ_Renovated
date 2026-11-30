# 姊妹 1.2：脚本装填守恒与旧内置枪包卸弹开关

固定语义供体为 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9)。此批在[快捷卸弹](SISTER_120_QUICK_UNLOAD_12111_20261027.md)之后补安全装填，**不是完整默认枪包或配件/变体移植**。

## 改动

- `ModernKineticGunScriptAPI` 新增供 Lua 调用的 `loadMagazineFromReserve(requested)`（返回实际插入数）与 `loadChamberFromReserve()`（返回是否装入一发）。它们先检查可用容量和枪膛状态，再按来源实际供应量装填；不开枪膛的开膛枪和背包直读拒绝相应转移。创造或无限换弹不扣备弹。来源的 `hasAmmo` 只是提示，不能证明后续 `consumeAmmo` 必然成功。
- 内置 `hk_mk23`、`kar98`、`m1014`、`spas_12` 脚本按供体改用上述结算并处理空缓存；旧 `m870_gun_logic` 相应改为按实际消耗装填（此批未切换到供体的换弹内卸弹示例）；`xmag_reload_logic` 用有限转移并跳过开膛枪膛。Lua 脚本传入新 API 的调用语义在两侧相同，未引入 Fabric 接口。
- Java 默认弹匣/手动换弹也使用同一有限转移；燃料和背包直读分支保留原逻辑。`putAmmoInMagazine` 在超容量或负数状态不抹掉已有弹数，避免整数加法溢出。虚拟备弹的非正请求及负数库存不再通过负数提取增加备弹。既有 `putAmmoInMagazine` 返回值仍是**溢出数**；新 `loadMagazineFromReserve` 返回的是**成功插入数**。
- 在本分支原有 54 条内置枪数据中，对 24 条脚本枪添加供体声明的 `allow_ammo_unload`。其中 23 条使用上述受测脚本，`db_short` 只有射击脚本，使用 Java 默认换弹。非脚本枪仍按原能力规则判断；无限、燃料及背包直读仍不提供快捷卸弹。这不是导入供体新增枪、模型、动画、完整资源包或其扩展配件 schema。
- 此批没有对任意第三方脚本做自动 opt-in。声明 opt-in 的外部枪包负责保证自身其他装填与 Lua 路径不凭空产生可退还的实弹；addon 源必须遵守既有的「不得修改枪栈」合同。若外部源违反合同、在扣除后改写枪容量或 setter 失败，通用框架无法保证跨 addon 回滚。

## 验证

- Java 21 JRE + ECJ，生产 `ModernKineticGunItem` 与 `ModernKineticGunScriptAPI` 通过真实 LuaJ 加载本仓内置 Lua 和 23 条枪数据：空仓/战术、0/2/充足备弹、会部分供应的来源桩、虚拟备弹、创造模式、大跳 tick、开膛及 `spas_12`/`hk_mk23` 另一射击模式、`kar98` 有/无瞄具路径，检查装入与扣除守恒；另测 `db_short` 的生产 Java 换弹回退、超容量、无效数量和无限供弹。测试源从本地实际枪数据取参数，不是真实游戏物品或资源管理器。
- 同一测试用真实 LuaJ 调生产枪类的 `unload_ammo` 函数与生产脚本 API，验证函数优先、缺省回退、无效函数、参数限制及客户端/能力/供弹拒绝；枪结算与玩家、来源、资源索引仍是桩，独立的生产结算/来源测试也已重跑。并未运行真实网络。
- 使用从 [SpongePowered Mixin `releases/0.8.7` 源码](https://github.com/SpongePowered/Mixin/tree/4053421aa10aaac6127d969028a29c94fe3054f6)编译的 transformer，将**生产** `LocalPlayerMixin` 应用到模拟的玩家子类（其父类已有同名 common 卸弹方法），验证接口分派进入客户端动作、tick 锁及 respawn 重置。`WrapOperation` 为编译用桩，没有运行 MixinExtras 转换；目标也不是实际 Minecraft/NeoForge 类。该测试与真实 LuaJ 测试均挂入 Gradle `check`，最终构建状态以本批对应 CI 为准。
- 各项游戏逻辑和音频设备、真实 Mixin 装载、联机频道协商、外部 addon、实际模型动画仍需游戏内验证。`hasAmmo` 的虚假可用性、切换来源与违规 addon 仍可能造成客户端预测和服务器表现不同。
