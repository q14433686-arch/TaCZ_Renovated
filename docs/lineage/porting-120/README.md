# 五条版本线：全量移植共用操作与验收手册

本手册供维护者在**各自目标线**实施，须与对应版本的独立教程一起使用：
[1.21.11](PORT_1_21_11.md) · [26.1.2](PORT_26_1_2.md) ·
[26.2](PORT_26_2.md) · [26.4](PORT_26_4.md) · [26.4.1](PORT_26_4_1.md)。
前 3 条已有 NeoForge 线；后 2 条在取证快照中没有，教程只是经维护者授权后建线的方案。
本次编写没有改动或创建这些目标线。所有固定 SHA 是可复现的**快照，不是永远最新的 HEAD**；
开工和合并前都要重新核对目标、NeoForge 26.3 和对应 Fabric 姊妹线是否前进。

> 目标是对三棵树的全部内容作出有证据的处置，不是机械复制文件。当前 26.3 仍是未发布
> 候选：尚不能声称与姊妹全量语义等价，也不能继承其 CI、许可或游戏验收。五项弹源
> 重入 XFAIL、热像遮挡反例、嵌套世界渲染重入和跨加载器语义差异仍开放。具体以
> [当前状态](../../PORTING_STATUS.md)、[生产差异审计](../../records/SISTER_263_FULL_AUDIT_1E7D2FA_20261203.md)
> 及 [LR 候选记录](../../records/SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md)为准。

## 0. 开工门槛与职责

1. 先读目标线自身的 `AGENTS.md`、`CHARTER.md` 和状态文档。Fabric 负责提供游戏语义与
   可比较的测试，不照搬 Fabric 的注册、事件、网络或构建表面；MUKSC 渲染代码不复制。
   不得接触、下载或反编译 CurseForge `tacz-port` jar。目标线既有独立修复不可被整树覆盖。
2. 本次 NeoForge 26.3 参照固定为
   [`6c5ddd3cf0e6197b90e978580f0015f427270980`](https://github.com/q14433686-arch/TaCZ_Renovated/tree/6c5ddd3cf0e6197b90e978580f0015f427270980)；
   它是尚未实机验收的源码候选。其前一个代码点 `a95baec` 的构建与正式 JUnit 192/192
   通过不代表目标线通过，也不代表最终 clean build 或许可通过。
3. 固定目标 HEAD、26.3 参照 HEAD、**对应** Fabric HEAD，记录版本、远端、JDK、Gradle、
   NeoForge、可选 Mod、用户存档和枪包备份。请用户/维护者先批准新线及可能的公开分发；
   未批准时只做只读盘点。新线尚不存在时，以 26.3 当作**规划起点**，不是伪造目标 HEAD。
4. 每个工作包建立清单：目标现状、26.3 行为、对应姊妹行为、接收方案、证据/测试及责任人。
   目标独有修复、旧档兼容和被替代路径都必须保留记录。每次上游 HEAD 前进，重新比较并复审。

## 1. 生成三方全树账本，不漏同字节和单侧路径

以下命令由维护者在已有两个 Git checkout 的环境执行；只读 Git 对象，不切换分支、不改源码。
`NEO_REPO` 为 NeoForge 目标仓，`FAB_REPO` 为公开的
[`TaCZ_Refabricated_Unofficial`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial)。
先在对应版本教程中设置 `TARGET_SHA`、`SISTER_SHA`；若对象缺失，由维护者 fetch 含它们的
commit/ref 后重试。新线未创建时的 `TARGET_SHA` 仅可设为规划起点，建线后必须重做账本。

```bash
# 在目标 NeoForge checkout 根目录；按自己的实际位置调整 FAB_REPO。
export NEO_REPO="$(git rev-parse --show-toplevel)"
export FAB_REPO="$HOME/src/TaCZ_Refabricated_Unofficial"
export SOURCE_SHA=6c5ddd3cf0e6197b90e978580f0015f427270980
# TARGET_SHA 和 SISTER_SHA 由对应版本教程提供并 export。
git -C "$NEO_REPO" cat-file -e "${TARGET_SHA}^{commit}"
git -C "$NEO_REPO" cat-file -e "${SOURCE_SHA}^{commit}"
git -C "$FAB_REPO" cat-file -e "${SISTER_SHA}^{commit}"
export AUDIT_DIR="$(mktemp -d "${TMPDIR:-/tmp}/tacz-port-audit.XXXXXX")"
python3 - <<'PY'
import csv, os, subprocess
from pathlib import Path

neo, fab = os.environ['NEO_REPO'], os.environ['FAB_REPO']
target, source, sister = (os.environ[k] for k in ('TARGET_SHA', 'SOURCE_SHA', 'SISTER_SHA'))
out = Path(os.environ['AUDIT_DIR'])
def git(repo, *args):
    return subprocess.check_output(['git', '-C', repo, *args])
formats = {git(repo, 'rev-parse', '--show-object-format').decode().strip() for repo in (neo, fab)}
if formats != {'sha1'}:
    raise SystemExit(f'Object formats need separate comparison: {formats}')
def tree(repo, commit):
    result = {}
    for row in git(repo, 'ls-tree', '-r', '-z', '--full-tree', commit).split(b'\0'):
        if not row:
            continue
        header, path = row.split(b'\t', 1)
        mode, kind, oid = header.decode('ascii').split()
        result[os.fsdecode(path)] = f'{mode}:{kind}:{oid}'
    return result
left, middle, right = tree(neo, target), tree(neo, source), tree(fab, sister)
paths = sorted(left.keys() | middle.keys() | right.keys())
same = 0
with (out / 'all-paths.tsv').open('w', encoding='utf-8', errors='surrogateescape', newline='') as f:
    w = csv.writer(f, delimiter='\t', lineterminator='\n')
    w.writerow(['path', 'target_mode_type_oid', 'neo263_mode_type_oid',
                'fabric_mode_type_oid', 'relation', 'decision', 'owner', 'evidence'])
    for path in paths:
        a, b, c = left.get(path), middle.get(path), right.get(path)
        equal = a is not None and a == b == c
        same += equal
        w.writerow([path, a or '-', b or '-', c or '-',
                    'same-all' if equal else 'different-or-absent', 'OPEN', '', ''])
(out / 'commits.txt').write_text(f'target={target}\nneo263={source}\nfabric={sister}\n', encoding='utf-8')
print(f'{len(paths)} tracked paths; {same} same-all; {len(paths)-same} different/absent')
print(f'Review all rows: {out / "all-paths.tsv"}')
PY
```

账本包括生产代码、所有资源根、配置、构建/CI、测试、文档和顶层 blob；保留文件 mode，
不会把符号链接、可执行文件或 gitlink 当普通源码。它**只列已跟踪路径**，不展开 jar、
gitlink 或运行时生成文件；分别清点构建生成目录、外部资源包及嵌套归档。即使三边 blob
相同，也要检查目标加载、注册、调用和实际资源胜出顺序；改名/搬目录的路径要按功能配对。
同路径不同、单侧独有、排除编译的源码不能自动判定“缺失”或“完成”。

按模块将每行由 `OPEN` 改为 `ported`、`target-preserved`、`loader-replacement`、
`not-applicable` 或 `blocked`，写明对应目标路径、语义、来源 SHA、真实 API、测试/回执和
不适用理由；`blocked` 不计完成。不能以字节相等、对方没有此功能或文件数达标关闭行为项。
对照 `sourceSets`、`processResources`、`exclude`、嵌套依赖、许可证和最终 jar，再按功能
复核；经批准的暂缓项要可见，不能偷偷排除生产源码或写 no-op 充数。

### 旧姊妹线的归档资源

1.21.11 与 26.1.2 的固定 Fabric 快照都把
`resources/tacz-26.1.2-source-and-resource-bundle.jar` 用作 fallback；显式源码资源优先，
还要遵守 `resources/retired-default-pack-paths.txt` 与各自 `processResources` 的排除项。
因此只数 `src/main/resources` 会漏掉大量实际输入，也不能把 jar 中的 Java/元数据都当成
有效生产资源。先记录固定 blob，再**只读列出**归档内容（不执行其中代码、不直接解压到源码）：

```bash
git -C "$FAB_REPO" cat-file blob "${SISTER_SHA}:resources/tacz-26.1.2-source-and-resource-bundle.jar" > "$AUDIT_DIR/sister-bundle.jar"
python3 - "$AUDIT_DIR/sister-bundle.jar" "$AUDIT_DIR/sister-bundle.tsv" <<'PY'
import collections, csv, hashlib, sys, zipfile
with zipfile.ZipFile(sys.argv[1]) as z, open(sys.argv[2], 'w', encoding='utf-8', newline='') as f:
    entries = [i for i in z.infolist() if not i.is_dir()]
    counts = collections.Counter(i.filename for i in entries)
    w = csv.writer(f, delimiter='\t', lineterminator='\n')
    w.writerow(['path', 'uncompressed_bytes', 'sha256', 'duplicates'])
    for i in entries:
        h = hashlib.sha256()
        with z.open(i) as src:
            for chunk in iter(lambda: src.read(1024 * 1024), b''):
                h.update(chunk)
        w.writerow([i.filename, i.file_size, h.hexdigest(), counts[i.filename]])
    print(f'{len(entries)} archive entries; {sum(n > 1 for n in counts.values())} duplicate names')
PY
```

按 pinned 构建脚本合并主根、fallback、retired 和其他 source root，逐个解释同名胜出者；
再与**实际成品**及许可账本核对。不要把整份旧归档复制到 NeoForge，也不要仅以归档中的
路径/CRC 认定相同。处理不可信归档时先限制大小与资源消耗；上述命令会读取解压后的字节。

## 2. 分批实施：每批先失败用例，再本线实现，再证据

| 顺序 | 全量核查范围与必要行为 | 必须附带的反例/边界 |
|---|---|---|
| A 基础和注册 | 主/客户端初始化、registry、attachment/组件、配置、AT、mixin、optional Mod、旧存档升级；区分目标独有修复。 | 专服 common 类加载不解析客户端类；无可选 Mod 启动；旧世界回读和未知键处理。 |
| B 包与同步 | 全部默认包、索引、语言、loot/recipe、codec、overlay、目录/ZIP、转换器、注册表 reload；比较最终有效图。 | 版本谓词、路径穿越/非法 ID、损坏 JSON、覆盖顺序、目标版本 metadata；转换输出到新目录并重新加载。 |
| C 网络 | payload registrar、方向、版本、optional `ItemStack`、数据限额、分片、旧通道及 LR spawn。 | 客户端来源连接检查；乱序/重复/超限/缺片、换服及断连后旧包；仅完整合法数据可替换。`lr2` 为本 26.3 必需协议，不能假定与 `lr1` 或目标新实现兼容。 |
| D 枪械与弹源 | 有限/无限备弹、弹膛、缩容、卸弹、配件/OEM、Lua API、动画和重生；保留目标 provider 扩展。 | 扣退守恒、拒绝/取消、重入/销毁、饱和、旧 API 二进制及槽状态；记录 5 个 XFAIL，不以普通 infinite 推导重生语义。 |
| E 方块和 UI | 工作台、展示柜、弹药库、标靶、雕像、菜单与存档、掉落、配方书；JEI/REI 各自的同步刷新。 | 任一半方块拆除、一次掉落、旧档、双客户端、晚同步及 `/reload`；查看器展示不代表服务端可合成。 |
| F LR 与输入 | 近战、背刺、盾、效果、爆炸、抛掷物、冷却、声音、粒子、PAL、HUD3、配置和按键。 | 对照各自姊妹；不存在于某旧姊妹但存在于 26.3 的项仍须列入三方决策。验证事件优先级、吸收前后、原栈与换手、连段、重绑、断连。 |
| G 渲染与可选集成 | 目标手部/相机、第一/第三人称、mesh、经典/目标 PIP、光影、GUI、粒子、发光、透明及图形资源生命周期。 | 查询**目标** pass、方法 descriptor、线程和资源所有权；reload/断线/换世界、嵌套 render、遮挡、Iris 与不同后端分别测试。不得把替身或另一版本画面当实机。 |

默认包的四份修改 Lua 与 `finishMagazineReloadFromReserve` 的程序接口必须成对审查；
旧 HUD3 回退前备份 `config/tacz/view-profiles/`。易燃伤害吸收前/后、铁砧事件先后、
被动盾与另一手主动盾、背刺未标记第三方事件、`destroyMultiplier` 和爆炸射线均有
已知差异；按 [LR 记录](../../records/SISTER_263_LR_CANDIDATE_FOLLOWUP_20261203.md)
逐项确定，不得宣称本候选已解决。

## 3. API 和 descriptor 取证，不把源码猜测当发行 ABI

对每个非平凡调用，在记录中写：目标 MC/NeoForge **构件版本和来源**、类、方法、JVM
`descriptor`、`static`/可见性、事件总线与阶段、线程/所有权、源码链接或实际 class 字节码、
调用点与测试。mixin 再记录目标 owner、重载、`@At`、ordinal、`require`、目标 class 字节码与
实机注入日志。1.21.11 要特别保存目标使用的 mappings；26.x 不能拿其他版本的 descriptor
冒充本线。源码版本与实际解析的 artifact 不一致时，**以目标 artifact 复核后再决定**。

先完成一次目标编译，从 Gradle/IDE **实际解析的目标 compile classpath** 记录每个 jar 的
路径和 SHA-256。下面的 Linux/macOS 示例在目标 checkout 根目录运行，借临时 Gradle init
脚本输出 root 项目的 classpath，不改项目构建文件；`AUDIT_DIR` 使用前面的临时目录。
如果目标工程结构改变而任务不可用，须按实际 Gradle 项目重新取值，不能改用猜测的 jar。

```bash
cat > "$AUDIT_DIR/audit-classpath.gradle" <<'EOF'
gradle.projectsEvaluated {
    def target = gradle.rootProject
    target.tasks.register('writeTaczAuditClasspath') {
        doLast {
            new File(System.getenv('AUDIT_DIR'), 'target-classpath.txt').text =
                target.sourceSets.main.compileClasspath.asPath
        }
    }
}
EOF
./gradlew compileJava writeTaczAuditClasspath -I "$AUDIT_DIR/audit-classpath.gradle" --no-configuration-cache --no-daemon
export TARGET_CP="$(cat "$AUDIT_DIR/target-classpath.txt")"
python3 - <<'PY'
import csv, hashlib, os
from pathlib import Path
cp = os.environ['TARGET_CP']
if not cp:
    raise SystemExit('Empty compile classpath')
missing = []
with (Path(os.environ['AUDIT_DIR']) / 'target-classpath.tsv').open('w', encoding='utf-8', newline='') as out:
    w = csv.writer(out, delimiter='\t', lineterminator='\n')
    w.writerow(['path', 'sha256_or_directory'])
    for name in cp.split(os.pathsep):
        p = Path(name)
        if p.is_file():
            h = hashlib.sha256()
            with p.open('rb') as src:
                for chunk in iter(lambda: src.read(1024 * 1024), b''):
                    h.update(chunk)
            w.writerow([name, h.hexdigest()])
        elif p.is_dir():
            w.writerow([name, 'directory: review contents separately'])
        else:
            missing.append(name)
            w.writerow([name, 'MISSING'])
if missing:
    raise SystemExit(f'Classpath entries missing: {missing}')
PY
# 二选一：旧两线用 IItemHandler；26.2 及以后先核 ResourceHandler 是否存在。
# javap -classpath "$TARGET_CP" -p -s net.neoforged.neoforge.items.IItemHandler
javap -classpath "$TARGET_CP" -p -s net.neoforged.neoforge.transfer.ResourceHandler
# 查询本项目已编译类时，还要将 build/classes/java/main 加入 classpath（Windows 调整分隔符）。
javap -classpath "build/classes/java/main:$TARGET_CP" -p -s com.tacz.guns.api.item.ammo.AmmoSourceRegistry
```

找不到类、descriptor 不同、来源不明、target class 未进入 classpath 或只有替身时均记
`OPEN`，不能用 `require=0`、吞异常或改预期来制造 PASS。`javap` 只证明所读 class 的
形状，不证明运行时变换后仍相同；事件顺序、生命周期和画面还需真实环境验证。

## 4. 每条线自己的 CI、真实 jar 和人工验收

只在经授权的**目标 checkout / PR** 执行；选对应教程的 JDK 和测试任务：

```bash
java -version
./gradlew --version
bash scripts/check_release_consistency.sh --strict
./gradlew clean build --console=plain --stacktrace --no-daemon
./gradlew compileJava --console=plain --stacktrace --no-daemon
git diff --check
```

缺脚本/任务、0 tests、`NO-SOURCE`、跳过、依赖下载失败、缓存旧结果或 CI 被路径过滤，
均不得写 PASS。先列 `./gradlew tasks --all`，检查 `check` 的实际依赖、JUnit XML 中
`tests/failures/errors/skipped` 和关键测试名；静态/fixture、正式集成、GameTest 各自计数。
`build` 和 `compile-check` 的当前版本常忽略纯 Markdown；必要时由有权限的维护者对正确
ref 手动触发对应 `workflow_dispatch`，并确认工作流在默认分支可被调度。对于 PR，记录
head、base、GitHub 虚拟 merge SHA 及各 run 的实际 `head_sha`；dispatch/push 的 ref 和 SHA
也要单独核验。目标工作流可能向 `arena/**` 回写日志并改变 HEAD：不要把回写后的旧 run
误认成新 HEAD 结果，应改为保存 artifact/日志或经维护者批准调整工作流，再重测。

针对目标线适配 26.3 的 `tests/isolated`、`scripts/run_isolated_tests.py`、
`scripts/verify_release_jar.py` 和其测试：这些工具固定了 26.3 的 Java/API、路径、协议、
嵌入库与资源账本，**不会自动适用于其他版本**；先修改假设并加入缺类/缺测试失败的自检。
隔离测试是替身，不代替真实 Gradle 或游戏；`--fail-on-known-issues` 当前会因 XFAIL 返回 2。
网络限流应记录失败与重试；若明确使用第三方镜像，依赖需逐个核对固定摘要，不能静默换源。

构建后由维护者选择唯一的**生产** jar（不是 sources/dev jar），记录文件 SHA-256、条目、
版本和测试日志；如果使用 CI artifact，同时区分外层 artifact 压缩包与内层 jar 的哈希。
在 Linux 上的只读检查示例：

```bash
ls -lh build/libs/*.jar
read -r -p '生产 jar 的实际路径: ' JAR
test -f "$JAR"
sha256sum "$JAR"
python3 - "$JAR" "$AUDIT_DIR/jar-entries.tsv" <<'PY'
import collections, csv, hashlib, sys, zipfile
with zipfile.ZipFile(sys.argv[1]) as z, open(sys.argv[2], 'w', encoding='utf-8', newline='') as f:
    entries = [i for i in z.infolist() if not i.is_dir()]
    counts = collections.Counter(i.filename for i in entries)
    w = csv.writer(f, delimiter='\t', lineterminator='\n')
    w.writerow(['path', 'uncompressed_bytes', 'sha256', 'duplicates'])
    for i in entries:
        h = hashlib.sha256()
        with z.open(i) as src:
            for chunk in iter(lambda: src.read(1024 * 1024), b''):
                h.update(chunk)
        w.writerow([i.filename, i.file_size, h.hexdigest(), counts[i.filename]])
    dup = [name for name, n in counts.items() if n > 1]
    if dup:
        raise SystemExit(f'duplicate jar entries: {dup[:10]}')
    print(f'{len(entries)} outer entries inventoried; inspect metadata and nested jars separately')
PY
```

与源根和构建规则核对 `META-INF/neoforge.mods.toml` 的 modId、版本和依赖范围、各 mixin
声明/编译 class、AT、默认包有效文件与 Lua、资源冲突、语言、着色器、Jar-in-Jar 的
metadata/内层内容、许可证和 NOTICE。上述列表脚本只给条目哈希，**不判断应存在什么、
是否可运行或是否合法**。应把目标专属规则变成失败即停止的 CI 审计并测试缺文件/重复/篡改。

### 不可替代的真实验证

使用同一目标 commit 的生产 jar，按 [L0–L3/L2.5 手册](../../DEDICATED_SERVER_TEST.md)
执行无可选 Mod 客户端、专服、两个客户端、目录/ZIP 包、换服重连、`/reload`、失效数据、
多人装卸弹及目标特色模块；无设备记 OPEN。记录 CPU/GPU、驱动、游戏/加载器/依赖 pin，
分别核验 OpenGL、Vulkan、Iris 与 shader（是否可用以该版本为准），同一场景比较无光影、
遮挡、经典/PIP、第一/第三人称、屏幕与世界重入。可选 JEI、REI、PAL、Carry On 等分别
安装和缺席测试；不因另一个平台/版本通过而继承。

## 5. 许可、撤回与回执

默认枪包声明 `CC BY-NC-ND 4.0`；四份修改 Lua 的适用范围和修改后分发授权尚待权利人
确认。LR 原作资源是 ARR，作者的非正式非商业意见及撤回条件见
[NOTICE](../../../LICENSES/LRTactical-Assets.NOTICE.md)；该意见是否覆盖其他版本/仓库和
全部作者尚未确认。**公开源码 PR/合并也可能构成分发**。复制、合并或发行前须由维护者
核对权利人、范围、书面依据及成品；没有确认不能写“已授权”或“合规”，也不能以 CI
替代许可决定。代码、默认包、第三方库、字体/声音/图像分别核对
[`LICENSES.md`](../../../LICENSES.md)。

本线 LR 账本是 306 条：273 `ship`、24 `skip`、6 `override-main`、3 `merge-main`。
目标需要自己的逐项来源、合并键、NOTICE 和占位/撤回验证；绝不对 Fabric 姊妹源码运行
`port_lrtactical_assets.py --remove`。即便经适配，也只在备份后的**目标临时副本**演练；
预检非事务，`--verify-withdrawn` 不搜索改名副本、不删除 `skip`，不能当完整法律清理证明。

每批交接必须填：目标线/目标基线与最终 SHA、26.3/Sister SHA、逐项账本与未搬项、
API/descriptor 证据、CI run 与测试数/跳过/XFAIL、生产 jar 哈希与内容审计、实际专服/双端/
GPU/可选 Mod 矩阵、许可依据、剩余风险和责任人。未执行写 `OPEN`；不适用写 `N/A + 理由`。
合并源码、CI 绿色、发布和实机/许可验收是不同决定。
