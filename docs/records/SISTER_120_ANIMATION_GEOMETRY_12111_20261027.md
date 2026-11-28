# 姊妹 1.2 动画和模型局部修复（NeoForge 1.21.11）

语义对照固定的姊妹快照 [`ec18ca4418a5b200502c5c2a6aa1a68988a35aa9`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/ec18ca4418a5b200502c5c2a6aa1a68988a35aa9)：

- `ConstraintRotateListener` 将动画旋转约束的弧度值换成**角度绝对值**，而非将负角包到 0–360°；混合时仍保留每轴最大约束，四元数仍经现有 `MathUtil.toEulerAngles`。
- Bedrock `sound_effects` 声明为空、或唯一效果 ID 无效时，不再创建没有关键帧的声音通道，避免 `ObjectAnimationSoundChannel#getEndTimeS()` 访问空数组。有效音效仍沿原通道处理。
- 逐面 UV 立方体的缺失面继续保留 6 个非空 `getPolygons()` 位置，但新增 `isPresent()` 标记，缺失面不提交顶点，瞄准器过滤器也显式排除缺失面；真正声明、但 UV 大小为零的面仍是有效几何。此处用每个缺失面独立数组，避免暴露共享可变占位数组。本线既有 `ReticleMarkFilter` 的退化零点保护仍保留；姊妹更广泛的 ocular bounds、粒子及新快照渲染尚未移植。
- 目标版本 [`Direction#step()`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/net/minecraft/core/Direction.java) 返回方向向量；面顶点按既有 [`VertexConsumer`](https://github.com/RecaniteButOnGit/Minecraft-1.21.11/blob/2ad63c9eb745f825988e8d73ef4719688fd67b59/client/com/mojang/blaze3d/vertex/VertexConsumer.java) 链式提交。此链接是目标版本公开反编译的签名旁证，不是实机证明。

`tests/sister-animation` / `sisterAnimationTest` 使用生产实现与正常 Minecraft/JOML 依赖覆盖负角、四元数、混合、空/无效/有效音效、缺面、六面盒、零 UV 真面和提交顶点数，接入 Gradle `check`；首次 CI 结果以运行回执为准。该测试不启动游戏，不证明实际视角、动画、瞄准器或 Shader 效果。
