# 虚拟默认配件创建批 CI 回执（NeoForge 1.21.11）

对应代码提交：`bbf2c8ce257cf125f9b6eb9b66cab2250f30637f`（`arena/746d61fc-tacz-renovated`）。

| GitHub Actions 工作流 | 运行 | 结果 |
|---|---|---|
| build | [46844429919](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46844429919) | success |
| compile-check | [46844430262](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46844430262) | success |
| consistency | [46844430011](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46844430011) | success |

`build` 的 Full build 包括挂入 `check` 的默认配件、旧 builder 二进制链接、改装及卸弹回归；compile log 由 bot 回写至 `5b8a0d2`。这批回归使用游戏和组件桩，不能证明真实组件 codec、资源重载、网络或 UI 行为；详见[默认配件记录](SISTER_120_OEM_DEFAULTS_12111_20261027.md)。后续真实组件测试若通过需单独记录其结果。
