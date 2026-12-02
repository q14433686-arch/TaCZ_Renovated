# OEM 真实组件测试首轮 CI 回执（NeoForge 1.21.11）

对应提交：`656de26c4dd2063dc79f9c6a5c00faa8bed230a2`（`arena/746d61fc-tacz-renovated`）。

| GitHub Actions 工作流 | 运行 | 结果 |
|---|---|---|
| build | [46845031221](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46845031221) | success |
| compile-check | [46845031203](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46845031203) | success |
| consistency | [46845031111](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46845031111) | success |

Full build 成功、compile log 回写至 `849d6cb`；但尝试下载完整 build job 日志时访问 Actions 日志存储返回 EOF，仓库工作流也未上传 JUnit XML，因此**不能仅凭该回执确认两项 JUnit 是否被发现和执行**。后续增加 `check` 报告守卫，要求两项测试均执行且未跳过；须另看其 CI 回执。测试设计和实机边界见[测试记录](SISTER_120_OEM_COMPONENT_TEST_12111_20261027.md)。
