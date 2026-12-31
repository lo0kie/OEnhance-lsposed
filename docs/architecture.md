# 架构

OEnhance 按“契约、领域、适配、注入、界面、组合根”分层。依赖只能向下，禁止反向引用。

| 模块 | 职责 | 允许依赖的内部模块 |
| --- | --- | --- |
| `:contract` | 跨层模型、设置编解码、功能依赖规则、文案生成与运行时 i18n | 无 |
| `:domain` | 功能目录、状态聚合、仓储端口和业务规则 | `:contract` |
| `:data` | SharedPreferences 持久化、schema 迁移和仓储实现 | `:contract`、`:domain` |
| `:platform` | 设备信息探测和系统目标页解析 | `:contract`、`:domain` |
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
- 界面文案来自 `ui/src/main/res/values/strings.xml` 的 Android 原生字符串资源表，由 `installI18nBridge(context)` 读成字典后经 generated `Strings` 键和 `I18n` facade 访问。
- 模块外观设置只保存在本地；远程 Hook 配置由 `SettingsCodec.encodeForHooks` 显式筛选。

`tools/verify-architecture.py` 会在 `verifyArchitecture` 和 `gate` 任务中检查 Gradle 依赖边与源码 import。

`gate` 还会运行 `verifyConsistency`（校验 Build Tools、作用域列表与文档一致性）、`detektAll`（静态分析，历史问题收录在 `config/detekt/baseline.xml`）和 `ktlintCheckAll`（基于 `.editorconfig` 的 Kotlin 风格检查，与项目既有排版冲突的规则已关闭）。全部模块单测包括 `contract`、`domain`、`data`、`platform`、`inject`。

## 启动自检

设置应用的 `StartupEnvironmentChecker` 在组合根创建依赖容器之前运行。它一次收集品牌、制造商、机型、ColorOS 主版本、Android API 和 CPU ABI 六项结果，不在首个失败项处短路，因此日志与弹窗都能给出完整的失败集合。

自检策略固定为：制造商和品牌必须是一加，ColorOS 主版本至少为 13，Android API 至少为 33，设备型号不能为空，ABI 列表必须包含 `arm64-v8a`。`com.android.systemui` 与 `com.android.settings` 等宿主进程仍各自通过 `HookCompatibility` 检查版本，不使用设置应用的结果代替宿主判断。

未通过时，主 Activity 不创建 `AppContainer`、不启动导航或模块状态观察，只显示 COUI 根级 `OverlayDialog`。返回键、外部点击与二次返回都不会关闭弹窗；确认与取消按钮都调用同一退出入口，先移除当前任务再结束模块应用进程。此流程只结束设置应用自身，不停止宿主、LSPD 或系统进程。

## 宿主版本隔离

`HostProfile` 在每次模块进入宿主进程时记录 Android API、ColorOS 版本、机型、构建号、用户与 UID、已知组件版本。功能不再直接依赖散落的 `Build.VERSION.SDK_INT` 判断。宿主资料优先使用 YukiHook 暴露的 `systemContext`、`appInfo` 和 `userId` 获取 Package Manager，缺失时才回退到现有的 `ActivityThread` 反射路径。

- `HookCompatibility` 同时匹配 Android API、ColorOS 主版本和组件版本范围。
- 每个安装器在 `HookRegistry` 中用稳定的 `featureId`、`adapterId` 和兼容范围登记。
- 截屏录屏按 Android 13、Android 14–16、Android 17 及以上选择不同 `CapturePlatformProfile`。
- 小布输入法的混淆宿主入口集中在 `XiaobuHostProfile`，不匹配或组件缺失时不会加载。
- 仅当 Package Manager 尚不可用时，依赖组件版本的安装项才会进入延迟集合；其他适配器仍立即安装。`withApplicationReady` 在宿主 Application 就绪后重新解析资料并只安装通过兼容检查的延迟项。
- 新系统版本只需新增或调整对应适配器，不应修改其他功能和设置页。

## 功能目标页

`FeatureDefinition` 分别声明功能行是否带开关以及可选的语义目标页。`:ui` 只根据这两个能力和运行时可用目标选择普通开关、箭头入口或 COUI `SwitchWithDividerPreference`，不再按功能标识写特殊分支。

应用内目标由 COUI 导航栈处理；系统目标由 `:platform` 中按系统版本匹配的适配器解析。适配器先用 Package Manager 确认 Activity 可启动，再交给组合根打开具体 Intent，因此入口只展示给当前系统实际支持的功能。目标不可用时不显示跳转入口并退回普通开关，打开失败时由组合根提示并写日志，不改写功能设置。ColorOS 17 适配器只匹配已验证的 Android API 37 与设置组件版本，未知构建不会猜测页面参数。

## 功能作用域门禁

每个 `FeatureDefinition` 用 `requiredScopes` 声明启用该功能必须具备的 LSPosed 作用域，`:contract` 中的 `LsposedScope` 提供稳定的作用域标识和类型约束。作用域清单与实际 Hook 宿主一致，`:domain` 测试会要求所有可用功能都声明非空清单。

`DashboardUseCase` 是所有功能写入的统一入口。主开关、Core Patch 子开关和小布材质子开关从关变开时，都会通过 `ModuleScopeSource` 读取当前选择；缺少功能定义的作用域时返回拦截结果，不写入设置。关闭功能和不需要激活新能力的数值调整不查询作用域，确保用户始终可以恢复原生行为。

应用层 `YukiHookModuleScopeSource` 使用 `YukiHook.Module.scope.packages`，不自行读取 LSPosed 私有数据库。YukiHook 服务未连接或接口不可用时采用失败关闭策略；组合根收到缺少作用域或查询不可用结果时显示模态提示，功能开关保持关闭。

## 根级浮层宿主

跨页面浮层统一使用 COUI 的根级 `Scaffold` 弹窗宿主，不自行创建或移动独立弹窗层。根内容同时持有 `rememberPageBackdrop`、`rememberMaterialBackdropProvider` 和 `rememberPopupMaterialBlur`，并在内容与浮层外提供 `LocalMaterialBackdrop`、`LocalPopupMaterialBlur`、`LocalPanelMaterialBlur`。这样 `OverlayDialog` 能从根 `Scaffold` 找到 `LocalRootDialogStates`，并从实际页面背景获得透明模糊面板和边缘材质描边；缺少任一提供链时会退回普通实色弹窗。

## 安装与诊断

`YukiHookEntry` 只负责取得 `HostProfile`、向 `HookRegistry` 请求安装计划，并按系统或应用进程装载已接受的适配器。

`OEnhanceHooker` 自动统计目标发现数、实际安装数和失败项，结束时写入结构化安装报告。报告和宿主档案进入现有日志缓冲，可随日志导出。每个经典 `intercept` 安装组都接入 YukiHook 的 `onCallbackFailure` 与 `onInvocationFailure`；失败监听只补充功能、适配器、目标方法与异常上下文，不改变 YukiHook 的恢复或异常传播策略。相同目标的重复失败在 5 秒窗口内合并，下一次报告会写明抑制数量。结果区分为：

- `INSTALLED`：目标均已安装。
- `PARTIAL`：只安装了部分目标或存在非致命失败。
- `NO_TARGET`：适配器加载成功，但当前宿主没有发现可安装入口。
- `FAILED`：安装过程中出现异常，未成功安装 Hook。
- `UNSUPPORTED`：API、ColorOS 或组件版本不在适配范围，适配器不会加载。

## 运行环境与跨进程日志

“关于”和日志导出头使用 YukiHook 的框架名称、API、版本号、模块激活状态、宿主环境、编译时间与运行时信息。这些值只用于诊断，不作为功能门禁；框架服务尚未连接时显示未知，不把一次查询失败解释为模块被禁用。

日志收集通道的请求和响应都带独立的 `LogWire.PROTOCOL_VERSION`。应用发送带 `requestId` 的请求，宿主只在请求协议受支持时返回同版本、同 `requestId`、宿主包名和实际进程名的响应；应用只接受当前请求且来源包匹配的响应，因此旧请求迟到或热重载前后的数据不会污染新的导出。应用还会使用 YukiHook 的 `checkVersionMatch` 记录模块生成版本不匹配的宿主。较大的日志包继续由 YukiHook 数据通道自动分段，不自行实现第二套分块协议。

## 功能生命周期

功能由设置状态驱动安装与注销，不再常驻拦截。生命周期由公共注入层提供：

- `FeatureSpec(feature, alwaysActive)` 是唯一的激活契约：声明功能依赖的设置项，控制类 Hook 使用 `alwaysActive = true`。
- 每个进程只启动一个 `FeatureRuntimeMonitor`，每秒检查一次远程配置修订号，并统一刷新该进程内所有 Hooker；所有 Hooker 共用一个 `RemoteSettingsReader`，每次修订只解码一次设置，热路径直接读取内存快照。
- `FeatureActivationController` 在开启时创建独立 `FeatureResourceScope` 并调用 `onHookHost()`；关闭时先逆序释放 Hook handle、Handler、线程池、Receiver 等资源，再调用该功能的 `restoreNativeState()`，避免业务恢复流程再次被旧 Hook 拦截。
- `own` / `addCleanup` 绑定到当前激活作用域；每次重新开启都会建立新作用域，旧作用域释放后的资源不会泄漏到下一次激活。
- `onSettingsChanged(previous, current)` 只处理功能保持开启时的子选项变化，例如小布材质参数和截屏开关缓存。
- `restoreNativeState()` 必须实现功能自身的业务恢复。例如状态栏秒数写回系统原生模式，最近任务内存信息撤销系统开关与内存字段，上滑多任务面板恢复分屏入口可见性与几何区域，小布输入法刷新当前输入法原生样式。纯拦截功能在该方法中明确切回原生业务状态，随后由公共层注销 Hook。
- 普通关闭走“注销 Hook 与资源 -> 执行功能恢复”的路径；模块代次释放只回收 Hook 与资源，不撤销用户已写入的宿主状态，避免模块更新或热重载把已启用的持久状态重置。

`FeatureLifecycleRegistry` 负责模块代次级回收，`FeatureResourceScope` 负责单个激活周期的资源顺序与幂等释放。功能之间不共享清理列表。

## 系统启动画面随深色模式

`dark_splash` 是纯 `com.android.systemui` 作用域功能，所需作用域在功能目录中声明，关闭后由通用生命周期注销 Hook。它不注册任何应用进程作用域，也不 Hook Activity 的 `setContentView`、应用窗口背景或应用自绘启动页，因此不会改写应用自己声明的启动界面。

SystemUI 侧只在系统处于夜间模式（`UI_MODE_NIGHT_YES`）时处理系统启动画面的两个背景入口；系统亮色模式直接放行原生结果。`SplashViewBuilder#setWindowBGColor(int)` 的浅色底色会按原色相转换为低亮度颜色；`SplashScreenWindowAttrs#getWindowBgImage(Context)` 返回的浅色缓存背景会先克隆，再应用 DarkSplash 同类的暗色翻转矩阵，使亮色变深、暗色变浅并保留色相差异。夜间模式下，ColorOS 会对系统应用再执行一次原生 `makeDark`；模块按应用包名和系统应用标记跳过这些启动画面，避免颜色矩阵与原生流程叠加后把深色重新翻亮。夜间模式判定、浅色判定、颜色转换、翻转矩阵、透明色和已为深色的跳过规则位于纯 Kotlin 策略中并可独立测试。启动图标、签名、绘制顺序与窗口动画保持原生，修改只影响当前功能开启后新生成的系统启动画面。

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
6. 用 `FeatureSpec` 声明激活设置，并在适配器实现 `restoreNativeState()`；保持开启时的子选项变化使用 `onSettingsChanged()`，持久资源使用 `own()` / `addCleanup()`，不手工登记模块级清理。
7. 在 `:ui` 增加基于状态与回调的页面，具体依赖由 `:app` 注入。
