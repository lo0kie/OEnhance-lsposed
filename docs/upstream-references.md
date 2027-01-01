# 上游参考与来源说明

OEnhance 的原创代码按仓库根目录的 MIT 许可证分发。下面记录功能开发时用于核对宿主行为、开关语义和目标接口的项目。本仓库与这些项目的作者或维护者没有隶属或背书关系。

这些项目用于确认公开可观察的行为、类与方法入口、调用关系和兼容性边界。对应功能按 OEnhance 的 YukiHook、远程设置和日志架构另行实现；本仓库没有把上游源码、资源或提交历史并入自己的源码树，也没有将上游项目声称为 OEnhance 的一部分。

## Core Patch N

- 上游：<https://github.com/LSPosed/CorePatch>
- 对照提交：[`1c5d820185331bef5996b4c9b2c889856273e452`](https://github.com/LSPosed/CorePatch/commit/1c5d820185331bef5996b4c9b2c889856273e452)（Core Patch N 1.1）
- 上游自有源码许可：该提交的 `README.md` 声明 GPL-2.0，但仓库当时未提供 LICENSE 文件，README 也未写明 `only` 或 `or-later`；本说明不替上游补充版本范围。
- 参考范围：安装限制、APK 签名验证、旧签名沿用、共享用户签名兼容、隐藏 API、安装验证代理与开发者验证等能力的开关语义，以及 package manager 服务中的目标入口和触发顺序。
- 本仓库实现：`CorePatchSystemServerHook`、`CorePatchSharedUserHook` 及其契约、设置页和文案。代码使用本项目的 YukiHook 生命周期、偏好设置读取、实时开关、失败回退和日志设施实现，不包含上游源码文件。

## screenshot

- 上游：<https://github.com/muort521/screenshot>
- 对照提交：[`c23626c141f1c81f88999fe322c3b1f4989b61f5`](https://github.com/muort521/screenshot/commit/c23626c141f1c81f88999fe322c3b1f4989b61f5)（3.1.6）
- 上游自有源码许可：检查该提交时，仓库未提供许可证文件或明确的许可声明。仓库内 `gradlew` 文件头中的 Apache-2.0 声明属于 Gradle Wrapper 样板，不代表项目自有源码的许可。
- 参考范围：受保护窗口、安全图层、硬件缓冲区、截屏参数和最近任务缩略图链路中需要解除的截图与录屏限制。
- 本仓库实现：`ScreenCaptureHooks.kt` 中的 `ScreenCaptureSystemServerHook`、`ScreenCaptureClientHook`，以及截屏录屏应用端 Hook。相应入口依据 Android 与 ColorOS 接口事实独立实现，目标点与上游观察一致；本仓库没有复制上游源码或资源。

## XiaobuIME-Material

- 上游：<https://github.com/TendernessGreed/XiaobuIME-Material>
- 对照提交：[`49480a232e9e12f92bba111081c34d07eba788f4`](https://github.com/TendernessGreed/XiaobuIME-Material/commit/49480a232e9e12f92bba111081c34d07eba788f4)
- 上游自有源码许可：GPL-3.0-only
- 参考范围：小布输入法通透材质的宿主接口、材质参数入口、圆角和样式覆盖行为。
- 本仓库实现：`XiaobuMaterialHook`、`XiaobuMaterialPolicy` 及设置页。代码按本项目的模块入口、远程设置、缓存和原生回退方式实现，没有复制上游 Kotlin、Java 或资源文件。

## DarkSplash

- 上游：<https://github.com/lo0kie/DarkSplash-lsposed>
- 对照提交：[`7ccb282d541f9459731dfe338f7321ddac2f0f33`](https://github.com/lo0kie/DarkSplash-lsposed/commit/7ccb282d541f9459731dfe338f7321ddac2f0f33)
- 上游许可：MIT
- 参考范围：SystemUI 中系统启动画面的 `SplashViewBuilder` / `SplashScreenWindowAttrs` 入口、浅色背景判定、颜色压暗策略，以及只处理系统启动画面、不进入应用窗口 Hook 的作用域边界。
- 本仓库实现：`SystemUiDarkSplashHook`、`DarkSplashColorPolicy`、`SplashSurfaceDarkener` 及其功能生命周期登记。代码按 OEnhance 的 YukiHook、按需启停、失败回退和日志架构实现；没有并入 DarkSplash 的应用目标清单或应用进程 Hook。

## HideDevMode

- 上游：<https://github.com/dongdevcom/HideDevMode>
- 对照提交：[`e62d8842cb08c1734b17c4e31a8eeaee4f6dfe43`](https://github.com/dongdevcom/HideDevMode/commit/e62d8842cb08c1734b17c4e31a8eeaee4f6dfe43)
- 上游自有源码许可：MIT
- 参考范围：在 system_server 内拦截 SettingsProvider 读取，向普通应用伪造开发者选项与 ADB / 无线调试状态，仅对 appId >= 10000 生效而保留系统与 shell 真实值的 Hook 点选择与开关语义。
- 本仓库实现：`SystemServerHideDeveloperModeHook` 及其契约、设置页和文案。代码按本项目的 YukiHook 生命周期、实时开关、失败回退和日志设施实现，在 system_server 内 Hook `SettingsProvider#call(String, String, Bundle)` 读取入口并返回伪造结果，不包含上游源码文件。

## AdbHide

- 上游：<https://github.com/enchantedglycerin/AdbHide>
- 对照提交：[`063690939a841f5d6d6349fcb9b7569cb5ce92f7`](https://github.com/enchantedglycerin/AdbHide/commit/063690939a841f5d6d6349fcb9b7569cb5ce92f7)
- 上游自有源码许可：MIT
- 参考范围：隐藏开发者模式 / ADB 调试需伪造的三个设置键、普通应用与系统 UID 的区分方式，以及只拦截读取、不改设置数据库的边界。
- 本仓库实现：与 HideDevMode 合并为同一功能，由 `SystemServerHideDeveloperModeHook` 独立实现；未引入上游源码。

## IAmNotADeveloper

- 上游：<https://github.com/xfqwdsj/IAmNotADeveloper>
- 对照提交：[`c5fecab13fb15ca4e0062dc74f96a945153e2e08`](https://github.com/xfqwdsj/IAmNotADeveloper/commit/c5fecab13fb15ca4e0062dc74f96a945153e2e08)
- 上游许可：MIT（Copyright (c) 2025 LTFan）
- 参考范围：在 `SettingsProvider` 包内 Hook 公开的 `SettingsProvider#call(String, String, Bundle)` 读取入口，避开 boot-framework 的方法内联；对普通应用读取移除 `_track_generation` 以避免值进入客户端 `NameValueCache`；以及失败时保持原生行为、系统 / shell 调用放行的边界。
- 本仓库实现：`SystemServerHideDeveloperModeHook` 改为在 system_server 内常驻 Hook `com.android.providers.settings.SettingsProvider#call(String, String, Bundle)`，普通应用读取被管理设置键时始终剥离 `_track_generation`，功能生效时再把返回 `value` 改为 0。仍使用全局开关和 `system` 作用域，没有引入上游的按应用配置、数据库服务或目标应用进程 Hook；代码未复制上游源码或资源。

## 第三方依赖

COUI 2.3.0、YukiHook API 1.5.2 与 `tabler-icons-android:3.52.0` 等第三方制品遵循 Apache-2.0。APK 在 `assets/licenses/apache-2.0.txt` 随包提供许可证全文，并在 `assets/licenses/third-party-notices.txt` 记录组件、来源和 NOTICE 信息。

Tabler 的许可需要区分两层：上游 [Tabler Icons](https://github.com/tabler/tabler-icons) 图标设计使用 MIT，APK 根目录保留其 `tabler-license.txt`；本项目实际声明依赖的 Compose 制品 `io.github.lyxnx.compose.ui:tabler-icons-android:3.52.0` 在其 POM 中声明 Apache-2.0，因此同时随包提供 Apache-2.0 全文。AndroidX 等其余依赖仍遵循其发布制品附带的许可文件。
