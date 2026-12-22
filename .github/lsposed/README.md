# OEnhance

OEnhance 是面向 ColorOS 的模块化系统增强工具，通过 LSPosed 在系统界面、设置、软件包安装程序、子系统服务框架与网络服务进程内按需加载增强能力。

## 当前能力

- 使用 Coui2 构建设置界面
- 使用 Tabler 图标与统一语义图标映射
- 独立的功能开关框架
- 通过 YukiHook preferences 同步配置
- 展示设备、系统与模块运行信息
- 严格分层的多模块工程与自动架构门禁

## 支持范围

- 目标平台：ColorOS / Android 13 及以上；当前 Hook 入口按 OnePlus 15（PLK110）/ ColorOS 17.0.2.301 适配
- LSPosed API：101 至 102
- LSPosed 作用域：`system`（系统框架）、`com.android.systemui`、`com.android.settings`、`com.android.packageinstaller`、`com.oplus.subsys`、`com.oplus.nas`
- 指令集：`arm64-v8a`

## 安装

1. 下载并安装 APK
2. 在 LSPosed 管理器中启用 `OEnhance`
3. 作用域勾选 `系统框架`、`系统界面`、`设置`、`软件包安装程序`、`子系统服务框架` 和 `网络服务`
4. 首次启用或更新模块后，让作用域进程重新加载模块
5. 从 LSPosed 管理器打开模块设置页，开启需要的功能开关

## 项目

- 源码：https://github.com/lo0kie/OEnhance-lsposed
- LSPosed 模块仓库：https://github.com/Xposed-Modules-Repo/io.github.lo0kie.oenhance
- 许可：[MIT](https://github.com/lo0kie/OEnhance-lsposed/blob/HEAD/LICENSE)
