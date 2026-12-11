# 客户端烟测 CI（26.3 线的 headless 客户端验证思路，2026-12-11）

> 目的：给本线一个「实机启动真实客户端」的验证手段，作 GPU / 实机判读的第一层门禁。
> 本文件记录本轮新增的基础设施、已验证/未验证边界，以及与 26.3 线（`TaCZ_Refabricated_Unofficial` 26.3 分支）
> 的具体对应关系。**本文件不是 GPU/世界/枪口/粒子的 PASS**。

## 1. 26.3 线的实机流程（作为参考的对象）

26.3 线的 `.github/workflows/animation-smoke.yml`（以及 `controller-smoke.yml` /
`iris-smoke.yml` / `viewer-smoke.yml`）做的事：

1. Ubuntu 24.04 runner 安装 Mesa + Vulkan/Xvfb 依赖（`scripts/install_client_smoke_deps.sh`）；
2. `xvfb-run -a bash scripts/run_client_smoke.sh` —— 在 Xvfb 里启动真实游戏客户端；
3. 客户端由 Fabric client gametest API（`FabricClientGameTest`）驱动一个实际 world，跑 smoke
   测试类（约 70 个 `*Smoke.java`，覆盖 WORLD join、held-gun render、particles、scope、
   ammo storage、view tuning 等），把 `PORT_...` 标记写进日志；
4. 脚本 grep 标记、留 screenshot（fixture + 打印），打 `::notice::` annotation；
5. 产物（log / screenshots）上传到 expiring artifact；故障时用 jcmd 抓线程 dump 给定位。

关键边界：26.3 线的流程**全面依赖 Fabric**——Fabric Loom 的 `runClientGameTest` 任务、
`fabric-client-gametest-api-v1` 与 `fabric-client-gametest-api-v1` 的 `TestSingleplayerContext` /
`ClientGameTestContext` / `context.takeScreenshot()` / `worldBuilder().create()` /
`waitFor()`。**本线是 NeoForge 26.2，这套 API 不存在**，因此不能复制 26.3 的完整 smoke 套件。

## 2. 本线落地的内容（2026-12-11）

| 文件 | 作用 |
|---|---|
| `src/main/java/com/tacz/guns/client/event/ClientSmokeRunner.java` | `TACZ_SMOKE=1` 门控的 client 端 smoke runner：client setup 进入后记日志，渲染一帧后记 `PORT_SMOKE_CLIENT: complete` 标记。普通玩家 launch 永不生效。 |
| `scripts/install_client_smoke_deps.sh` | 安装 Xvfb/Mesa/Vulkan 依赖（与 26.3 同清单；本线不搬 `libflite1`——仅为加载界面朗读准备，本线 boot smoke 不需要）。 |
| `scripts/run_client_smoke.sh` | 在 Xvfb 里启动真实客户端（`./gradlew runClient`），按日志标记轮询并在 verdict 出现后立即终止进程组（避免吃满 timeout），按 marker 断言并输出 PASS/FAIL 与 log 尾部。 |
| `docs/ci/client-smoke.yml` | **待上线稿**。与 `.github/workflows/` 里的其它 live workflow 同源、但沙箱没有 `workflows` 权限，不能直接推，按 docs/ci/README.md 的流程由项目成员网页端移入 `.github/workflows/` 后生效。`src/**`、`build.gradle`、`scripts/install_client_smoke_deps.sh`、`scripts/run_client_smoke.sh`、`docs/ci/client-smoke.yml` 是触发路径；`workflow_dispatch` 也可手动触发。 |

## 3. 本线 smoke 的边界（诚实声明）

**已验证（若 CI 绿）**：
- 真实客户端在 Xvfb + 软件 GL 下能 100% 启动（renderer 初始化、FML/mod 加载链路、
  client setup 事件、渲染若干帧）；
- `TACZ_SMOKE=1` 时 smoke runner 能写出 `PORT_SMOKE_CLIENT: client setup entered` 与
  `PORT_SMOKE_CLIENT: complete` 标记；
- 正常 launch（无 `TACZ_SMOKE`）永远不跑 smoke runner——不影响用户体验。

**未验证 / 明确不等于**：
- 没有 world join、没有 screenshot、没有粒子 / scope / 瞄具 / HUD / 击球 / 枪口渲染的实机证据；
- 没有 dedicated server L0-L4、没有专服/联机/GPU 三档矩阵任何一项为 PASS；
- 与 26.3 的「held-gun frame + 化学光迷雾」类断言差异巨大，本线目前只做 boot 级 smoke；
  想达到 26.3 那种全量 in-game smoke，必须另开工作包，把 Fabric client gametest harness 思路
  翻译成 NeoForge 的 equivalent（例如 gametest 框架 + client 端 test driver），是独立的工作线。

## 4. 与已有流程的关系

- `build.yml`（live）：编译 + 打包，负责「构建通过」这一闸门。
- `compile-check.yml`（live）：编译日志回推，负责「提交通过编译」。
- 本 client-smoke：boot smoke 级，负责「真实客户端在 CI 中能启动并交付 verdict」。
  它与 GPU / 实机矩阵 / dedicated server L0-L4 **相互独立**，不能写成后者的 PASS。

## 5. 上线与验收

1. 项目成员网页端把 `docs/ci/client-smoke.yml` 移入 `.github/workflows/` 并 commit；
2. 同分支 `arena/**` 上 push 即跑（或 `Actions → client smoke → Run workflow`）；
3. 失败时日志（`tacz-client.log`）作为 artifact 上传，可就日志定位；
4. 本 smoke 绿后，仍按 `docs/PORTING_STATUS.md` 的发布闸门保持 OPEN / 部分移植。
