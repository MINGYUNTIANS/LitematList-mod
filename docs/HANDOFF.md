# LitematList 维护交接

本轮以 `bad76c3` 为基线，保留模组版本号 `1.7.10`。当前有 13 个 Gradle 子项目。新增的 Minecraft 1.21.6 和 1.21.7 共用一个 JAR，1.21.8 继续单独构建。版本声明与目标 Java 版本见 [README](../README.md#支持版本)。

## 建议审查顺序

| 提交 | 重点 |
| --- | --- |
| `54fd7ab` | 合并多版本源码，切换官方映射，整理包结构，修复材料、预览、备货和联动逻辑，接入回归测试 |
| `8f4bd55` | GitHub Actions、标签发布条件及成品校验 |
| `bace79f` | 增加 1.21.6 节点，校正 1.21.10 的 Fabric API 依赖 |
| `6922d30` | 统一界面切换，分离文件读取与 Litematica 注入，拆分存档读写，加入真实物品栈和二进制接口检查 |
| `b4f4f7b` | 支持恢复精确物品和手动清单的忽略状态，按来源隔离编辑数据 |

审查大量删除记录时，建议先看 `git diff --stat bad76c3..HEAD`，再按下面的入口阅读共享实现。旧的版本专属 Java 副本和重复资源已收拢，旧合并脚本也已移除。第三方模组若直接引用旧内部包名，需要按新位置检查。PlayerControl++ 2.2 实际引用的入口保留了原有签名。

## 多版本工程

- [settings.json](../settings.json) 决定包含哪些子项目。[build.gradle](../build.gradle) 定义预处理节点和连接顺序，[common.gradle](../common.gradle) 负责依赖、映射、资源和测试。每个节点在 `versions/<版本>/gradle.properties` 声明游戏版本、依赖和运行范围。
- [versions/mainProject](../versions/mainProject) 指向 1.21.10。日常修改放到 `src/main/java`、`src/main/resources` 和 `src/test/java`。预处理分支使用 `//#if MC ...` 和 `//$$`。检查生成结果可查看 `versions/<版本>/build/preprocessed/`，下次构建会重新生成。
- 1.17.1 至 1.21.11 使用 Loom 的 `officialMojangMappings()`，发布时由 `remapJar` 转为 intermediary。26.x 直接使用游戏的未混淆类名和 `jar`。扩展访问权限时同步检查各节点的 access widener、Mixin 字符串目标和描述符。迁移方法可参阅 [Fabric 映射文档](https://docs.fabricmc.net/zh_cn/develop/porting/mappings/)。
- 1.21.6 节点使用 Fabric API `0.128.2+1.21.6`。MaLiLib 0.25.7 与 Litematica 0.23.7 的 Maven 坐标含 1.21.8，两个依赖的元数据均允许 1.21.6 至 1.21.8。26.4 依赖仓库内已有的 `libs/repo`，更新时请检查 JAR 和 POM 是否一起提交。

## 代码入口和变更

| 关注点 | 入口与行为 |
| --- | --- |
| 材料导入与导出 | `material` 处理 TXT、JSON 和 CSV 的转义、列解析与数量边界。`MaterialSourceLoader` 统一获取导入缓存和原理图数据，`LitematicReader` 按修改时间和渲染层签名缓存。 |
| 原材料分析 | `RawMaterialTreeAnalyzer`、`recipe` 和 `RecipeTreeNode` 处理配方选择、递归路径和冗余材料。依赖具体版本的配方访问使用相应的游戏 API。 |
| 客户端与界面 | `client/MaterialRefresh` 合并连续设置变化，`compat/ScreenCompat` 隔离切换界面的版本差异。`gui` 下分开管理列表、浏览器和配置界面。 |
| 上传与备货 | `material/upload` 计算需求，`api` 暴露读取入口，`integration/MaterialListInjector` 只负责普通上传。`stocking` 处理离散选区和实体 UUID，`hud` 处理缺失量、翻页和填补。 |
| 预览 | `preview` 处理渲染、填充、替换和另存。写入失败时应保留已有文件并显示失败提示。 |

### PlayerControl++ 联动约定

在客户端线程调用 `com.litematlist.api.LitematListAPI`。普通上传标志 `LoadedEntry.uploaded` 供 HUD、TweakerMore 和原有 PCA 接口使用。PlayerControl++ 只读取 `MaterialDataStore.playerControlPlusUploaded` 指定的条目，两边可以同时选中不同清单。

| 接口 | 返回约定 |
| --- | --- |
| `isAvailable()` | 当前世界中有可解析的上传选择时为真。选中条目后仍可能因全部忽略或文件缺失而没有需求。 |
| `getMaterialListName()` | 返回选中条目的名称，无选择时返回 `null`。 |
| `getMaterialList()` | 返回成品需求。无选择时为空列表。单行包含物品栈副本、总需求和缺失量。精确物品优先分配背包与潜影盒库存，同一份库存只扣一次。 |

文件清单、手动列表、项目共用 `UploadedMaterials.read`。先处理各来源的改量、替换和忽略，再合并项目并应用项目总量。PlayerControl++ 2.2 取用总需求，自行计算备货和原材料树。其按基础物品归并库存的行为由 PlayerControl++ 决定。本轮未改动该项目。

跨模组更新时重点保留 `LitematicReader.MaterialEntry`、`RawMaterialTreeAnalyzer.TreeResult`、`RecipeTreeNode`、`RawMaterialConfig.currentWhitelist` 及 `gui.RawMaterialScreen` 中的 `displayDepth` 和 `loadOrAnalyze()`。后两项是对方 Mixin 使用的目标。

### 存档与回退

存档位于游戏目录的 `config/litematlist/<世界标识>/persistence.json`。文件条目按路径保存，手动列表和项目用 `manual:`、`project:` 前缀区分。兼容旧版只记录显示名的选择。文件重命名、撤出和切换世界时同步更新选择和缓存。

写入先使用同目录临时文件，优先原子替换。遇到格式损坏会尝试保留 `persistence-*.invalid.json`。若备份失败、读取发生 I/O 错误或世界标识不匹配，会暂停写入该存档。首次实机升级前请复制原有配置目录和待编辑的原理图。需要回退时，关闭客户端，换回原版 JAR 和备份配置，避免旧版误读新增状态。

## 复现构建和测试

使用 JDK 25 和 Python 3.9 或更高版本。下面的命令在仓库根目录的 PowerShell 中运行。Linux 可使用 `bash gradlew` 和 `python3`。

```powershell
.\gradlew.bat :1.21.10:build
.\gradlew.bat --no-daemon buildAndGather
python tools/verify_build.py
```

默认汇总快照包。发行包使用以下命令。同目录的旧包会被同步清理。只有显式执行 `deployToInstances` 才会向配置的本机 PCL 实例复制并替换模组，此次未执行。

```powershell
$env:BUILD_RELEASE = 'true'
.\gradlew.bat --no-daemon buildAndGather
python tools/verify_build.py --release
.\gradlew.bat --no-daemon -I tools/check-1.21.7.gradle :1.21.6:build
Remove-Item Env:BUILD_RELEASE
```

发行包在 `build/libs/`。最后一条 Gradle 命令将 1.21.6 节点临时切换到 Minecraft 1.21.7 与对应 Fabric API，输出到 `build/check-1.21.7/`。该检查独立于常规的 13 节点构建。

有 PlayerControl++ 2.2 成品时，可追加运行下列命令。参数为仅含各版本单份成品的目录。脚本只读取 JAR，使用 Gradle 缓存中的 ASM 和 ASM Tree 9.8 以上版本，也可通过 `--asm` 指定类路径。

```powershell
python tools/verify_playercontrol.py ../PlayerControlpp/PlayerControlpp-MultiVersion/build/libs
```

## 本地验证范围

- Gradle 的 `check` 和 `build` 均包含 [materialRegression](../src/test/java/com/litematlist/MaterialRegression.java)。10 组用例覆盖文件往返、上传选择与合并、库存、真实物品组件、配方递归、刷新时机、HUD 分页、预览保存、备货选区和存档。真实物品测试初始化原版注册表，无需启动游戏窗口。
- [verify_build.py](../tools/verify_build.py) 检查发行包数量、压缩包完整性、入口类、Mixin 配置、Java 字节码版本、访问扩展文件、内嵌依赖及四种语言的关键提示。
- [verify_playercontrol.py](../tools/verify_playercontrol.py) 检查 9 个可用版本的 PlayerControl++ 2.2 成品，逐版核对 17 个成员或 Mixin 目标，并对全部 13 个 LitematList 成品检查独立上传读取路径。报告位于 `build/reports/playercontrol-abi.txt`。本地没有对应 26.4 的 PlayerControl++ 成品。
- 13 个发行包均通过编译、回归测试及成品校验。另在独立目录使用相同源码和本地依赖缓存重新构建快照包，167 个 Gradle 任务全部执行成功，13 个快照包均通过校验。9 组 PlayerControl++ 接口检查、13 组上传路径检查均通过。用 1.21.7 重新编译测试也通过，与 1.21.6 发行包逐项比较，183 个类文件完全相同，只有 JAR 清单不同。

## 发布前实机验收

下列项目尚未在游戏中操作。建议优先用 1.21.6、1.21.7、主节点 1.21.10 和一个 26.x 版本，另用 1.17.1 覆盖旧渲染接口。

| 场景 | 操作与预期 |
| --- | --- |
| 独立上传 | 只向 PlayerControl++ 上传石头 64 个，直接打开备货功能，能读到 64 个石头。给普通上传选择泥土 32 个，HUD 显示泥土，PlayerControl++ 仍显示石头。分别撤出并重进世界，另一边不受影响。 |
| 项目与恢复 | 合并文件、手动列表及项目手动项，改量、替换、忽略其中一个来源。分别恢复两件带不同组件的同类物品，确认只有选中行恢复。重命名后重启，再换世界检查隔离。 |
| 库存和配方 | 背包与潜影盒同时放入普通物品和带组件物品，检查缺失量。打开原材料树，切换配方与深度，检查冗余、循环配方及 PlayerControl++ 的深度同步。 |
| 文件与预览 | 导入含逗号、引号和中文的清单并往返导出。加载带容器和实体的原理图，切换渲染层。全屏预览中选区、填充、替换、另存，重新加载核对方块，确认原文件保留。 |
| HUD 与可选模组 | 验证 `L+C` 主界面和 `L+V` 配置，检查翻页、补位和拖拽。测试间隔选区、重载区块及容器实体。分别在只装必需依赖和加入可用的 TweakerMore、ChestTracker、Syncmatica、PlayerControl++ 后检查启动、Mixin 和日志。 |

构建日志仍包含部分 Minecraft、MaLiLib 弃用提示及 JDK 对 JOML 的警告。客户端渲染、真实 Mixin 注入、第三方模组运行时交互和各声明区间内的全部补丁版本仍需按上表验证。

## GitHub 发布流程

[工作流](../.github/workflows/ci.yml) 在分支推送和 PR 时构建并保存快照产物。发布前确认仓库允许 Actions 运行，并允许发布任务获得 `contents: write`。本次仅完成本地验证，尚未运行远端工作流或发布 Release。

1. 先测试并确认待发布提交，再更新根目录 `gradle.properties` 中的 `mod_version`，选择尚未发布的版本号。
2. 确认该提交的分支构建通过后，将与版本严格一致的 `v<mod_version>` 标签推送到对应提交。其他普通分支推送不会创建 Release。
3. 流程校验标签与版本，运行构建和成品检查，发布任务再次核对标签指向，随后通过 [GitHub CLI](https://cli.github.com/manual/gh_release_create) 创建 Release，附上通过检查的 JAR 和自动生成的说明。标签与版本不符时工作流会失败，避免误发。
