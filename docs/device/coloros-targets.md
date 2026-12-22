# ColorOS 适配目标

本文记录 `OEnhance` 当前功能的宿主逆向结论，适配基线为 OnePlus 15（`PLK110`）/ ColorOS `17.0.2.301`。

## 状态栏时间显示

### 设置侧

- 控制器：`com.oplus.settings.feature.notification.controller.ClockSecondsModePreferenceController`
- 菜单项枚举：`com.oplus.settings.feature.notification.StatusIconDialogItem`
- 原生菜单只返回 `CLOCK_SECONDS_OFF` 与 `CLOCK_SECONDS_FIVE_MINUTES` 两项
- 关键 Secure 键：
  - `oplus_status_bar_clock_seconds_mode`：`0` 关闭，`1` 五分钟，模块使用 `2` 表示保持
  - `oplus_status_bar_clock_seconds_deadline`：五分钟模式的到期时间；保持模式写入 `Long.MAX_VALUE`
  - `clock_seconds`：兼容旧逻辑的显示开关

Hook 行为：

- `getItems()` 在功能生效时追加标题为 `时分秒 (保持)` 的第三项，复用原生五分钟枚举作为占位对象
- `getCheckedItem()` 在功能生效且当前模式为 `2` 时返回 `2`
- `onMenuSelection()` 拦截下标 `2`，写入模式 `2`、最大截止时间和 `clock_seconds=1`，并刷新菜单显示

### SystemUI 侧

- 控制器：`com.oplus.systemui.statusbar.clock.ClockSecondsController`
- 状态仓库：`com.oplus.systemui.statusbar.clock.data.ClockSecondsRepository`
- 原生 `onUserOrModeChanged(int, int, long)` 只识别模式 `0` 与 `1`，其他模式会调用 `applyOffWithoutTrackLocked()`
- `showSeconds` 组合流对非 `1` 的模式沿用兼容开关 `clock_seconds`

Hook 行为：

- 功能生效且模式为 `2` 时，同步 `clock_seconds=1`、取消到期任务，并写入控制器已应用的用户和模式
- 保持模式下忽略状态栏时钟长按切换，避免被切回五分钟模式
- 功能关闭时，如当前仍为模式 `2`，将模式恢复为 `0` 并清空截止时间与兼容开关
- 超级省电模式仍沿用 ColorOS 原生逻辑，不强制显示秒

## 系统安装器扫描

- Activity：`com.android.packageinstaller.oplus.OPlusPackageInstallerActivity`
- 扫描入口：`t()`；正常确认入口：`B()`
- 扫描面板资源名：`virus_scan_panel`（当前版本字段别名 `D0`）
- 原生 `t()` 会绑定 `oplus.intent.action.CHECK_APK_VIRUS` 服务并展示扫描界面

Hook 行为：

- 功能生效时拦截 `t()`，隐藏扫描面板并调用 `B()` 进入正常安装确认页
- 不修改 `oplus_customize_apk_prescale_switch`，避免同时影响商店建议与网络预扫描逻辑
- 找不到扫描面板或确认入口时回退原生 `t()`

## 状态栏网速刷新间隔

- 控制器：`com.oplus.systemui.statusbar.phone.netspeed.OplusNetworkSpeedControllerExImpl`
- 调度入口：`postUpdateNetworkSpeedDelay(long)`，每次网速更新后以 `4000` 毫秒延迟发送下一次 `MSG_UPDATE_NETWORK_SPEED`（100001）
- 是否显示网速由 `Settings.System.show_network_speed` 控制

Hook 行为：

- 功能生效且延迟大于 0 时，把 `postUpdateNetworkSpeedDelay` 的延迟参数改为 `1000` 毫秒后继续执行原方法
- 延迟为 `0` 的即时刷新（网络切换、屏幕变化等）保持原样
- 关闭功能或找不到入口时保持原生 4 秒刷新并记录日志

## VPN 网络不可用警告

- 宿主进程：`com.oplus.subsys`（静态作用域内的「子系统服务框架」）
- 服务类：`com.oplus.nas.network.vpnmonitor.VpnMonitorService`，随 `NetworkAssistSys` 插件加载
- 弹窗入口：`showNoInternetDialog(String)`
- 弹窗 Activity：`com.oplus.nas/.network.vpnmonitor.VpnMonitorDialogActivity`
- 触发条件：VPN 已连接、前台应用网络评分低于阈值并经过延迟检查

Hook 行为：

- 功能生效时拦截 `showNoInternetDialog(String)` 并直接返回，不再投递弹窗任务
- 插件类未进入宿主类加载器时，回退拦截该进程内指向 `VpnMonitorDialogActivity` 的 `ContextImpl.startActivity(Intent, Bundle)` 调用
- 在按需启动的 `com.oplus.nas`（「网络服务」）进程中同时拦截 `VpnMonitorDialogActivity.onCreate(Bundle)`：功能生效时清空 Intent extras，走 Activity 自带的“无参数直接结束”分支；该进程尚未运行时勾选作用域即可生效，无需重启
- 只跳过提示弹窗，不调用断开 VPN 的接口，不修改 VPN 连接状态与实际网络行为
- 找不到入口时保持原生弹窗并记录日志
- Debug 构建在 `com.oplus.subsys` 进程内注册 `com.lookie.oenhance.DEBUG_VPN_WARNING` 广播自测入口，直接调用 `showNoInternetDialog` 或启动 `VpnMonitorDialogActivity`；Release 构建不包含该入口

## 三指上滑小布记忆

- 宿主进程：`system_server`（LSPosed 作用域 `system`，即「系统框架」）
- 策略类：`com.android.server.oplus.input.exinputservice.globalgesture.OplusMultiGestureThreeStrategy`
- 入口：`handleThreeSwipeUp(int firstPointY, int isTouchPadEvent, Bundle pointBundle)`
- 判定字段：`mIsSupportAimemory`（`com.oplus.aimemory` 已安装）与父类字段 `mHasFingerNoteFeature`（`oplus.software.directservice.finger_flashnotes_enable`）
- 原生行为：两者均为 `true` 且非触控板事件时调用 `startColorDirectservice(pointBundle, mIsSupportGleanerApp)`，向 `com.oplus.gleanerservice` 或 `com.coloros.colordirectservice` 发送 `COLLECT_DATA` 前台服务意图（`triggerType=2`）；否则走三指上滑分屏

Hook 行为：

- 功能生效、非触控板事件且 `mIsSupportAimemory && mHasFingerNoteFeature` 均为 `true` 时拦截 `handleThreeSwipeUp`，直接返回，不再发送小布记忆采集意图
- 触控板事件、非小布记忆分支或功能关闭时调用原方法，不影响三指下滑截屏、三指长按区域截屏、左右滑动切换应用与分屏回退
- 找不到策略类、入口或判定字段时保持原生行为并记录日志

## 版本边界

上述类名和方法名来自 ColorOS 17.0.2.301 的实际 APK，部分安装器方法名经过混淆。其他版本若改名或调整流程，Hook 安装或回退失败只记录日志，不抛出到宿主进程。
