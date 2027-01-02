# OEnhance

OEnhance 是一个面向 ColorOS 的模块化系统增强工具。项目通过 LSPosed 在系统框架、系统界面、设置、软件包安装程序、子系统服务框架与网络服务进程内按需加载增强能力，并通过独立设置页管理功能与外观选项。

## 当前能力

- Coui2 设置界面与 Tabler 图标
- 设置界面接入 Coui 柔光顶栏、滚动背景模糊与材质浮层
- 独立的功能开关，开启对应功能后即生效
- 启动自检：校验一加品牌与制造商、ColorOS 13+、Android API 33+、非空机型和 `arm64-v8a`，任一失败都会显示不可绕过的退出弹窗
- 界面外观设置：缩放比例、字体大小、主题模式与强调色
- JSON 文案集中管理与运行时 i18n，当前提供中文
- 设置 → 状态栏 → 时间显示中新增 `时分秒 (保持)`，持续显示秒且不会在 5 分钟后自动关闭
- 安装 APK 时跳过 ColorOS 安装器的安全与广告扫描，保留系统确认与安装流程
- 移除降级安装限制：跳过 ColorOS 安装器的旧版本拦截，仍由系统决定是否允许安装
- 状态栏实时网速刷新间隔从原生 4 秒缩短为 1 秒（需系统已开启实时网速显示）
- 流体云自动隐藏：流体云（LiveAlert）显示后按滑杆设置的 5–30 秒时长自动收起（默认 5 秒）
- 隐藏桌面文字：按「应用 / 文件夹 / 文件夹内应用 / 组件」四档隐藏 Launcher 图标文字（需 `com.android.launcher` 作用域）
- 隐藏桌面应用：开启后进入多选应用页（仅列出有桌面图标的应用），隐藏所选应用的桌面图标、文件夹内图标与应用抽屉入口，不改动桌面布局数据库（需 `com.android.launcher` 作用域）
- 解除应用分身上限：解除 ColorOS 应用分身最多 5 个的 clone user 上限（`system` 作用域）
- 允许所有应用分身：解除系统应用与黑名单限制，让更多有桌面入口的应用出现在应用分身「其他应用」列表中并可创建分身（`system` 作用域）
- 移除听力安全提醒弹窗：屏蔽高音量安全提醒，解除音量限制与自动降音
- 移除倒计时：移除系统应用中的各种倒计时，当前支持相册「最近删除 - 彻底删除」确认弹窗的 3 秒倒计时，以及手机管家「添加到白名单」确认弹窗的 5 秒倒计时（需 `com.coloros.gallery3d`、`com.coloros.phonemanager` 作用域）
- 隐藏选中的通知：可勾选要隐藏的系统通知，当前支持「免打扰已开启」「开发者选项已开启」「充电完成」通知（需 `com.android.systemui` 作用域）
- 通知中心日期格式：自定义通知中心顶部日期文字的格式（默认 `M月d日 EEE`，如「1月1日 周五」），提供开关与带实时预览的格式输入弹窗（需 `com.android.systemui` 作用域）
- 隐藏数据活动指示器：用一个总开关与「Wi‑Fi / 蓝牙 / 移动数据」多选弹窗，隐藏状态栏对应图标上的上下行数据活动箭头与蓝牙活动箭头/文件传输活动动画（需 `com.android.systemui` 作用域）
- 解除小布识屏隐私限制：允许小布识屏在带隐私保护的页面上继续提取内容（需 `com.coloros.colordirectservice` 作用域）
- 隐藏开发者模式：在系统框架内拦截普通应用对 `SettingsProvider` 的读取，对普通应用隐藏开发者选项、USB 调试与无线调试的开启状态；系统、shell 与 root 仍读取真实值，不改动设置数据库，也不进入目标应用进程（仅需 `system` 作用域，开关立即生效/失效，无需重新进入已打开的应用）
- 文件选择器默认打开「文件」：应用调起 ColorOS 文件选择器时直接进入「文件」页，不再默认停留在「最近」（需 `com.coloros.filemanager` 作用域）
- 屏蔽 ColorOS 在 VPN 连接下弹出的「无法连接网络」警告弹窗，不会断开或修改 VPN 连接
- 禁止三指上滑唤起小布记忆与内容采集，不影响三指截屏等其他三指手势
- 强制支持应用浮窗：入口先弹出「全部应用 / 指定应用」选择框；全部应用时解除 ColorOS 浮窗兼容名单限制，指定应用时仅对勾选的应用放行，让原本不支持的应用也能以自由浮窗打开
- 强制支持应用分屏：入口先弹出「全部应用 / 指定应用」选择框；全部应用时解除 ColorOS 分屏兼容名单与尺寸限制，指定应用时仅对勾选的应用放行，让原本不支持的应用也能进入分屏
- 长按最近任务卡片的应用图标，直接打开对应应用的系统详情页
- 核心破解 N：通过独立设置页管理降级安装、最低 SDK、签名校验、验证代理、隐藏 API 等十一个开关
- 反禁用截屏录屏：用一个总开关放行受保护窗口、图层截屏标记与最近任务缩略图
- 小布输入法样式：为全部应用启用原生通透材质，提供智能圆角、不透明度与模糊半径
- 启动画面随深色模式：入口先弹出「全部应用 / 指定应用」选择框；全部应用时在夜间对所有非系统应用的系统启动画面生效（旧版排除名单继续保留），指定应用时仅处理勾选的应用；亮色模式保持原生，不改动应用进程自己声明的启动页面
- 多选应用范围：上述三个功能共用圆角模式同款单选弹窗与多选应用页，支持主用户与分身应用按 `(userId, packageName)` 精确选择，模式与名单通过 YukiHook preferences 实时同步
- 右上角菜单会列出当前全部作用域应用，可多选后按系统框架身份重启；受保护的框架与 LSPD 项只展示不可选，与系统网络栈共用进程的「网络共享」只展示不可重启
- 设置 → 应用行为中提供「隐藏桌面图标」开关，通过启用/禁用 `.LauncherAlias` 控制桌面入口，隐藏后仍可从 LSPosed 管理器模块设置打开
- 设置 → 应用行为中提供「记录详细日志」开关：运行时切换 `OEnhanceLog.d` 详细日志的开关状态，切换立即生效/失效，生产包同样记录
- 通过 YukiHook preferences 同步设置，切换功能开关后无需重新构建模块
- 设备、系统和模块信息展示
- YukiHook 模块入口与系统框架 + 应用进程静态作用域
- 统一文案生成、运行时 i18n 与多模块严格分层门禁
- 自动构建、正式签名 Release 与 LSPosed 模块仓库发布流程

## 支持范围

- 目标平台：ColorOS / Android 13 及以上；当前 Hook 入口按 OnePlus 15（PLK110）/ ColorOS 17.0.2.301 适配
- LSPosed API：101 至 102
- LSPosed 推荐作用域：`system`（系统框架）、`com.android.systemui`、`com.android.launcher`、`com.android.settings`、`com.android.packageinstaller`、`com.oplus.subsys`、`com.oplus.nas`、`com.oplus.screenshot`、`com.oplus.appplatform`、`com.oplus.screenrecorder`、`com.oplus.keyboard`、`com.coloros.gallery3d`、`com.coloros.phonemanager`、`com.coloros.filemanager`
- 指令集：`arm64-v8a`

## 安装

1. 从 [Releases](https://github.com/lo0kie/OEnhance-lsposed/releases) 下载并安装 APK
2. 在 LSPosed 管理器中启用 `OEnhance`
3. 勾选推荐作用域；截屏录屏与输入法材质分别需要 `com.oplus.screenshot` 等系统截屏组件及 `com.oplus.keyboard`
4. 打开功能时，模块会通过 YukiHook 检查该功能声明的作用域；缺少作用域时会弹出提示并阻止开启
5. 首次启用时需让各宿主自然重新加载一次模块；之后 APK 更新会触发自动热重载，需要彻底重置作用域进程状态时可在右上角菜单手动重启
6. 从 LSPosed 管理器打开模块设置页，开启需要的功能开关

功能开关只作用于对应进程，关闭后保持或恢复原生行为。若在找不到适配入口的其他 ColorOS 版本上使用，模块会记录日志并保持原生流程。

除用户主动勾选「系统框架」并确认外，模块不会执行设备重启、系统软重启或 LSPD 重启；`system` 作用域新增 Hook 会在系统框架进程下次启动时装载。

「重启作用域应用」会列出全部受支持的作用域应用，并在打开时重新读取 LSPosed 当前勾选状态；未勾选的应用会置灰并标记「未勾选」，不能选择。模块 App 在发送控制广播前还会再次复核当前作用域，只发送仍在 LSPosed 勾选且通过白名单的应用；`system_server` 再校验调用来源和白名单后，才以 UID 1000 的系统框架身份停止所选进程。选中「系统框架」时会先弹窗提醒将要重启系统，确认后结束 `system_server` 进程以重启系统；不会重启 LSPD 或设备，也不会解除用户已勾选的 LSPosed 作用域；系统会按正常策略重新拉起所选应用。「网络共享」与系统网络栈共用 `com.android.networkstack.process`，停止它会让系统框架判定网络栈丢失并崩溃重启，因此只展示为不可重启，App 与系统框架注入侧都不会接受该包。具体边界见 `docs/device/coloros-targets.md`。

## 构建

需要 JDK 21 及以上、Android SDK Platform `37.2` 和 Build Tools `36.1.0`。

```powershell
./gradlew gate :app:assembleRelease
```

- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- Release：`app/build/outputs/apk/release/app-release.apk`

Release 开启 R8、资源裁剪、去除调试日志和旧式压缩打包；未配置发布签名时使用本机 Debug 签名，仅用于开发验证。

## 结构

依赖方向固定为：

```text
contract ← domain ← data
                  ← platform
                  ← inject

designsystem ← ui

app → contract / domain / data / platform / inject / designsystem / ui
```

各层职责和禁止依赖见 [docs/architecture.md](docs/architecture.md)。

## 项目与发布

- 源码：https://github.com/lo0kie/OEnhance-lsposed
- LSPosed 模块仓库：https://github.com/Xposed-Modules-Repo/io.github.lo0kie.oenhance
- 构建、签名与上架流程见 [docs/build-and-release.md](docs/build-and-release.md)

## 许可

OEnhance 原创代码使用 [MIT](LICENSE)。界面组件库为 [COUI](https://github.com/suqi8/coui)（2.3.0，Apache-2.0），Hook 框架为 [YukiHook](https://github.com/HighCapable/YukiHook)（API 1.5.2，Apache-2.0）。

Tabler 的许可需要区分图标设计与本项目实际使用的 Compose 制品：上游 [Tabler Icons](https://github.com/tabler/tabler-icons) 图标设计使用 MIT；`tabler-icons-android:3.52.0` 的 POM 声明 Apache-2.0。两者对应文本均随 APK 分发。COUI、YukiHook 与 Tabler Compose 制品的 Apache-2.0 全文及第三方 NOTICE 位于 APK 的 `assets/licenses/`。

### 上游参考说明

部分功能的宿主接口与可观察行为参考了公开项目，代码按本项目的 YukiHook、远程设置和日志架构重新实现，没有并入上游源码文件、资源或提交历史。各参考项目在对照提交处的许可状态与参考范围如下：

| 参考项目 | 对照提交处许可状态 | 参考范围 |
|---|---|---|
| [Core Patch N](https://github.com/LSPosed/CorePatch) | README 声明 GPL-2.0，提交未附 LICENSE 文件 | 安装限制、签名校验、隐藏 API 等开关语义与 PackageManager 目标入口 |
| [screenshot](https://github.com/muort521/screenshot) | 未提供许可证或许可声明 | 截屏录屏限制相关的系统接口、窗口标志与虚拟显示行为 |
| [XiaobuIME-Material](https://github.com/TendernessGreed/XiaobuIME-Material) | GPL-3.0-only | 小布输入法材质宿主接口、圆角与样式覆盖行为 |
| [HideDevMode](https://github.com/dongdevcom/HideDevMode) | MIT | 开发者选项与 ADB 状态的 SettingsProvider 读取拦截语义 |
| [AdbHide](https://github.com/enchantedglycerin/AdbHide) | MIT | 普通应用与系统 UID 的区分方式及设置键范围 |
| [IAmNotADeveloper](https://github.com/xfqwdsj/IAmNotADeveloper) | MIT | `SettingsProvider#call` Hook 点、剥离 `_track_generation` 缓存标记与系统 UID 放行边界 |

上述参考不改变各上游项目自身的许可与权利归属，本仓库的 MIT 许可仅覆盖原创代码。参考项目、对照提交、上游许可说明及实现边界详见 [上游参考与来源说明](docs/upstream-references.md)；如上游作者认为某处参考需要补充署名或调整，请通过本仓库 Issue 联系。
