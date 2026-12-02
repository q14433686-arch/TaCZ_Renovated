# 虚拟 OEM 改装选项 CI 回执（NeoForge 1.21.11）

对应代码提交：`b46208c95f50c9971906c887a9f9de3d8b7c4362`（`arena/746d61fc-tacz-renovated`），即[虚拟选项记录](SISTER_120_OEM_REFIT_OPTIONS_12111_20261027.md)的全部生产代码与测试。

| GitHub Actions 工作流 | 运行 | 结果 |
|---|---|---|
| build | [46849812190](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46849812190) | success |
| compile-check | [46849812318](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46849812318) | success |
| consistency | [46849812221](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46849812221) | success |

`Full build` 步骤成功，意味着：

- 生产源码（含新 `RefitAttachmentOptions`、`ClientMessageInstallVirtualAttachment`、`GunRefitScreen`/`InventoryAttachmentSlot` 改动与可选通道注册）在真实 NeoForge 依赖下编译通过。
- `check` 中的 `sisterAmmoRefitTest`、`sisterAmmoUnloadSettlementTest`、`sisterAmmoUnloadPayloadTest` 通过——本轮扩充的选项收集、发送前规则与虚拟安装/卸弹桩断言均已执行。
- `verifyOemComponentTestResults` 通过：JUnit XML 中 `virtualRefitRequestUsesTheRealNetworkCodec` 与另外两项必须出现、未跳过且无失败，因此真实 `RegistryFriendlyByteBuf` 编解码往返确实执行，而不是空测试集。

如前几轮，`gh run view --log` 下载仍返回 EOF，无法附逐行日志或 JUnit XML 附件；结论来自工作流与步骤状态，以及上述执行门禁本身会在缺失/跳过时使构建失败。CI 通过**不等于**实机验收：真实客户端渲染与点击、NeoForge 通道协商与联机、世界存档、第三方 addon 以及 1.2 扩展枪包同步仍未验证，v1 枪包同步继续拒绝扩展 OEM 数据。
