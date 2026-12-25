# 发布物料：TaCZ: Renovated（26.4.1 线，主仓 TaCZ_Renovated 的 26.4.1 分支）

> §1 是 GitHub Release 正文（`docs/publish/RELEASE_NOTES.md`，每次发版更新）；
> §2 是发布操作清单；§3 是平台规则要点。
> 文案纪律：只声称实测过的（AGENTS §2），CI 绿、隔离测试通过、单机实机、专服验证分开写。

---

## §1 GitHub Release 正文

（正文即 [`RELEASE_NOTES.md`](RELEASE_NOTES.md)，**每次发版更新版本、tag、产物文件名与支持范围**。）

---

## §2 发布操作清单（26.4.1 线）

> **推 tag 自动发版已启用**：`.github/workflows/release.yml` 监听 `26.4.1的mod文件_1.2.0_R*`（及 `26.4.1_R*`）标签 push，
> push 事件 `DRAFT=false` 直接公开发布；手动 `workflow_dispatch` 仍默认草稿。
> `docs/publish/release.yml` 与 `.github/workflows/release.yml` 保持同内容副本。

1. 在 `26.4.1` 分支完成代码与版本 bump（`mod_version` 形如 `1.2.0+neoforge.26.4.1.R1`，新 hotfix 递增 R 号或 `-hotfix`）；
2. 同步 `README.md`（≥3 处当前版本串）、`CHANGELOG.md`（≥1 处）、`docs/PORTING_STATUS.md`（≥1 处）与 `docs/publish/RELEASE_NOTES.md`；
3. 本地自检全部通过：
   - `bash scripts/check_release_consistency.sh --strict`
   - `consistency.yml` 中的 Python 静态守卫与 Markdown 相对链接核验；
   - 涉及 Java/资源改动时跑 `gradlew build` 与 `run_isolated_tests.py`（注意 Windows symlink 特权限制）；
4. 提交并推送到主仓 `https://github.com/q14433686-arch/TaCZ_Renovated.git` 的 `26.4.1` 分支（用 SSH over 443）；
5. 在最终提交打 annotated tag `26.4.1的mod文件_1.2.0_R<n>` 并 push；`release.yml` 自动 checkout tag → `gradlew build` → L0 门禁（内嵌 luaj/commons-math3、`neoforge.mods.toml` 版本、mixin、AT、`--strict`）→ 创建非草稿 Release 并追加 commit + SHA-256 资产世代记录；
6. `release.yml` **拒绝覆盖同名 Release（含草稿）**，禁止强推移动 tag；发错需 bump 新版本号重发；
7. 发布后回填 README「选择你的版本」表链接，并把 CI 产出的 Release jar 同步到测试实例 `mods/`（注意替换旧 jar 避免重复 mod id）。

---

## §3 平台规则要点

| 平台 | 判定 | 依据 |
|---|---|---|
| **GitHub Release** | ✅ 首发 | 源码仓库自发布，GPL-3.0 义务天然满足（Release 附对应源码树） |
| **Modrinth / CurseForge / MCMod** | 可选 | 发布描述须包含非官方声明 + 本仓源码链接 + “问题报本仓 Issues，勿扰原作者” + 如实分级实测范围 |

默认枪包 **CC BY-NC-ND 4.0**（非商业/禁演绎），内置 LRTactical 原作美术/音频 **All Rights Reserved**，上传第三方平台前须确认符合各平台再分发政策。

> **主仓 `26.4.1` 分支首次发版顺序**：先推 `26.4.1` 分支到主仓 `TaCZ_Renovated` → 等分支 CI（`build`/`compile-check`/`consistency`）出现并全绿 → 再推 tag `26.4.1的mod文件_1.2.0_R1`。监控用 `/releases/tags/<编码tag>`、`/commits/<sha>/check-runs` 和 `/actions/runs/<id>/jobs` 单对象接口，不依赖列表接口可能滞后的缓存（详见 [`../records/PITFALLS_26_4_1_20261225.md`](../records/PITFALLS_26_4_1_20261225.md)）。
