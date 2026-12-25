# 发布物料：TaCZ: Renovated（26.3 / NeoForge 线）

> 使用说明：§1 的 GitHub Release 正文**以 [`RELEASE_NOTES.md`](RELEASE_NOTES.md) 为唯一来源**
> （每次发版重写，release workflow 直接读取该文件并追加资产世代记录）；
> §2 是发布操作清单；§3 是平台规则分析。文案纪律：只声称实测过的（AGENTS §2）；
> 26.3 线必须按本线真实情况写（MC 26.3、NeoForge `26.3.0.51-beta`、Java 25、
> PIP 多 pass + Iris 1.12 候选桥、热像深度补偿默认关、LR 273 文件 + NOTICE/TSV、
> 9 个 LR 测试物品移除警告、本轮未做游戏/GPU/专服实测）。

---

## §1 GitHub Release 正文

见 [`RELEASE_NOTES.md`](RELEASE_NOTES.md)。当前版本 `1.2.0+neoforge.26.3.R1`，
tag 为 `26.3的mod文件_1.2.0_R1`；标题默认 `TaCZ: Renovated — <tag>`。

---

## §2 发布操作清单（发起人执行）

> 自动化：push tag 后通过 GitHub Actions 运行 `release.yml`（`workflow_dispatch`，
> 输入 `tag` / `title` / `draft`）：checkout 该 tag → Java 25 `./gradlew build` →
> L0 静态自检（jarjar 内嵌库、mods.toml 版本串、mixin json 清单、AT、
> `bash scripts/check_release_consistency.sh --strict`）→ 以 tag 提交的 `RELEASE_NOTES.md`
> 创建 GitHub Release 并挂 jar 与 SHA-256 资产记录。`release.yml` 的 tag 正则同时接受
> `26.3的mod文件_1.2.0_R*` 与旧式 `26.3_R*`；不再接受 26.2 式 tag。

1. 确认 `26.3` 分支（或对应 worktree）工作树干净，且以下检查全部通过：
   - 仓库自带的 Python 静态门禁（`scripts/` 下检查脚本；具体列表以 CI 为准）；
   - `bash scripts/check_release_consistency.sh --strict`（Git Bash）；
   - CI `build`（Java 25）/ `compile-check` / `consistency` 全绿（注意 build 会运行隔离测试与 L0 检查）；
2. 核对 `docs/publish/RELEASE_NOTES.md` 已按本次发版真实状态重写（无“未发布/待实机/零打包/26.2 文案”残留），
   README/CHANGELOG/PORTING_STATUS 与 `docs/records/PITFALLS_26_3_20261225.md` 已同步；
3. 在最终提交上打 tag 并推送：
   `git tag 26.3的mod文件_1.2.0_R1 && git push origin 26.3的mod文件_1.2.0_R1`；
4. 触发自动化：GitHub → Actions → `release` → Run workflow，填 `tag`（`26.3的mod文件_1.2.0_R1`）、
   `title`（`TaCZ: Renovated — 26.3的mod文件_1.2.0_R1`）、`draft=false`
   （等价 `gh workflow run release -f tag=26.3的mod文件_1.2.0_R1 -f title="TaCZ: Renovated — 26.3的mod文件_1.2.0_R1"`）；
5. 发布后回填 README「选择你的版本」表的 Release 链接；
6. 不要把旧 run 的 artifact 当成当前版本：旧日志管道曾吞 Gradle 退出码，只认当前 tag 的 release workflow 产物。

> 发布文案里的验证口径（2026-12-25）：发版源码点 `a7eeefb0` 的 CI build #715 / compile-check #709 /
> consistency #1012 全绿；隔离测试 270 通过 + 5 已知 XFAIL；`1cdf554` 的历史 JUnit 116/116 不覆盖后续修改；
> **本轮未做游戏内、GPU、Iris 1.12、可选 Mod、专服/双客户端实测**，发布文案必须如实标注。

---

## §3 平台规则分析

| 平台 | 判定 | 依据 |
|---|---|---|
| **GitHub Release** | ✅ 首发 | 源码仓库自发布，GPL 义务天然满足 |
| **Modrinth / CurseForge / MCMod** | 可发 | 规则与红线同 1.21.11 线 `docs/publish/RELEASE.md` §3；本线暂以 GitHub Release 为主，平台页如跟进再按 26.3 真实验证口径重写物料（无内置平台页草稿时不要直接复用 1.21.11 文案） |

三平台共同红线（每个描述页必须包含）：非官方声明 + 源码仓库链接（GPL）+
"问题报本仓库、勿扰原作者" + 实测覆盖如实分级（26.3 线本轮不得写成“已实机 PASS”）。