# 虚拟默认配件：NeoForge 注册表与真实物品组件测试

## 测试设计与来源

- 使用 ModDevGradle 的 [`neoForge.unitTest.enable()` / `testedMod`](https://github.com/neoforged/ModDevGradle/blob/7002c31def/src/main/java/net/neoforged/moddevgradle/dsl/UnitTest.java) 将 JUnit 测试作为 `tacz` 模组载入；[配置示例](https://github.com/neoforged/ModDevGradle/blob/7002c31def/README.md#unit-testing-with-junit)。NeoForge 的 [`JUnitMain#bootstrap`](https://github.com/neoforged/NeoForge/blob/0753a6a7dd9ed0bafc5441142206f33618f031b3/src/main/java/net/neoforged/neoforge/junit/JUnitMain.java) 调用 `SharedConstants.tryDetectVersion()`、`Bootstrap.bootStrap()` 和服务端模组加载。
- [`ItemStack#OPTIONAL_CODEC`、`copy()`、`matches(ItemStack, ItemStack)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/world/item/ItemStack.java) 及 [`CompoundTag#putInt(String,int)` / `getIntOr(String,int)`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/nbt/CompoundTag.java) 的源码签名已核对。
- `src/test/java/com/tacz/guns/integration/OemItemComponentTest.java` 使用 NeoForge 注册的生产枪和配件、生产 `ItemNbtUtils` 与 Minecraft 组件 codec，检查标记件装进枪、复制、枪与嵌套配件的编解码、空栈，以及配件 custom-data 修改后标记保留；同时调用创造物品列表和枪匠台原始枪械结果，检查实体配方覆盖。
- 测试以生产 JSON 解析器建立最小内存资源索引，通过 `CommonNetworkCache` 直接注入；它**不走 v1 网络门控、资源重载、游戏世界或 GUI**。fixture 启动前确认没有活动的服务端资源管理器，测试后清空缓存。这是受控测试数据，不代表生产协议允许传输扩展 OEM。

## 验证状态与边界

本沙箱缺完整 Gradle/JDK 依赖并不能运行 NeoForge bootstrap；测试的真实组件执行与完整构建需以该批 GitHub Actions 结果为准。即使该测试通过，也不覆盖真实客户端创造栏显示、枪匠台交易、联机握手、世界保存文件和第三方 addon。
