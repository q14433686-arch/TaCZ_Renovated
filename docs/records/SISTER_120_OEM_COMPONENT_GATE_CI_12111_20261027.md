# OEM 真实组件测试执行门禁 CI 回执（NeoForge 1.21.11）

对应代码提交：`d4c58447eff880f4bac7540b67c26f7ac50c4546`（`arena/746d61fc-tacz-renovated`）。

| GitHub Actions 工作流 | 运行 | 结果 |
|---|---|---|
| build | [46845778328](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46845778328) | success |
| compile-check | [46845778273](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46845778273) | success |
| consistency | [46845778251](https://github.com/q14433686-arch/TaCZ_Renovated/actions/runs/46845778251) | success |

Full build 成功，且 `check` 中的 `verifyOemComponentTestResults` 强制读取 JUnit XML、确认两项指定测试均出现、未跳过且无失败；因此不是空测试集通过。测试在 NeoForge 模组加载和真实注册的 TaCZ 物品上执行，验证真实 Minecraft `ItemStack` 组件复制/嵌套 codec、标记与属性写回、创造列表及枪匠台原始结果的生产创建路径。测试索引直接注入内存，不走网络或资源重载，GUI、真实世界存档和 addon 仍未验收。详细范围见[测试记录](SISTER_120_OEM_COMPONENT_TEST_12111_20261027.md)；bot 回写为 `c0cd63c`。
