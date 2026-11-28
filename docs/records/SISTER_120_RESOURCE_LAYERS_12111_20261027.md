# 姊妹 1.2 更新：枪包覆盖层适配记录（施工中）

- 参照 Fabric 1.21.11 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9)，本线基线 `aac343af891858589eaea69bbefc413c0f2b1977`。此记录只覆盖本批资源加载，**不是完整 1.2 移植验收**。
- 用户已允许本任务后续升级至 `1.2.0+neoforge...` 并同步更新固定版本规则与文档；本批仍保持当前 1.1.8 版本，不伪造 1.2 供枪包依赖检查，也不自动发布。

## 行为与兼容性边界

1. `gunpack.meta.json` 可声明按 Minecraft 版本选择的 `overlays.entries`。按包路径排序；一个包中后声明、匹配的覆盖层优先于先前层，再优先于该包基础层。不同包顺序保持确定。目录和 ZIP 都使用独立层与独立打开生命周期；`Pack.readMetaAndCreate` 的元数据探针不能关闭资源管理器正在使用的 ZIP。
2. 数据层的旧目录名映射至新版目录；旧 `recipes/` 里只有已识别的原版配方映射到 `recipe/`，TACZ 工作台配方留在原路径。原版配方的旧材料复用本线 `RecipeCompat.normalizeLegacyIngredient`；旧结果 NBT 经本线 `CraftingHelper` 转为 `minecraft:custom_data`，与已有现代组件深合并（现代值优先）。当前 `recipe/` 中的旧原版结果同样处理。未知类型及解析失败文件保持原样并由正常加载流程报告。旧路由内可识别的原版类型扩展至冶炼、切石及锻造等。
3. `listResources` 与 `getResource` 对同一 ID 返回同一获胜资源。工作台过滤器跨不同枪包累加、一个包只取该包获胜覆盖层；附件 tag 跨包及同包层累加并去重。空白名单序列化后仍表示不限制；无效的非空白名单不会在同步时变成允许所有配方。损坏的语言文件在内存中尽量恢复可用的顶层条目，不修改原始文件。
4. 元数据中的模组依赖检查使用真实 NeoForge `ModList` 版本，不用 TaCZ 版本伪装成要求的 1.2；保留本线原先对内置 `lrtactical` 的 `0.3.0` 映射，**不因此宣称外部 LR 枪包兼容**。与供体一致，新的 `gunpack.meta.json` 中 Minecraft 版本不匹配只作警告（并尝试匹配覆盖层），其他模组依赖仍为硬约束；旧 `pack.json` 的 Minecraft 依赖仍为硬约束。客户端/服务端的可见转换提示尚未接线，本批只有日志和待使用的告警列表。
5. 版本谓词支持 Fabric 风格精确版本、范围合取及通配符，并支持 Maven 区间与区间并集；忽略语义版本 `+` 构建元数据。**有意的兼容性变化**：旧本线把 Maven 裸版本作为推荐版本，并由 `containsVersion` 当作无限制（参见 [Maven 3.9.11 `VersionRange#createFromVersionSpec` 与 `containsVersion`](https://github.com/apache/maven/blob/maven-3.9.11/maven-artifact/src/main/java/org/apache/maven/artifact/versioning/VersionRange.java)）；此处按供体 Fabric 谓词把裸版本视作精确要求。曾依赖旧宽松行为的枪包可能被拒绝，作者应显式写 `>=...`、区间或 `*`。非语义版本不猜测顺序，非法范围不视为兼容。1.1.8 仍不满足 `>=1.2`。
6. 覆盖层目录名和 ZIP 原始路径经校验。目录覆盖层拒绝符号链接：Minecraft 的路径包对链接文件的单项查询和枚举处理不同，此安全限制比供体更严格；基础层维持原有路径策略。

## API 证据

- 目标版本的公开 1.21.11 反编译 [`PathPackResources(PackLocationInfo, Path)`、`listResources`、`getResource`、`close`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/server/packs/PathPackResources.java) 及 [`PackResources#location` / `packId`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/server/packs/PackResources.java)。该第三方反编译用于签名核对，不替代本线编译及游戏验证。
- 同版本 [`Pack#readPackMetadata` / `Pack#open` 与 `Pack.ResourcesSupplier#openPrimary` / `openFull`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/server/packs/repository/Pack.java) 显示元数据探针与完整资源有不同打开/关闭生命周期；[`WorldVersion#name()`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/WorldVersion.java) 用作覆盖层 Minecraft 版本。`NbtOps.INSTANCE`、`JsonOps.INSTANCE` 和 `CraftingHelper#getNBT(JsonElement)` 均是本线既有类型/路径；本批尚需 CI 检查组合调用。
- 谓词的比较约束核对 Fabric Loader [`VersionPredicateParser`](https://github.com/FabricMC/fabric-loader/blob/master/src/main/java/net/fabricmc/loader/impl/util/version/VersionPredicateParser.java) 和 [`VersionComparisonOperator`](https://github.com/FabricMC/fabric-loader/blob/master/src/main/java/net/fabricmc/loader/api/metadata/version/VersionComparisonOperator.java)；这些链接是 master，不声称固定版本字节级一致。ZIP 挂载使用 JDK `FileSystems.newFileSystem(Path, Map)`，每次完整打开拥有自己的挂载。

## 验证与仍缺项目

- 独立 Java 21 运行时 + Eclipse 编译器编译生产版本谓词、加载器、覆盖层、过滤器、语言修复、配方转换及其最小桩；真实 JDK ZIP 文件系统覆盖目录/压缩包、同时打开与关闭、路径拒绝、覆盖次序、过滤器及附件 tag 合并、旧目录别名、配方及语言修复、元数据检查；两项测试已挂入 Gradle `check`。
- 这些是生产逻辑 + Minecraft/NeoForge 桩测试。桩中的 NBT 只模拟 JSON 对象，**不验证真实 SNBT/codec**；也未启动游戏、真实资源 reload、联机、JEI/REI 或 Carry On。完整构建以本线后续 GitHub Actions 为准。
- 默认 1.2 枪包资源、可见转换提示、实际转换命令、网络分片及各项 1.2 新消费者尚未完成；此批不是全量移植。
