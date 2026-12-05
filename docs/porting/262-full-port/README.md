# NeoForge 26.2 全量移植执行账本（2026-12-05）

**目标不变：Minecraft 26.2 / NeoForge 26.2.0.64 / Java 25，源码版本
`1.2.0+neoforge.26.2.R1`。本轮只完成了下述首批源码与验证基础设施，尚未完成全量移植。**
不升级为 26.3，不切换工作分支，不发布，不把 26.3 的测试成绩记到本线。

## 1. 固定源码参照

机器可读锁定见 [sources.json](sources.json)。本轮核对时远端各分支的 HEAD：

| 代号 | 固定来源 | 边界 |
|---|---|---|
| 接收基线 | Renovated `26.2@adced5f143bf95687c04678cc52e21a0f1097217` | 已有第一轮 1.2.0；不是空白移植起点 |
| neoforge-263 | Renovated `26.3@b0a2e0aa15669f03c4967f659421772e317bb536` | 后续功能实现与 CI／实机流程参考；不是 26.2 API 权威 |
| fabric-262 | Refabricated `26.2(main)@ea2204fae4cdbbbe4856db5858c9ea776bbaf74a` | 本目标的游戏语义；不复制 Fabric 表面 |
| official-1201 | MCModderAnchor/TACZ `1.20.1@4a038593b980b901941f54c397afc7854f8b017a` | 原始业务意图与谱系；不复制旧 API |
| refabricated-upstream | Sh1roCu/TACZ-Refabricated `1.20.1@92bfbf05c17f0af64ef3bfd5b705fb613a538685` | 直接上游谱系；不复制旧 API |

参照的 26.3 交接单：
[BACKPORT_120_FROM_263_20261203.md](https://github.com/q14433686-arch/TaCZ_Renovated/blob/b0a2e0aa15669f03c4967f659421772e317bb536/docs/handoff/BACKPORT_120_FROM_263_20261203.md)。
按其建议先增量审计，保留 26.2 的 Transfer、mask/PIP、相机、配置、可选依赖和网络通道。

### 全树盘点，而非按同名类猜完成

[inventory.tsv](inventory.tsv) 记录固定接收基线与四个来源的 **10,078 条路径差异**，包括
`src/`、`tests/`、`scripts/`、`.github/`、Gradle；二进制资源只记录 Git blob，不复制内容。
不包含历史日志和文档。来源 API 递归树均检查 `truncated=false`。

| 来源 | 同路径同 blob | 不同 blob | 仅来源有 | 仅目标有 |
|---|---:|---:|---:|---:|
| neoforge-263 | 5,123 | 409 | 700 | 817 |
| fabric-262 | 4,927 | 553 | 834 | 869 |
| official-1201 | 4,088 | 655 | 571 | 1,606 |
| refabricated-upstream | 4,168 | 568 | 883 | 1,613 |

这是**基线文件比较**，不是 10,078 个遗漏或本轮修改，也不比较运行时有效索引。
每行 `OPEN-semantic-review` 只标审计入口；同 blob 也不证明新上下文正确。重命名、加载器替代、
测试替身以及旧纪元代码会产生路径差异；`target-only` **绝不是删除指令**。已适配路径的进度看下表，
不篡改这份基线快照。2 MB TSV 是本轮全树审计证据，不是待打包资源。

重建示例（树 JSON 放忽略的 `.arena/`，先按 sources.json 的固定 commit 获取，不用可移动 HEAD）：

```bash
git fetch origin b0a2e0aa15669f03c4967f659421772e317bb536 --no-tags
# gh api 'repos/<repository>/git/trees/<fixed-commit>?recursive=1' > .arena/<source>-tree.json
python3 scripts/audit_port_sources.py \
  --base adced5f143bf95687c04678cc52e21a0f1097217 \
  --git-source neoforge-263=b0a2e0aa15669f03c4967f659421772e317bb536 \
  --api-source fabric-262=.arena/sister-tree.json \
  --api-source official-1201=.arena/upstream-tree.json \
  --api-source refabricated-upstream=.arena/refabricated-upstream-tree.json \
  --output docs/porting/262-full-port/inventory.tsv
```

## 2. 当前落地批次与明确未完成项

| 工作包 | 本轮源码状态 | 验证 / 下一步 |
|---|---|---|
| P0 来源与全树差异 | 固定四个来源，双向盘点，不自动删除本线文件 | Python 清单测试已跑；逐功能语义核对仍 OPEN |
| P1 CI 证据链 | 参照 26.3 的 pipefail 日志、JUnit 汇总、诊断 artifact、上传前 JAR 审计与哈希；继续执行本线全部 `check` 任务，不引入 26.3 替身 runner | 本地 Python/静态；`d3cc26d` 目标远端 clean build 与 JAR 审计通过，见验证回执 |
| P2 路径枚举 | 适配 `GunPackPathResources` 并接入 base/overlay；保留本线聚合、版本谓词、配方迁移、ZIP 独立关闭与更严格 overlay symlink 拒绝 | 正式 JUnit 10/10 与零发现门禁在目标 CI 通过；尚未在目标游戏执行 |
| P3 包转换、版本与同步 | 未移植 26.3 的转换器、GunPackVersions、payload 后续差异；保留 26.2 现有 v1/v2 协议与验证 | 逐项审计、实现，再做损坏分片、换服及 `/reload` |
| P4 弹源、收尾、Lua、动画 | 未移植 26.3 后续玩法变化；保留本线 provider 注册、旧 ABI、事务路径与已有测试 | 五项供体重入反例不可算 PASS；先适配目标测试，Lua 授权另核 |
| P5 展示柜、弹药库、挂板、进度与 GUI | 尚未接入 | 先 API/注册/数据取证，再加内容，不能只导资源 |
| P6 模型、粒子、灯光、镜片与输入 | 尚未接入；保留 26.2 目镜 mask 与现有 PIP | 不复制 RenderPearl；在 26.2 提取/提交时序上重做并测 GPU |
| P7 默认包与可选 Mod | 未覆盖默认包、未删除本线独有资源、未禁用 Controllable 或改动其他 pin | 与代码成对移植；JEI/REI 分别测；许可先核 |
| P8 生产验收 | 未执行 | [验证矩阵](VALIDATION.md)全部 OPEN，按当前 SHA/JAR 填回执 |

本批路径保护是**防御性回移候选**。26.2 基线走 vanilla `PathPackResources`，不是 26.3
旧自定义枚举器；没有在 26.2 用户存档复现同一崩溃，不能把 26.3 的现象硬写成本线已复现缺陷。
跳过坏资源不等于修复该资源；WARN 带包名/id/层路径。不重命名、不变小写、不覆盖外部枪包。
新增直接查找的 segment 检查，避免从允许 `..` 的 Identifier path 绕出层根。

### 26.2 API 接合点

本批复用本线已有调用，不引入 26.3 的 `AbstractPackMetadataResources`、`openResources` 或
Fabric API。下列是已有 26.2 源码接合依据，不冒充对目标发布 jar 的新一轮反汇编验证：

| 类 / 方法 / descriptor | 本线既有来源与适配 |
|---|---|
| `AbstractPackResources#<init>(PackLocationInfo): void` | 接收基线 `DelegatingPackResources` 相同 super 调用；替代供体 26.3 的父类 |
| `Pack.ResourcesSupplier#openFull(PackLocationInfo, Pack.Metadata): PackResources` | 接收基线 `GunPackLoader#supplier`；正式测试从 26.3 `openResources(...).findFirst()` 改为此接口 |
| `Identifier#tryParse(String): Identifier`（可 null） | 接收基线 `CommonAssetsManager`、LR 索引管理器已有调用；替代供体 `tryBuild`，只构造 ID，不捕获消费者异常 |
| `PackResources#location(): PackLocationInfo`、`PackLocationInfo#title(): Component` | 接收基线资源接口与 `tests/resource-layers` 夹具；告警携带实际 ZIP/目录名 |
| `IoSupplier#create(Path): IoSupplier<InputStream>`、`ResourceOutput#accept(Identifier, IoSupplier): void` | 接收基线 `GunPackLoader` / `DelegatingPackResources`；只对合法 ID 调消费者，不吞消费者异常 |
| JDK `Path#getFileName/getParent`、`FileSystems#newFileSystem(Path, Map)` | 供体路径保护与本线 ZIP mount 所有权；按原始片段拼 ID，避免 `ZipPath.relativize` 把字面反斜杠改成合法 `/` |

正式测试沿用 26.3 `GunPackInvalidPathTest` 的目录/ZIP、无目录条目 ZIP、overlay、多包、
namespace、旧配方映射、同名优先、文件不改、callback 异常场景，并增加直接 lookup 防遍历。
`compileResourceLayersTest` 显式加入新生产类，原有夹具继续使用；没有用新替身冒充正式 JUnit。
`verifyGunPackPathTestResults` 要求五个参数化方法各至少两次、总数至少 10 且零失败/跳过。

## 3. 风险与验证口径

- 26.3 交接单留下的热像、粒子/locator、PIP 先消费节点、世界光照条件恢复等风险不是已修复项；
  仅靠属于旧纪元的机制也不能自动恢复行为，按本线机制重新设计、另立证据。
- 26.3 的五个弹源合成 XFAIL 是设计后续目标测试的参考，尚不能声称在 26.2 已复现或解决。
- 不复制四份许可存疑的换弹 Lua，不复制 ARR 美术或不明 jar；全量功能目标不解除许可审查。
- 本地没有 `java`/`javac`，网络不能访问 NeoForge Maven。Python 测试、静态扫描和正式
  Java 测试分开报告，不用“预计全绿”替代执行。目标远端 clean build 与正式 JUnit 13/13
  已通过，但不证明游戏实机。详见 [VALIDATION.md](VALIDATION.md)。
- 已运行 changelog 生成器；初次草稿 0 条（不会包含未提交工作树），提交后重新生成并按实际 diff、CI 回执人工核对条目。
