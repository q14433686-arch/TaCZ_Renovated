# 枪包分片同步批 CI 回执

源提交 [`b93f2d2c99d1efe777c96bb4aa2d09e5823c4d65`](https://github.com/q14433686-arch/TaCZ_Renovated/commit/b93f2d2c99d1efe777c96bb4aa2d09e5823c4d65)：

- [GitHub build #46122705937](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46122705937)：成功；workflow 的 `Full build` 执行 `./gradlew build`，包含 `check` 中注册的分片测试及以真实 Minecraft/Netty codec 执行的 `gunPackWireTest`。
- [compile-check #46122705936](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46122705936)：成功；bot 只回写编译日志，产生后续提交 `0967c70`。
- [consistency #46122705940](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46122705940)：成功。

GitHub Actions 日志归档下载返回 EOF；上述状态和各步骤成功来自 `gh run view` 结构化结果与 workflow 配置，而非读取日志原文。构建与 codec 往返不代表实际客户端/专服、通道协商、断线重连或 JEI/REI 验收。适配范围和待完成 schema 见[网络记录](SISTER_120_GUNPACK_SYNC_12111_20261027.md)。
