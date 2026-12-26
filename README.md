# LitematList

在游戏内集中查看与管理多个原理图 / 材料列表，支持材料树溯源、原材料替换、HUD 显示与全屏原理图预览。

当前模组版本：`1.7.10`。

本工程基于 [Fallen-Breath/fabric-mod-template](https://github.com/Fallen-Breath/fabric-mod-template) 的多版本结构，用一个 Gradle 工程同时构建多个 Minecraft 版本。

维护与审查请先阅读[交接文档](docs/HANDOFF.md)，其中包含联动接口说明、构建命令和实机验收清单。

## 功能特性

### 材料列表

- 支持 litematic 原理图与玩家导入的 txt / JSON / CSV 材料列表；同目录可建「项目文件夹」汇总多份列表。
- 【查看材料列表】：忽略 / 置顶、精确物品（带组件）独立成行、替换与取消替换、搜索、排序、手动添加指定数量的物品、导出（txt / csv / json）、重新分析。
- 【查看总材料列表】：合并项目内全部来源；同一物品来自不同来源时按来源折叠，展开后可对每个来源分别执行替换 / 取消替换 / 忽略 / 修改数量（原理图来源不可修改数量）。
- 【查看材料列表】中的同一物品同时存在「材料列表来源」与「手动添加来源」时同样折叠，展开后按来源分别配置。
- 数量修改：材料列表来源可改总计数量；手动来源可单独修改或移除；【修改数量】按钮按固定位置排列。

### 原材料

- 树状图溯源，展示每种原材料的来源层级与数量。
- 层数控制：输入框或图标增减，输入完成点击空白 / 回车 / ESC 即应用并重新分析。
- 同步替换、创造模式排序、树状图缩放（默认开启）、搜索与定位。
- 冗余列表（多出来的物品）、原材料配置（白名单、配方类型优先级）。
- 导出原材料（txt / csv / json）与表式 JSON。

### HUD

- 材料 HUD：字号、行数、锚点 / 比例定位、背景透明度、盒 / 组缺失计数、置顶与忽略、隐藏无缺失。
- 分页显示；可开启【是否支持HUD前移填补】：缺失数量为 0 的物品立即隐藏、后续物品平滑前移，同时保留页码与翻页以查看后面未显示的物品。
- 自定义 HUD 格式（`[name]`、数量、盒 / 组等片段）。
- 【配置】-【颜色】：HUD 物品名称、缺失数量、缺失组数、缺失盒数颜色。
- HUD 界面设置（拖拽定位、实时预览），手动刷新 / 翻页 / 开关等快捷键。

### 其他

- 备货区域与箱子追踪（容器缓存有效期）。
- 3D 全屏原理图预览：选区角点、填充 / 替换工具、渲染层规则面板（含 ± 数值调节）。
- 快捷键：主界面默认 `L+C`（与 Litematica Container Filler 冲突时优先本模组），配置界面默认 `L+V`。

## 支持版本

| 子项目 | 编译 MC 版本 | Fabric 版本声明 | Java |
| --- | --- | --- | --- |
| 1.17.1 | 1.17.1 | 1.17.x | 16 |
| 1.19.4 | 1.19.4 | 1.19.x | 17 |
| 1.20.1 | 1.20.1 | 1.20.1 | 17 |
| 1.21.1 | 1.21 | >=1.21 <=1.21.1 | 21 |
| 1.21.4 | 1.21.4 | ~1.21.4 | 21 |
| 1.21.6 | 1.21.6 | >=1.21.6 <=1.21.7 | 21 |
| 1.21.8 | 1.21.8 | ~1.21.8 | 21 |
| 1.21.10 | 1.21.10 | >=1.21.9 <=1.21.10 | 21 |
| 1.21.11 | 1.21.11 | ~1.21.11 | 21 |
| 26.1.2 | 26.1.2 | >=26.1 <26.2 | 25 |
| 26.2 | 26.2 | ~26.2 | 25 |
| 26.3 | 26.3 | ~26.3 | 25 |
| 26.4 | 26.4 | >=26.4 <26.5 | 25 |

依赖：Fabric API、MaLiLib、Litematica；Mod Menu 仅编译期使用；pinyin4j 打包进模组 jar。

产物 jar 命名为 `litematlist-v<模组版本>-mc<MC版本或区间>.jar`。相邻版本共用 jar 时，通过子项目 `gradle.properties` 的 `minecraft_artifact_version` 指定区间，目前为：

- `1.21-1.21.1`
- `1.21.6-1.21.7`
- `1.21.9-1.21.10`
- `26.1-26.1.2`
- `26.4-26.4.1`


## PlayerControl++ 联动

在根列表的「设置」中将材料上传至 PlayerControl++，也可选择手动列表或整个项目。该选择按世界保存，可从上传区域撤出。TweakerMore 和 HUD 共用普通上传清单，PlayerControl++ 使用独立清单。仅上传到 HUD 不会启用 PlayerControl++ 备货。

`LitematListAPI.getMaterialList()` 返回成品需求，保留精确物品的组件。来源改量、替换、忽略和项目改量均在导出前处理。PlayerControl++ 使用总需求自行计算备货与原料树，其按基础物品归并库存的行为仍由该模组决定。

1.21.6 与 1.21.7 共用一个发行包，1.21.8 使用独立发行包。26.4 尚无对应的 PlayerControl++ 2.2 成品用于联动验证。

## 工程结构

- 主节点为 `versions/mainProject` 指定的 1.21.10。所有版本共用 `src/main/java` 和 `src/test/java`，分支用 `//#if MC ...` 和 `//$$` 表达。仅维护源文件，构建生成的 `versions/*/build/preprocessed/` 不入库。
- 1.17.1 至 1.21.11 使用 Loom 的 `officialMojangMappings()`，发布包转换为 intermediary。26.x 使用未混淆的游戏类名。版本列表、预处理链和依赖分别在 `settings.json`、`build.gradle` 和 `versions/<mc>/gradle.properties`。
- `material` 和 `material/upload` 负责文件格式、数量与上传汇总，`recipe`、`schematic` 和 `preview` 负责配方、原理图与预览。保留根包中的 `LitematicReader.MaterialEntry`、`RawMaterialTreeAnalyzer`、`RecipeTreeNode` 和 `gui.RawMaterialScreen` 的联动入口。
- `client`、`compat`、`integration` 和 `mixin` 管理客户端刷新、版本差异及模组接口。界面位于 `gui`，HUD 和备货分别位于 `hud` 与 `stocking`。

## 构建与发布

使用 JDK 25。Windows 示例命令如下。

```bat
gradlew.bat :1.21.10:build
gradlew.bat buildAndGather
set BUILD_RELEASE=true
gradlew.bat buildAndGather
```

各版本的 `check` 和 `build` 会运行 `materialRegression`。汇总目录为 `build/libs/`，默认产物带 `-SNAPSHOT`。仅显式执行 `deployToInstances` 时才向 PCL 实例复制并替换模组。

GitHub Actions 在分支推送和 PR 上构建、测试并保存全部 JAR。发布前先更新 `gradle.properties` 的 `mod_version`，测试通过后再推送指向该提交的 `v<mod_version>` 标签。工作流核对版本和产物数量后自动创建 GitHub Release 并附上 JAR。标签不匹配会停止发布。
