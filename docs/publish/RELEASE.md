# 发布物料：TaCZ: Renovated（1.21.11 / NeoForge 线）

> 使用说明：§1 的 GitHub Release 正文**以 [`RELEASE_NOTES.md`](RELEASE_NOTES.md) 为唯一来源**
> （每次发版重写，release workflow 直接读取该文件并追加资产世代记录）；
> §2 是发布操作清单；§3 是平台规则分析。文案纪律：只声称实测过的（AGENTS §2），
> 差异（Java 21、NeoForge 21.11.x、1.21.11 depth-aperture、Iris 1.10.7/1.10.8、LR 资源打包等）
> 必须按本线真实情况写。

---

## §1 GitHub Release 正文

见 [`RELEASE_NOTES.md`](RELEASE_NOTES.md)。当前版本 `1.2.0+neoforge.1.21.11.R1`，
tag 为 `1.21.11的mod文件_1.2.0_R1`；标题默认 `TaCZ: Renovated — <tag>`。

---

## §2 发布操作清单（发起人执行）

> 自动化：push tag 后通过 GitHub Actions 运行 `release.yml`（`workflow_dispatch`，
> 输入 `tag` / `title` / `draft`）：checkout 该 tag → Java 21 `./gradlew build` →
> L0 静态自检（jarjar 内嵌库、mods.toml 版本串、mixin json 清单、AT、
> `bash scripts/check_release_consistency.sh --strict`）→ 以 tag 提交的 `RELEASE_NOTES.md`
> 创建 GitHub Release 并挂 jar 与 SHA-256 资产记录。`release.yml` 的 tag 正则同时接受
> `1.21.11的mod文件_1.2.0_R*` 与旧式 `1.21.11_R*`。

1. 确认 `1.21.11` 分支工作树干净，且以下检查全部通过：
   - `python scripts/verify_bullet_hole_orientation.py`
   - `python scripts/verify_sister_recipe_sync.py`
   - `bash scripts/check_release_consistency.sh --strict`（Git Bash）
   - CI `build` / `compile-check` / `consistency` 三个 workflow 全绿（注意 `build` 会在 Gradle 前先跑两个 Python 静态脚本）；
2. 核对 `docs/publish/RELEASE_NOTES.md` 已按本次发版真实状态重写（无“未发布/待实机/零打包”残留），
   README/CHANGELOG/COMPATIBILITY 与 `docs/records/PITFALLS_*` 已同步；
3. 在最终提交上打 tag 并推送：
   `git tag 1.21.11的mod文件_1.2.0_R1 && git push origin 1.21.11的mod文件_1.2.0_R1`；
4. 触发自动化：GitHub → Actions → `release` → Run workflow，填 `tag`（`1.21.11的mod文件_1.2.0_R1`）、
   `title`（`TaCZ: Renovated — 1.21.11的mod文件_1.2.0_R1`）、`draft=false`
   （等价 `gh workflow run release -f tag=1.21.11的mod文件_1.2.0_R1 -f title="TaCZ: Renovated — 1.21.11的mod文件_1.2.0_R1"`）；
5. 发布后回填 README「选择你的版本」表的 Release 链接与平台页文件链接；
6. 若需替换旧 tag（如旧名 `1.21.11的mod文件_R1`），先删除远端旧 tag 与旧 Release，再推新 tag，避免同一构建出现两个名字。

> 发布文案里的实测口径（2026-12-25）：CI build #850 / compile-check #834 / consistency #1195 全绿；
> 真实专用服务器 + 客户端 9 项常规回归 PASS；单机 Iris 1.10.8 + Complementary 热成像/瞄具与
> 无光影展示柜玻璃 PASS；面光源对草/树苗仅编译入 jar 未做像素级对比；面板服/Velocity/混合服/Geyser 未测。

---

## §3 平台规则分析（2026-08-22 发起人勘定后修订，2026-12-25 更新）

| 平台 | 判定 | 依据 |
|---|---|---|
| **GitHub Release** | ✅ 首发 | 源码仓库自发布，GPL 义务天然满足 |
| **Modrinth** | ✅ 可发 | 默认枪包资产为 CC BY-NC-ND **原样承载**（未修改）——ND 禁止的是演绎后再分发，不禁止逐字节再分发，无授权障碍（发起人勘定；早先引用姊妹项目 DISCOVERABILITY §4 的"障碍"判断据此作废）。运营注意：NC 条款下建议**关闭项目端货币化**（Modrinth 的 monetization 开关），规避"商业性使用"争议；LRTactical 原作 ARR 美术随 jar 附带，属非正式意见范围，若作者异议须按 NOTICE 撤回；如平台下载分成被视为售卖，应关闭分成或移除相关资源 |
| **CurseForge** | ✅ 可发 | 同上；建议**不领取 Author Rewards Points**（同 NC 理由）。上架本身即是对无源码 `tacz-port` 的最好回应：同一平台、全链开源 |
| **MCMod 百科等社区** | ✅ | 介绍页 + 链接；如实写 LR 美术 ARR 与非正式授权说明 |

三平台共同红线（每个描述页必须包含）：非官方声明 + 源码仓库链接（GPL）+
"问题报本仓库、勿扰原作者" + 实测覆盖如实分级。

---

## §4 Modrinth 上架物料

**见 [`Modrinth.md`](Modrinth.md)**（规则速查 + 标题/Summary/Description 全文 + 字段设置；正文不写死具体版本号）。

> 勘误：本文件早先版本建议的标题 `TaCZ: Renovated` 与含 "TaCZ" 的 Summary
> 违反 Modrinth §5.2/§5.3，已废止；以 Modrinth.md 为准
> （标题 `[UNOFFICIAL]TaCZ Renovated`，Summary 不含标题词）。

## §5 CurseForge 上架物料

**见 [`CurseForge.md`](CurseForge.md)**（规则速查 + 名称/Summary/Description 全文 + 字段设置；正文不写死具体版本号）。

> 勘误：早先建议的 `TaCZ: Renovated [Unofficial NeoForge Port]` 含 filler
> 信息违反 CF 命名规则，已废止；描述内不得出现 GitHub Releases 等外部
> 下载链接（Source/Issues 走 Links 字段）。

## §5.5 MC 百科物料

**见 [`MCMOD.md`](MCMOD.md)**（词条判断 + 简介/正文/属性/提交附言全套）。

## §6 发布顺序建议

1. GitHub Release 先发（§2 清单，release workflow 自动挂 jar）；
2. Modrinth、CurseForge 当日跟进（文件用 Actions 构建的同一个 jar，不手改产物）；
3. 三处发完后回填 README 版本导航表链接；
4. MCMod 百科介绍页最后做（引流到 GitHub/Modrinth）。