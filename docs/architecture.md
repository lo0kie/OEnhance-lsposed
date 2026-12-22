# 架构

OEnhance 按“契约、领域、适配、注入、界面、组合根”分层。依赖只能向下，禁止反向引用。

| 模块 | 职责 | 允许依赖的内部模块 |
| --- | --- | --- |
| `:contract` | 跨层数据模型、功能枚举、文案键生成与运行时 i18n | 无 |
| `:domain` | 功能目录、状态聚合、仓储端口和业务规则 | `:contract` |
| `:data` | 设置持久化及仓储实现 | `:contract`、`:domain` |
| `:platform` | 设备、系统和安装包信息探测 | `:contract`、`:domain` |
| `:inject` | YukiHook 入口、系统框架与五应用进程 Hook、远程配置读取 | `:contract`、`:domain` |
| `:designsystem` | Coui2 主题与 Tabler 图标语义封装 | 无 |
| `:ui` | 状态驱动的 Coui2 设置页 | `:contract`、`:domain`、`:designsystem` |
| `:app` | 组合根、Activity、YukiHook 配置发布器、Manifest、资源和 Xposed 元数据 | 全部运行模块 |

## 硬边界

- `:contract` 与 `:domain` 是纯 JVM 模块，不得引用 `android.*`。
- `:ui` 只依赖领域端口和展示模型，不得依赖 `:data`、`:platform` 或 `:inject`。
- `:inject` 不得依赖 AndroidX、Compose、Coui2、Tabler、`:ui`、`:data` 或 `:platform`。
- `:designsystem` 不依赖任何业务模块，业务图标只能经语义枚举映射到 Tabler。
- 所有功能模块通过 `:domain` 的端口接入数据能力，具体实现由 `:app` 组装。
- `:inject` 只通过 YukiHook preferences 读取模块配置，读不到配置时所有功能默认关闭。
- 每个宿主 Hook 通过 `loadApp` 按包名装载，`system_server` 的 Hook 通过 `loadSystem` 装载；找不到宿主入口时只记录日志并保持原生行为。
- 用户可见文案只从 `locals/<locale>.json` 生成；`:ui` 与 `:inject` 都通过生成的 `Strings` 键和 `I18n` 读取，不保留第二份中文正文。
- 外观偏好（缩放比例、字体大小、主题模式、强调色）属于增强设置快照，但只在模块设置页消费，不写入 YukiHook preferences。

`tools/verify-architecture.py` 会在 `verifyArchitecture` 和 `gate` 任务中检查 Gradle 依赖边与源码 import。

## 扩展新功能

1. 在 `:contract` 声明功能标识、配置快照字段和跨层状态。
2. 在 `:domain` 实现目录与用例，并新增端口接口。
3. 在 `:data` 或独立能力模块实现端口。
4. 如需注入宿主，在 `:inject` 中新增 `YukiBaseHooker` 实现，并在入口 `onHook()` 中通过 `loadApp`（应用进程）或 `loadSystem`（`system_server`）声明目标；该实现不能引用界面或持久化层。
5. 在 `:ui` 增加基于状态与回调的页面，具体依赖由 `:app` 注入。
