# 脚本装填守恒批 CI 回执（NeoForge 1.21.11）

对应代码提交：`538aef7ba4fb9c8ddd4239adf832c43e663b2228`（`arena/746d61fc-tacz-renovated`）。

| GitHub Actions 工作流 | 运行 | 结果 |
|---|---|---|
| consistency | [46406297675](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46406297675) | success |
| compile-check | [46406297697](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46406297697) | success |
| build | [46406297873](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46406297873) | success |

`build` 执行 `./gradlew build`，包含挂入 `check` 的真实 LuaJ 配桩脚本检查及模拟 Sponge Mixin 变换；`compile-check` 的成功日志由 bot 回写到 `aad14d9902408890bbcba8eae850668a4c10316e`。各检查具体范围见[脚本装填记录](SISTER_120_SCRIPT_RELOAD_12111_20261027.md)。

CI 不代表真实 Minecraft/NeoForge 中已运行 Mixin、频道协商、游戏内动作、音效、模型动画或第三方 addon 验收；也不能替代之后提交的 CI。
