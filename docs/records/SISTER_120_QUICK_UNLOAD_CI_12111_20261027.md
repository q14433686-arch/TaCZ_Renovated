# 快捷卸弹批 CI 回执（NeoForge 1.21.11）

对应代码提交：`787f05c391c9a6cfd6e8e311ae01838b5847dea9`（`arena/746d61fc-tacz-renovated`）。

| GitHub Actions 工作流 | 运行 | 结果 |
|---|---|---|
| consistency | [46402226523](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46402226523) | success |
| compile-check | [46402226467](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46402226467) | success |
| build | [46402226561](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46402226561) | success |

`build` 执行 `./gradlew build`，包含注册的 `check` 测试及打包；`compile-check` 成功日志由 bot 回写为 `eb4e4f4f77a20f60ec3528a728a405e2eed5b877`。此前批次的 CI 不代替本批回执。

CI 是构建和测试任务的结果，不代表真实游戏中的频道协商、Mixin 运行、脚本枪、动画、声音设备、玩家操作或 addon 已验收。具体配桩覆盖和剩余限制见[快捷卸弹记录](SISTER_120_QUICK_UNLOAD_12111_20261027.md)。
