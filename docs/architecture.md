# 架构

OEnhance 按“契约、领域、适配、注入、界面、组合根”分层。依赖只能向下，禁止反向引用。

| 模块 | 职责 | 允许依赖的内部模块 |
| --- | --- | --- |
| `:contract` | 跨层模型、设置编解码、功能依赖规则、文案生成与运行时 i18n | 无 |
| `:domain` | 功能目录、状态聚合、仓储端口和业务规则 | `:contract` |
| `:data` | SharedPreferences 持久化、schema 迁移和仓储实现 | `:contract`、`:domain` |
| `:platform` | 设备、系统和安装包信息探测 | `:contract`、`:domain` |
| `:inject` | 宿主档案、适配器注册、安装报告、YukiHook 与远程配置读取 | `:contract`、`:domain` |
| `:designsystem` | Coui2 主题与 Tabler 图标语义封装 | 无 |
| `:ui` | 状态驱动的 Coui2 设置页 | `:contract`、`:domain`、`:designsystem` |
| `:app` | 组合根、Activity、YukiHook 配置发布器、Manifest、资源和 Xposed 元数据 | 全部运行模块 |

## 硬边界

- `:contract` 与 `:domain` 是纯 JVM 模块，不得引用 `android.*`。
- `:ui` 只依赖领域端口和展示模型，不得依赖 `:data`、`:platform` 或 `:inject`。
- `:inject` 不得依赖 AndroidX、Compose、Coui2、Tabler、`:ui`、`:data` 或 `:platform`。
- `:designsystem` 不依赖任何业务模块，业务图标只能经语义枚举映射到 Tabler。
- 所有功能模块通过 `:domain` 的端口接入数据能力，具体实现由 `:app` 组装。
- `:inject` 只通过 YukiHook preferences 读取远程配置。配置不可用、协议过新或适配器不匹配时使用安全默认值或保持原生行为。
- 用户可见文案只从 `locals/<locale>.json` 生成；`:ui` 与 `:inject` 都通过生成的 `Strings` 键和 `I18n` 读取。
- 模块外观设置只保存在本地；远程 Hook 配置由 `SettingsCodec.encodeForHooks` 显式筛选。

`tools/verify-architecture.py` 会在 `verifyArchitecture` 和 `gate` 任务中检查 Gradle 依赖边与源码 import。

## 宿主版本隔离

`HostProfile` 在每次模块进入宿主进程时记录 Android API、ColorOS 版本、机型、构建号和已知组件版本。功能不再直接依赖散落的 `Build.VERSION.SDK_INT` 判断。

- `HookCompatibility` 同时匹配 Android API、ColorOS 主版本和组件版本范围。
- 每个安装器在 `HookRegistry` 中用稳定的 `featureId`、`adapterId` 和兼容范围登记。
- 截屏录屏按 Android 13、Android 14–16、Android 17 及以上选择不同 `CapturePlatformProfile`。
- 小布输入法的混淆宿主入口集中在 `XiaobuHostProfile`，不匹配或组件缺失时不会加载。
- 新系统版本只需新增或调整对应适配器，不应修改其他功能和设置页。

## 安装与诊断

`YukiHookEntry` 只负责取得 `HostProfile`、向 `HookRegistry` 请求安装计划，并按系统或应用进程装载已接受的适配器。

`OEnhanceHooker` 自动统计目标发现数、实际安装数和失败项，结束时写入结构化安装报告。报告和宿主档案进入现有日志缓冲，可随日志导出。结果区分为：

- `INSTALLED`：目标均已安装。
- `PARTIAL`：只安装了部分目标或存在非致命失败。
- `NO_TARGET`：适配器加载成功，但当前宿主没有发现可安装入口。
- `FAILED`：安装过程中出现异常，未成功安装 Hook。
- `UNSUPPORTED`：API、ColorOS 或组件版本不在适配范围，适配器不会加载。

## 配置协议

`SettingsCodec` 是设置键、类型、默认值和归一化的唯一映射来源。

- 本地配置继续使用 `KEY_SCHEMA_VERSION`；加载旧 schema 时只写回已知键，未知键不会被清空。
- 远程配置附带 `hook_wire_schema_version` 与单调递增的 `settings_revision`。
- 远程读取器按修订号缓存不可变设置快照；遇到未来协议版本时回退到安全默认值。
- Core Patch 的选项依赖在 `EnhancementSettings.withCorePatchOption` 中双向执行：依赖项不能脱离前置项开启，关闭前置项会同时关闭依赖项。

## 扩展新功能

1. 在 `:contract` 声明功能标识、设置字段、依赖与归一化规则。
2. 在 `:domain` 实现目录与用例，并新增端口接口。
3. 在 `:data` 或独立能力模块实现端口。
4. 在 `:inject/feature/<feature>` 实现宿主适配器和纯策略测试，不直接写进程分发。
5. 在 `HookRegistry` 登记 `featureId`、`adapterId`、作用域与兼容范围；入口不再逐个列举 Hook。
6. 在 `:ui` 增加基于状态与回调的页面，具体依赖由 `:app` 注入。
