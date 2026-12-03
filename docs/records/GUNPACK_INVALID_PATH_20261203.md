# 26.3 枪包非法资源路径导致数据包加载失败（2026-12-03）

## 现象与范围

用户提供的客户端日志显示，进入世界时枚举旧枪包配方触发
`IdentifierException: Non [a-z0-9/._-] character in path of location: ww:recipes/bayonet_m1930 - Copy.json`。
调用链是 `GunPackPathResources.listResources` →
`DelegatingPackResources.listLegacyVanillaRecipes` → Minecraft 数据包加载；文件名中的空格和大写字母均不符合资源 ID 规则。
日志另外出现语言文件修补、缺失音频和显卡 workaround 提示，不能据此把本次异常归因于它们。
日志没有证明这个非法配方属于哪个具体 ZIP：同一 `ww` 命名空间可以由多个包提供。
不保存或提交用户的完整日志与个人路径。

## 26.3 API 证据与实现

- [Minecraft 26.3 `Identifier`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/resources/Identifier.java)：
  `Identifier#fromNamespaceAndPath(String, String): Identifier` 对非法输入抛出异常；
  `Identifier#tryBuild(String, String): @Nullable Identifier` 验证 namespace/path，失败返回 null；
  `Identifier#isValidNamespace(String): boolean` 检查字符并拒绝 `..`。其字符检查允许空串和 `.`，
  但二者无法作为枪包 namespace 的子目录，因此本实现额外拒绝它们。
- [Minecraft 26.3 `PathPackResources#listPath(String, Path, List<String>, ResourceOutput)` 和 `#getNamespaces(Path)`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/server/packs/PathPackResources.java)
  分别使用 `tryBuild` 跳过非法路径、验证 namespace。这里保留本线自己的文件系统与旧配方代理，
  不把文件变小写、不自动重命名、不删除或覆盖，也不捕获下游输出回调抛出的异常。
- [Minecraft 26.3 `MultiPackResourceManager`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/server/packs/resources/MultiPackResourceManager.java)
  从 `getNamespaces` 构建资源管理器，`listResources` 委托给 namespace manager；本仓 `DelegatingPackResources`
  将 `recipe/` 额外映射到旧 `recipes/`。非法路径在进入这个映射之前被跳过，其余可用文件仍可枚举。
- [Minecraft 26.3 `FileUtil#isValidPathSegment(String): boolean`](https://github.com/0khs/minecraft_source_26.3/blob/74720c2890f22942b72d7d84958eff1b3f72b95b/net/minecraft/util/FileUtil.java)
  拒绝 `.`、`..` 和非法字符；枚举前据此拒绝非法目录参数，保留空前缀列出整个 namespace 的行为。
- [OpenJDK 25 `ZipPath`](https://github.com/openjdk/jdk/blob/jdk-25%2B36/src/jdk.zipfs/share/classes/jdk/nio/zipfs/ZipPath.java)
  的 `relativize` 会对结果调用路径归一化，而归一化会把 `\` 改成 `/`；`getFileName` 保留原始片段。
  因此逐层用 `getFileName` / `getParent` 取原始片段、以 `/` 拼接，再验证 ID；namespace 也用原始目录名。
  字面的反斜杠不会被当作目录分隔符，更不会抢占合法条目。

`GunPackPathResources` 的 WARN 带 `[GunPackResources]`、资源类型相对路径、枪包显示名、id 和层根路径，
以便区分同 namespace 的多个目录/ZIP/overlay。服务端 data 根缺失时回退客户端 namespace 的原有行为保持不变。

跳过非法路径是容错，不代表那一条资源已修复：配方、模型等可能因此缺失。需要的资源应先备份，再由包维护者
改成唯一合法名称并核对所有引用；若确为重复副本，可移出枪包。不要自动覆盖同名的合法文件。

## 验证边界

- 已新增 `GunPackInvalidPathTest`：目录及无显式目录条目的 ZIP、基础层/overlay/另一枪包、非法文件与目录名、
  非法 namespace、客户端资产、旧配方 `recipes/` 到 `recipe/`、当前配方优先、嵌套目录、原始文件不变、
  服务器 namespace 回退和输出回调异常传播。测试调用真实 `MultiPackResourceManager`，但不启动世界。
- 沙箱以实际 `GunPackPathResources` 和 Minecraft/日志替身做定向冒烟：修改前同名路径抛异常，修改后目录和 ZIP
  的合法文件、告警、namespace 过滤、回退和输出异常传播通过。替身结果不等于正式 Gradle/NeoForge 测试。
- [首次 CI（`5a43b48`）](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47153494178)
  完成 Java 编译、正式 JUnit 116 项中 115 项通过；ZIP 中字面反斜杠被 `ZipPath.relativize` 转成 `/`，
  新增测试的 ZIP 场景失败，故构建失败且没有上传 jar。之后改为按原始片段拼接，并增加非法与合法路径冲突检查。
- [`d95742f` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47154860974) 的 compile-check、
  consistency 和隔离任务成功；完整构建在 Gradle 配置阶段下载 Gson POM 时遇 Maven Central HTTP 429，
  没有运行正式 JUnit、没有上传 jar。尝试重跑时当前 GitHub 集成缺少 `actions:write` 权限（403）；
  追加不同 namespace 的回归覆盖并以新提交重新触发 CI。
- [`1cdf554` CI](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/47155627278) 完整 build 成功；
  正式 JUnit **116/116**、0 失败/跳过，其中本次 `GunPackInvalidPathTest` **8/8**；compile-check、
  consistency 和隔离任务也成功。CI 在上传前核对了真实 jar 的版本、mixin、4,176 个默认包文件、
  许可证文本与 3 个嵌入依赖的指定内容。
- 该运行上传的 artifact 为 `TaCZ-Renovated-26.3-1cdf554e4955a76d3692db50deeece98ce73a6ce`
  （ID `15749459244`，14 天有效）；其中 `tacz-1.2.0+neoforge.26.3.R1.jar` 上传前的 SHA-256 为
  `010756f31803d5e77e8a4a13071317534e461697e24b3d39df0179d4d6fa3592`。沙箱未独立下载/复核上传后的文件；
  下载者可据此校验 jar（GitHub 显示的 artifact ZIP 摘要不是这个 jar 摘要）。
- CI 使用 NeoForge `26.3.0.51-beta`，不是用户日志中的 `26.3.0.99` 实机；测试不启动用户世界。
  重新进世界仍待验证，其他坏资源或其他模组问题仍可能存在。
