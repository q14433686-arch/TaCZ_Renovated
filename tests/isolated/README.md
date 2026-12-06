# 隔离契约测试（26.2 线，部分自 26.3 移植）

这是一条**补充验证路径**：在 Gradle / NeoForge 工件不可达时，仍能把已经移植进本线的
26.3 生产源码放进真实 JUnit 5.12.2 + 真实 LuaJ 3.0.1 里跑一遍。Minecraft / NeoForge 的
实体、事件总线和注册表由 `molang-fixtures/` 的**替身**提供。

**它不证明**：完整工程可编译、NeoForge 运行正确、网络互通、GPU/瞄具/粒子渲染正确，
也不替代正式 `./gradlew build`、专服（L0–L3）或实机验收。

## 已接入的组

| 组 | 内容 | 期望项数 |
|---|---|---|
| `molang` | 移植自 26.3 的 Bedrock 粒子 Molang 引擎（`com.tacz.guns.client.particle.bedrock.molang`，37 个源文件）+ `ParticleEvaluationContext` / `ParticleMolangEnvironment`；含 `IEvaluationContext` 上游接口源码、实体替身与 2 个测试类 | **11** |
| `core` | `GunTimeTest` —— 暂停感知时钟的冻结幂等、epoch 重置不回退（26.3 `GunTime` 的原始测试） | **1** |

期望项数写死在 `SuiteLauncher.java` 的清单里：**少一个测试或跳过都会变红**，避免
「零发现也绿」。26.3 的 CORE / YSM / API / LIGHT 组依赖尚未移植的夹具，清单里留空并
标记为未接入，**不伪造通过**。

## 运行

需要 Python 3.10+、JDK 25（`java` 与 `javac`），以及 9 个固定版本 JUnit/ASM jar。
二进制不加入仓库，临时编译产物自动删除。

```bash
# 已经准备好 jar：直接指目录（不联网、不做任何下载）
python3 scripts/run_isolated_tests.py --junit-dir /path/to/jars

# 只有 Java 运行时、另备编译器（例如本仓 26.3 记录过的 java-web javac 25.0.5）：
python3 scripts/run_isolated_tests.py --junit-dir /path/to/jars \
  --java  /path/to/java25/bin/java \
  --javac "node /path/to/java-web/dist/cli.js -cp /path/to/javac-classes com.sun.tools.javac.Main"

# 明确允许从固定提交的 GitHub 镜像下载（仍逐项校验 SHA-512）：
python3 scripts/run_isolated_tests.py --fetch-junit-github
```

`TACZ_JUNIT_DIR` 可代替 `--junit-dir`。9 个 jar 的 SHA-512 与 26.3 线**完全相同**
（`junit-jupiter-api/engine/params 5.12.2`、`junit-platform-commons/engine/launcher 1.12.2`、
`opentest4j 1.3.0`、`apiguardian 1.1.2`、`asm 9.7.1`），已存在但哈希不符的文件不会被
执行或覆盖。

## 本次执行结果

见 [`docs/records/BATCH2_SISTER_262_SYNC_20261206.md`](../../docs/records/BATCH2_SISTER_262_SYNC_20261206.md)：
`molang` 11/11、`core` 1/1，均在 Java 25.0.5.1 上、0 跳过。**这不是完整构建，也不是实机测试。**
