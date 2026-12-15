# 内置配件数据与 v1 门禁批 CI 回执（NeoForge 1.21.11）

对应代码提交：`5bb38302f51805d52d423c060209f5183df74ca4`（`arena/746d61fc-tacz-renovated`）。

| GitHub Actions 工作流 | 运行 | 结果 |
|---|---|---|
| build | [46579351342](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46579351342) | success |
| compile-check | [46579351287](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46579351287) | success |
| consistency | [46579351399](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46579351399) | success |

`build` 的 Full build 步骤成功；本批 `check` 包含 OEM 数据和旧 addon 字节码、分片/客户端桩及 Minecraft/Netty wire fixture。`compile-check` 成功日志由 bot 回写至 `c11ef6082526c19acb457fd56ecf4675861ebae9`。Actions 的步骤结果可以查询，但本次下载完整日志遇到 EOF，以上不冒充逐行日志复核。CI 不能代替 NeoForge 实际联机或实机验收，也不覆盖其后代码。

## 更正：JSON 严格性

[数据模型记录](SISTER_120_BUILTIN_DATA_12111_20261027.md)中“无效 JSON 或非对象枪数据也拒绝”的措辞过宽。门禁拒绝 Gson **无法解析**的输入和非对象根；`JsonParser` 接受宽松语法（现有 `gunPackSyncTest` 的未加引号键及单引号字符串就是例子），因此这不是严格 JSON 校验器。扩展 OEM 形状、转义键和未知类型的兼容性检查结论不变；其他未加载资源仍不能由该门禁发现。
