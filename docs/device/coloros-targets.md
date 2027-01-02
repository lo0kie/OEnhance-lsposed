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

## 状态栏电池充电图标

- 绑定类：`com.oplus.systemui.statusbar.pipeline.battery.ui.binder.BatteryViewBinder`
- 入口：`bind$updateChargingView(ImageView, StatBatteryMeterView, ChargeIcon)`
- 可见性来源：`ChargeIcon.isVisible`，作用于 `battery_charge_icon` 的 `ImageView`

Hook 行为：

- Hook 以 `alwaysActive` 常驻并记录每个 `ImageView` 的原始 `isVisible`，是否隐藏由当前设置决定
- 功能生效时将 `ImageView` 置为 `GONE`，隐藏充电时的电池闪电图标
- 关闭功能时按记录的原始可见性恢复，开关热切换后不残留隐藏状态
- 设置回调统一 `post` 到主线程执行（`View` 只能在创建它的主线程上更新）

## 状态栏数据活动指示器

- 宿主进程：SystemUI，适配 OnePlus 15（`PLK110`）/ ColorOS `17.0.2.301`
- Wi‑Fi 活动箭头：
  - ColorOS 路径：`com.oplus.systemui.statusbar.pipeline.OplusWifiSignalExImpl$bindEx$1$1.emit`，`$r8$classId == 2` 时 `this$0` 为 `wifi_inout` 对应的 `ImageView`，资源 ID 大于 0 时显示
  - AOSP 路径：`com.android.systemui.statusbar.pipeline.wifi.ui.binder.WifiViewBinder$bind$1$1$5$1.emit` 的 `$activityInView`
- 移动数据活动箭头：
  - ColorOS 普通图标：`com.oplus.systemui.statusbar.pipeline.mobile.ui.view.AbstractOplusStatusBarMobileViewBinder$Binding.updateDataActivity(int)`，字段 `dataActivity`
  - ColorOS BigType 旧版：`BigTypeStatusBarMobileViewBinderLegacy.bindCustEx$updateCustIconFully(ImageView×4, Icon$Resource, int)`，第 2、4 个 `ImageView` 为活动箭头候选槽位
  - AOSP 路径：`com.android.systemui.statusbar.pipeline.mobile.ui.binder.MobileIconBinder$bind$2$2$1$3$1.emit` 的 `$view` 容器
  - Compose 堆叠图标：`OplusStackedMobileIconViewModelImpl.getActivityIndicatorIconResId()` 与 `getActivityContainerVisible()`
- 蓝牙活动指示：`com.oplus.systemui.statusbar.phone.OplusPhoneStatusBarPolicyExImpl.getBluetoothIconRes()` 在 `bluetoothDownloading || bluetoothUploading` 时返回 `stat_sys_bluetooth_acquiring_anim` 传输动画图标；正常连接、电量与断开状态分别由 `BT_BATTERY_BLACK`、`stat_sys_data_bluetooth_connected_ing`（带活动箭头）、`stat_sys_data_bluetooth`（无活动箭头）决定

Hook 行为：

- 以 `alwaysActive` 常驻安装，模块配置决定是否隐藏；读取 `hide_data_activity_indicator_enabled` 与 Wi‑Fi / 蓝牙 / 移动数据三个目标开关（仅在总开关开启时生效）
- 对 View 路径记录每个视图的原生可见性：在宿主更新后按需置为 `GONE`，关闭对应目标或恢复原生状态时按记录恢复；设置变化统一回到主线程处理
- 蓝牙路径在隐藏目标开启时把传输动画图标与带活动箭头的连接图标替换为对应的电量图标（已连接且电量有效）或无活动箭头的普通蓝牙图标，并在设置变化后通过 `updateBluetooth$1()` 让状态栏立即刷新
- Compose 堆叠图标路径隐藏时返回资源 `0` 与容器不可见；通过宿主 Compose Runtime 的 `MutableState` 触发重组，使开关切换后立即刷新
- 找不到类、字段或入口时记录日志并保持宿主原生行为

## 系统安装器扫描

- Activity：`com.android.packageinstaller.oplus.OPlusPackageInstallerActivity`
- 扫描入口：`t()`；正常确认入口：`B()`
- 扫描面板资源名：`virus_scan_panel`（当前版本字段别名 `D0`）
- 原生 `t()` 会绑定 `oplus.intent.action.CHECK_APK_VIRUS` 服务并展示扫描界面

Hook 行为：

- 功能生效时拦截 `t()`，隐藏扫描面板并调用 `B()` 进入正常安装确认页
- 不修改 `oplus_customize_apk_prescale_switch`，避免同时影响商店建议与网络预扫描逻辑
- 找不到扫描面板或确认入口时回退原生 `t()`

## 安装器降级安装限制

- Activity：`com.android.packageinstaller.oplus.OPlusPackageInstallerActivity`
- 版本比较：`K(Uri)` 解析 APK 后读取已安装版本号与 `ApkInfo.k`，当 APK 版本号低于已安装版本号时调用 `S(8)`
- 降级对话框：`S(int)` 在参数为 `8` 时展示旧版本安装提示，用户只能关闭页面
- 正常继续入口：`J()`，执行安装前检查并进入后续确认或安装流程

Hook 行为：

- 功能生效且 `S(int)` 收到降级对话框编号 `8` 时，跳过该对话框并调用 `J()` 继续原生安装流程
- 不修改 `installFlags`，不添加 `INSTALL_ALLOW_DOWNGRADE`，也不 Hook 系统包管理器或 `PackageInstaller` 服务
- 最终是否允许安装仍由系统包管理器判定，系统拒绝时会按原生流程显示安装失败结果
- 功能关闭、读取失败或找不到入口时调用原方法，保留 ColorOS 原生行为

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

## VPN 热点共享

- 宿主：`com.android.networkstack.tethering`（系统共享 APK，运行在 `com.android.networkstack.process`），适配 Android API 35 及以上
- 目标类：`com.android.networkstack.tethering.UpstreamNetworkMonitor`、`com.android.networkstack.tethering.TetheringInterfaceUtils`、`com.android.networkstack.tethering.UpstreamNetworkState`、`com.android.networkstack.tethering.util.InterfaceSet`
- 观测入口：在 `startTrackDefaultNetwork(EntitlementManager)` 原实现完成后，用宿主 `ConnectivityManager` 与 `Handler` 注册只匹配 `TRANSPORT_VPN` 的 `NetworkCallback`，记录 VPN 的 `NetworkCapabilities`、`LinkProperties` 与 `Network`
- 选路入口：`getCurrentPreferredUpstream()` 与 `selectPreferredUpstreamType(Iterable)`；功能生效且观察到 VPN 状态时直接返回该 VPN 的 `UpstreamNetworkState`
- 接口入口：`TetheringInterfaceUtils.getTetheringInterfaces(UpstreamNetworkState)`；原实现返回空、功能生效且上游是 VPN 时，用 VPN 的 `LinkProperties.interfaceName` 反射构造 `InterfaceSet`
- 事件联动：VPN 可用、能力/链路属性变化或断开时，通过 `UpstreamNetworkMonitor.mEventListener.onUpstreamEvent(EVENT_DEFAULT_SWITCHED, null)` 触发共享重新选择上游；开关切换也走同一入口，关闭后回到原生选择
- 生命周期：`alwaysActive` 常驻安装观察器，保证共享监控器只创建一次时也能在功能开启后立即感知 VPN；每个被 Hook 的选择入口都检查 `session.isEffective(VPN_TETHERING)`，功能关闭时原样调用宿主方法；模块卸载时注销 `NetworkCallback`
- 边界：不创建 VPN、不修改 VPN 应用的路由、不直接写 iptables/nft；只改变系统网络共享的上游判定，实际 NAT、DNS、转发仍由 tethering 执行。找不到类、字段、方法或构造器时记录日志并保持原生上游选择

## 状态栏网速刷新间隔

- 控制器：`com.oplus.systemui.statusbar.phone.netspeed.OplusNetworkSpeedControllerExImpl`
- 调度入口：`postUpdateNetworkSpeedDelay(long)`，每次网速更新后以 `4000` 毫秒延迟发送下一次 `MSG_UPDATE_NETWORK_SPEED`（100001）
- 是否显示网速由 `Settings.System.show_network_speed` 控制

Hook 行为：

- 功能生效且延迟大于 0 时，把 `postUpdateNetworkSpeedDelay` 的延迟参数改为用户设置的刷新间隔（默认 `1000` 毫秒，可调范围 `500`–`5000` 毫秒，步进 `100` 毫秒）后继续执行原方法
- 延迟为 `0` 的即时刷新（网络切换、屏幕变化等）保持原样
- 刷新间隔来自远程配置键 `network_speed_refresh_interval_ms`，读取时会再次归一化到合法范围
- 关闭功能或找不到入口时保持原生 4 秒刷新并记录日志

## 流体云自动隐藏

- 宿主进程：SystemUI
- 数据层：`com.oplus.systemui.statusbar.notification.livealert.data.repository.OplusLiveAlertNotificationsRepository`
- 流体云条目加入入口：`addLiveAlert(NotificationEntry, int, int, boolean)`
- 隐藏出口：`access$removeLiveAlert(OplusLiveAlertNotificationsRepository, NotificationEntry)`；从 `liveAlertList` 移除该条并向渲染层发送 `RemoveAction`，只收起流体云，不 dismiss 原通知
- seedling 容器：`com.oplus.systemui.plugins.seedling.capsule.ui.view.CapsuleContainer`（SystemUIPlugin 独立 ClassLoader；通过 `SeedlingPluginManager.onPluginConnected(SeedlingPlugin, Context)` 的 plugin Context classLoader 加载）
- seedling 隐藏出口：`CapsuleContainer.h(ck, boolean)` 更新后，超时调用 `CapsuleView.setHidden(true)`（`CapsuleContainer.f(String key)` 取 view，`getShowingKeyList()` 取当前显示 key）
- 注意：同仓库的 `dismissLiveAlert(String)` 会经 `NotifCollection.dismissNotification` 把通知本身清除，不能用于“隐藏”语义

Hook 行为：

- 功能生效时在 `addLiveAlert` 返回后按 `NotificationEntry.getKey()` 登记计时；到设置的秒数后调用 `access$removeLiveAlert` 让该流体云条目从列表消失
- 系统计时器、录屏等 seedling 胶囊在 `CapsuleContainer.h` 返回后重新登记计时，到秒数后调用 `CapsuleContainer.m()`（`onSwipeRight`）复用手动滑动路径：`tb.w(zj.V0)` → 状态机 `CAPSULE_DISAPPEAR` 原生消失动画（约 300ms，结束后系统自己 `setHidden(true)`）；`contentState == HIDE` 时不再排期
- 时长滑杆范围 `5`–`30` 秒，步进 `1` 秒，默认 `5` 秒；保存在 `fluid_cloud_auto_hide_seconds`
- 同一 key 再次 `addLiveAlert` 时取消旧计时并重新计时；关闭功能或设置变更时取消尚未到期的隐藏计时
- 找不到入口时保持原生显示并记录日志

## 听力安全提醒

- 宿主进程：`system_server` 与 SystemUI
- 系统策略类：`com.android.server.audio.SoundDoseHelper`
- 音量限制入口：
  - `checkSafeMediaVolume(int, int, int)`：判定当前媒体音量是否超过安全阈值
  - `raiseVolumeDisplaySafeMediaVolume(int, int, int, int)`：阻止超过阈值后的音量递增并投递安全提醒
  - `willDisplayWarningAfterCheckVolume(int, int, int, int, String)` 的两个重载：投递提醒并保存待处理音量命令
  - `enforceSafeMediaVolumeIfActive(String)` 与 `enforceSafeMediaVolume(String)`：长时间高音量后自动降低音量
  - `getSafeMediaVolumeIndex(int)`：固定音量设备跳转时返回安全上限
- 蓝牙音量限制：`com.android.server.audio.AudioServiceExtImpl` 的 `getA2dpVolume(boolean, int)` 与 `getBleVolume(boolean, int)`
- 系统提醒出口：`com.android.server.audio.AudioService$VolumeController#postDisplaySafeVolumeWarning(int)`
- SystemUI 提醒入口：`com.android.systemui.volume.VolumeDialogControllerImpl$VC#displaySafeVolumeWarning(int)` 与 `com.oplus.systemui.volume.repository.SafetyWarningRepository#showSafetyWarningH(int)`

Hook 行为：

- 功能生效时跳过安全音量判定与自动降音，固定音量设备与 A2DP / LE Audio 保持调用方请求的音量
- 同时拦截系统框架提醒出口与 SystemUI 弹窗入口，不再展示 `OplusSafetyWarningDialog`，也不触发亮屏或振动
- 每次调用实时读取模块配置；功能关闭、读取失败或找不到入口时调用原方法，保持 ColorOS 原生行为

## 上滑多任务面板分屏入口

- 宿主进程：Launcher（`com.android.launcher`）
- 面板类：`com.oplus.quickstep.rapidreaction.widget.MultiTriggerPanelView`，由 `oplus_overview_panel` 中的 `rapid_multi_trigger_panel_stub` 加载
- 入口枚举：`com.oplus.quickstep.rapidreaction.panelparams.TriggerPanelParams$SelectionOptions`，分屏项为 `SPLIT_WINDOW`（当前混淆字段 `q`，序号 `1`）
- 入口列表：`MultiTriggerPanelView.t`（每项包含入口类型 `a`、普通态视图 `b`、选中态视图 `e`）
- 支持状态：`pr6#i(SelectionOptions, boolean)` 更新 `l/k/m`，`pr6#g(SelectionOptions)` 返回当前项是否可选
- 背景绘制：`gq6#onDraw(Canvas)` 遍历 `r` 中的 `fq6`，按 `fq6.b` 对应的入口类型使用 `fq6.a` Paint 绘制圆角块
- 几何参数：`pr6.c` 指向 `ohb` 子类（当前设备为 `v7a`，三入口面板为 `s7a`）；`ohb#b(int)` 返回 `nhb`（`a` 普通态、`b` 选中展开态、`c` 未选中收缩态），`ohb#a(float, int, int, int)` 计算手势区域轴码，`ohb#e(boolean, boolean, Resources, int, int)` 重新计算各入口矩形
- 原生行为：上滑并按住时出现多任务手势面板，左侧为分屏、右侧为小窗；松手可进入对应模式

Hook 行为：

- 功能生效时在 `MultiTriggerPanelView#o()` 刷新入口可见性后，将分屏项的普通态与选中态视图设为 `GONE`
- 强制分屏项的支持状态为 `false`，并让 `pr6#g(SelectionOptions)` 对分屏项返回 `false`，使左侧区域不可被手势选中；仅剩分屏能力时会进入系统自带的“不支持分屏或小窗”提示
- 在 `gq6#onDraw(Canvas)` 绘制期间临时将分屏背景 Paint 的 alpha 设为 `0`，绘制结束后恢复，避免残留左侧空背景
- 在几何刷新 `ohb#e(...)` 后，把原分屏占用的宽度重新分配给小窗（三入口面板则与小窗、胶囊共同分摊）：剩余入口等宽铺满原面板总跨度，保持原间距并整体居中；展开态与收缩态矩形沿主轴同步对齐到新槽位中心，布局内容随 `nhb.a` 自动居中
- 在 `ohb#a(...)` 返回轴码后，将原分屏/间隙列重新映射到最近的剩余入口列，使空出的整块区域都能选中剩余入口，不再留下不可选死区
- 功能关闭时恢复原生显示与可选状态；找不到入口时保持原生行为并记录日志
- 版本差异：launcher 17.3.12（versionCode 170030012，一加 12）的混淆编号不同——入口列表 `n`、控制器 `O`（`MultiTriggerAnimController`）、背景 `q`（`MultiRectangleBackgroundView`），面板刷新入口为 `w()`，几何参数类为 `TriggerPanelParams`（`c(SelectionOptions)` 取轴码，`b(int)` 返回 `TriggerPanelParams$b` 的 `a/b/c` RectF，几何刷新为 `k(boolean, boolean, Resources, int, int)`）。字段/几何按类型与签名匹配动态兜底；刷新入口按 launcher versionCode 选择（170060003 起 `o()`，此前 `w()`）

## 最近任务应用图标详情

- 宿主进程：Launcher（`com.android.launcher`）
- 卡片标题栏：`com.oplus.quickstep.views.OplusTaskHeaderView`
- 任务绑定入口：`setTitle(Task)`；每次绑定或刷新卡片时调用
- 标题栏应用图标：`com.android.quickstep.views.OplusIconView`，由 `getTaskIcon()` 返回
- 原生布局未给该图标设置点击或长按监听，短按事件由卡片根视图处理
- Hook 行为：功能生效时，对普通任务卡片绑定图标的点击与长按监听；长按读取 `Task#getPackageName()` 并向系统发送 `Intent.ACTION_APPLICATION_DETAILS_SETTINGS`（`package:` URI），打开对应应用详情页
- 短按监听转交卡片根视图的 `performClick()`，保持原有打开最近任务的行为
- 分组任务卡片保留原生行为；任务为空、包名为空或切换为分组卡片时解除已绑定监听
- 功能关闭时清除所有已跟踪图标上的监听，并恢复图标不可点击、不可长按的原生状态
- 找不到宿主类、方法或图标时回退原生行为并记录日志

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

## 强制支持应用浮窗

- 入口模式：功能开关开启后点击功能项弹出「全部应用 / 指定应用」单选弹窗，选「指定应用」进入多选应用页；`allowAllAppsFloatingWindowSelectionMode` 默认 `ALL_APPS`，`SELECTED_APPS` 时仅对 `allowAllAppsFloatingWindowApps` 生效
- 宿主进程：`system_server`（LSPosed 作用域 `system`）
- 准入类：`com.android.server.wm.FlexibleWindowUtils`、`com.android.server.wm.FlexibleTaskController`、`com.android.server.wm.FlexibleWindowManagerService`
- 入口：三个类中所有名为 `isSupportFlexibleWindow`、返回 `boolean` 的重载，共覆盖 `Task`、`Intent + ActivityInfo`、`ActivityRecord`、包名/组件名字符串及 `Bundle` 扩展等调用形态
- 目标解析：依次从 `Intent`/`ActivityInfo`、`Task#getBaseIntent`、`Task.realActivity`、`ActivityRecord.packageName`、目标字符串和扩展 `Bundle` 的 `topActivityName` 提取候选包名
- Hook 行为：功能生效且目标包可确认时直接返回 `true`，不再进入系统的应用兼容名单、折叠屏重映射或「此应用尚未支持浮窗」提示；功能关闭、目标未知或找不到入口时调用原方法
- 例外：`com.android.intentresolver` 与 `com.google.android.intentresolver` 始终保留原生结果，避免系统分享与内容选择界面被强行改为浮窗
- 用户匹配：参数未提供 userId 时按包名匹配任意已选用户（含分身），提供 userId 时按 `(userId, packageName)` 精确匹配
- 边界：只改变单应用是否允许以自由浮窗打开的准入判定，不修改 `getMaxWinNum`、多小窗数量上限或系统全局的小窗开关状态

## 强制支持应用分屏

- 入口模式：与浮窗一致，`allowAllAppsSplitScreenSelectionMode` 默认 `ALL_APPS`，`SELECTED_APPS` 时仅对 `allowAllAppsSplitScreenApps` 生效
- 宿主进程：`system_server`（LSPosed 作用域 `system`）
- 能力判定：`TaskFragment.supportsMultiWindowInDisplayArea`、`ActivityRecord.supportsMultiWindowInDisplayArea`、`Task.supportsSplitScreenWindowingModeInDisplayArea`、`ActivityRecord.supportsSplitScreenWindowingModeInDisplayArea`
- 准入判定：`com.android.server.wm.OplusSplitScreenManagerService#supportsMultiWindowInDisplayArea(ActivityInfo)`
- ColorOS 17 Pocket Studio 策略：`com.android.server.wm.OplusSplitScreenAppReader` 的 `isInPocketStudioBlackList`、`isInPocketStudioMultiWindowModeBlackList`、`isInPsForceToUnResizableList` 与 `isInForbidActivityList`
- 目标解析：从 Task 的 `getBaseIntent()`、`realActivity`、顶部可见 Activity，以及 ActivityRecord/ActivityInfo 的包名提取目标应用
- Hook 行为：功能生效且系统本身支持多窗口/分屏时，为目标应用解除 `resizeMode`、最小尺寸、ColorOS 分屏黑名单与禁用 Activity 限制，使最近任务和系统分屏入口都能完成能力判定
- 边界：保留系统全局分屏开关，以及桌面、SystemUI、IntentResolver 与 `android` 的原有行为；不修改分屏布局、窗口尺寸计算或系统设置项
- 用户匹配：黑名单与禁用 Activity 入口未提供 userId 时按包名匹配任意已选用户，避免分身应用在能力判定放行后仍被 ColorOS 名单拦截
- 回退：功能关闭、目标未知、系统不支持或找不到入口时调用原方法，保持 ColorOS 原生行为

## 重启作用域应用

- 当前菜单状态：右上角菜单「重启作用域应用」打开 COUI 多选弹窗，列出全部受支持的可重启作用域应用；打开弹窗时通过 YukiHook 重新读取 LSPosed 当前作用域，未勾选项置灰并显示「未勾选」标签
- 作用域校验：列表、全选和提交都只接受「可重启白名单 ∩ 当前 LSPosed 已勾选包」；查询不可用时显示错误并禁用操作，模块 App 发送广播前再次读取当前作用域并按同一交集过滤，防止使用陈旧状态
- 控制广播：`io.github.lo0kie.oenhance.RESTART_SCOPE_APPS`，由模块 App 显式发送到 `io.github.lo0kie.oenhance`
- 系统入口：优先挂 `ActivityManagerService.broadcastIntentWithFeature(...)` 的全部重载；旧版本不存在时才退回 `broadcastIntent(...)`，避免同一条广播被两个入口重复处理
- 来源校验：在 AMS 回调线程同步读取 `Binder.getCallingUid()`，通过 `package` 服务当前用户下的 `getPackageUid("io.github.lo0kie.oenhance", 0, userId)` 校验调用方就是模块 App；广播还必须带有模块包名。模块 UID 按用户缓存 30 秒，解析失败缓存 5 秒，来源不符日志最多每 30 秒记录一次，避免伪造广播放大包服务与日志开销
- 选择协议：Intent extra `io.github.lo0kie.oenhance.extra.RESTART_SCOPE_PACKAGES` 携带用户勾选且发送前仍在 LSPosed 作用域内的包名列表；App 过滤并去重，空选择不发送广播
- 可重启作用域白名单：`com.android.systemui`、`com.android.launcher`、`com.android.settings`、`com.android.packageinstaller`、`com.oplus.subsys`、`com.oplus.nas`、`com.oplus.screenshot`、`com.oplus.appplatform`、`com.oplus.screenrecorder`、`com.oplus.keyboard`、`com.coloros.gallery3d`、`com.coloros.phonemanager`、`com.coloros.filemanager`、`com.coloros.colordirectservice`、`system`
- 保护边界：`android`、模块自身、`org.lsposed.manager`、`org.lsposed.lspd`、`lspd`、`system_server`、`zygote`、`zygote64` 以及其他未受支持的包不进入可重启候选；注入侧在投递任务前和执行任务前两次按白名单过滤，只处理选中且受支持的包
- 网络共享限制：`com.android.networkstack.tethering` 与系统网络栈共用 UID 和 `com.android.networkstack.process` 进程，停止该包会杀死网络栈，触发 `ConnectivityModuleConnector` 判定「Lost network stack」导致 `system_server` 崩溃并重启设备；因此该作用域在弹窗中仅展示为「不可重启」，不进入可重启白名单，模块 App 与注入侧都拒绝该包，也不追踪或补杀任何 `com.android.networkstack.process` 进程
- 系统框架：勾选「系统框架」（`system`）时立即弹窗提醒将要重启系统；确认后以系统框架身份结束 `system_server` 进程，由系统重启框架
- 执行方式：命中后投递到独立工作线程，`Binder.clearCallingIdentity()` 取得 UID 1000 的系统框架身份；逐包调用 Android 17 的 `ActivityManagerService.forceStopPackage(String, int)`，并在 `finally` 中还原调用身份
- 用户范围：只处理发起广播的模块 App 所处 Android 用户；目标包、模块 UID 与后续进程补杀都使用同一 `userId`
- 常驻进程补杀：调用 `forceStopPackage` 前先记录目标旧进程的 PID 与 `/proc/<pid>/stat` 的 starttime；停止后只补杀这些旧身份，且每次杀前重新核对进程名为包名或以 `"包名:"` 开头、`/proc/<pid>/status` 的 UID 等于当前用户下该目标包的 UID、starttime 未变化。跳过 `Process.myPid()`，最多三轮尝试，不追杀伤后新拉起的 PID，也避免 PID 复用误伤
- 生效条件：依赖 `system` 作用域内新 Hook 已由系统框架进程装载；未装载时广播发送本身仍可能成功，但注入侧不会执行任何动作
- 边界说明：除用户明确勾选「系统框架」的确认路径外，整条链路只停止并重置用户勾选且通过白名单校验的应用作用域进程，不调用设备重启、软重启、电源或 LSPD 控制；常驻或按需服务由系统按正常策略重新拉起，前端只提示「已发送重启指令」，实际处理结果记录在模块日志中

## 启动画面随深色模式

- 入口模式：`darkSplashSelectionMode` 默认 `ALL_APPS`（沿用旧版 `darkSplashExcludedApps` 排除名单）；`SELECTED_APPS` 时按 `darkSplashApps` 白名单仅处理勾选应用，入口弹窗与另两项一致
- 宿主进程：SystemUI（`com.android.systemui`）
- 系统入口：`com.android.wm.shell.startingsurface.SplashscreenContentDrawer$SplashViewBuilder#setWindowBGColor(int)` 与 `SplashscreenContentDrawer$SplashScreenWindowAttrs#getWindowBgImage(Context)`
- 深色化范围：只在系统夜间模式下处理 SystemUI 生成的系统启动画面；亮色模式保持原生；不安装应用进程 Hook，不修改 Activity、Application 自己声明的启动页面或窗口背景
- 判定：先检查 `Configuration.uiMode` 为 `UI_MODE_NIGHT_YES`，再要求底色或缓存背景具备可见 alpha、相对亮度高于阈值时才转换；夜间模式下的系统应用（含系统设置）由 ColorOS 原生 `makeDark` 处理，模块跳过以免重复改写，已经为深色或透明的颜色保持原样
- 颜色：窗口纯色按原色相生成低亮度版本，中性浅色使用固定深色；缓存 Drawable 使用暗色翻转矩阵把亮色映射为深色、暗色映射为浅色，并在克隆后设置滤镜，避免修改宿主复用的原始对象
- 生命周期：功能开启时安装两个背景入口；关闭后通用功能生命周期立即移除 Hook，之后生成的启动画面恢复系统原生颜色
- 回退：类或方法缺失、背景无法采样或处理异常时返回原始结果并记录日志，不中断 SystemUI

## 隐藏选中的通知（免打扰已开启 / 开发者选项已开启 / 充电完成）

- 宿主进程：SystemUI（`com.android.systemui`）

### 免打扰已开启

- 控制器：`com.oplus.systemui.statusbar.notification.helper.DndAlertHelper`
- 通知入口：`operateNotification(int, long)` 在非零免打扰模式调用 `NotificationManager.notifyAsUser` 发布常驻通知，通知 id 为 `0x2711`（10001）、tag 为空、channel 为 `channel_dnd_notice`，标题资源 `dnd_setting_opened` 在中文下为「“免打扰”已开启」
- 原生取消：`operateNotification(0, ...)` 调用 `cancelAsUser(null, 0x2711, UserHandle.CURRENT)` 移除通知

Hook 行为：

- 总开关开启且勾选「免打扰已开启」时，拦截非零免打扰模式的 `operateNotification(int, long)`，不发布免打扰通知，并清理当前已显示的同一通知
- 免打扰关闭调用 `operateNotification(0, ...)` 时保留原生取消流程；设置更新时若目标仍生效则再次清理已显示的免打扰通知，使开启开关后立即生效
- 只屏蔽该条系统通知的展示，不修改免打扰模式、通知渠道或其他应用通知；关闭功能或取消勾选后保留原生行为，下次免打扰状态变化时恢复显示
- 找不到 `DndAlertHelper` 或 `operateNotification` 时记录日志并保留原生通知行为

### 开发者选项已开启

- 控制器：`com.oplus.systemui.statusbar.controller.SystemPromptController`
- 通知入口：`updateDeveloperMode()` 在开发者选项开启时调用 `NotificationManager.notify(null, 0x2712, notification)` 发布通知，通知 id 为 `0x2712`（10002）、tag 为空、channel 为 `INS`，标题资源 `developer_notification_title` 在中文下为「“开发者选项”已开启」，内容资源 `developer_notification_content` 为「存在系统异常、崩溃等风险，点击关闭」
- 原生取消：开发者选项关闭时调用 `NotificationManager.cancel(0x2712)` 移除通知

Hook 行为：

- 总开关开启且勾选「开发者选项已开启」时，拦截 `updateDeveloperMode()`，不发布开发者选项通知，并清理当前已显示的同一通知
- 设置更新时若目标仍生效则再次清理已显示的开发者选项通知，使开启开关后立即生效；只屏蔽该条系统通知的展示，不修改开发者选项或系统设置状态
- 关闭功能或取消勾选后保留原生行为，下次开发者选项状态变化时恢复显示；找不到 `SystemPromptController` 或 `updateDeveloperMode` 时记录日志并保留原生通知行为

### 充电完成

- 控制器：`com.oplus.systemui.statusbar.notification.power.OplusPowerNotificationWarnings`
- 通知入口：`showChargeErrorDialog(int)` 在参数为 `7`（满电通知类型）时调用 `NotificationManager.notifyAsUser` 发布通知，通知 id 为 `0x2716`（10006）、tag 为空、channel 为 `BAT`，标题资源 `oplus_charging_full_title` 在中文下为「充电完成」，内容资源 `oplus_charging_full_content` 为「电池已充满」
- 原生取消：满电状态结束或切换充电状态时调用 `dismissChargeErrorWarring(7)` 移除该通知

Hook 行为：

- 总开关开启且勾选「充电完成」时，只拦截 `showChargeErrorDialog(7)` 的满电通知发布，其他参数继续走原生逻辑（包括充电异常弹窗或通知）
- 设置更新时若目标仍生效则清理当前已显示的满电通知；清理前按 id `0x2716`、空 tag 及标题 / 内容文案核对，避免误删使用同一 id 的其他充电异常通知
- 关闭功能或取消勾选后保留原生行为，下次满电状态变化时恢复显示；找不到 `OplusPowerNotificationWarnings` 或 `showChargeErrorDialog` 时记录日志并保留原生通知行为

## 隐藏桌面文字

- 宿主进程：Launcher（`com.android.launcher`，与桌面同进程）
- 视图：`com.android.launcher3.BubbleTextView`（实际多为子类 `OplusBubbleTextView`）；它同时承载图标和文字，不能改 View 可见性
- Hook 点：`OplusBubbleTextView.setTextAlpha(float)`（子类 override；不能 hook 父类 `BubbleTextView#setTextAlpha`，`callOriginal` 虚派发会回到子类 override 的 super 造成 StackOverflow）。隐藏时把实参改写为 `0f` 并把原值记入 `WeakHashMap`；`onAttachedToWindow()` 时对刚挂载的 View 补一次应用
- 四档分类：`view.id` 资源名 `folder_icon_name` → 文件夹；`widget_name` / `card_name` → 组件；父链含 `com.android.launcher3.folder.` → 文件夹内应用；其余 `BubbleTextView` → 应用
- 恢复：关闭对应档或关闭总开关后，把保存的原 `mTextAlpha` 值通过 `setTextAlpha(原值)` 写回

## 隐藏桌面应用

- 宿主进程：Launcher（`com.android.launcher`）
- 应用选择页只列出有桌面图标的应用：主用户通过 `PackageManager.queryIntentActivities(ACTION_MAIN + CATEGORY_LAUNCHER)` 收集 `ApplicationInfo` 并按包名去重，分身用户沿用带 userId 的 launchable 查询并按主用户集合过滤
- 桌面 / 文件夹 / 热座隐藏：Hook `com.android.launcher3.model.BgDataModel#addItem(Context, ItemInfo, boolean, LoaderMemoryLogger)`，跳过所选应用（`itemType == 0`，包名 + userId 匹配）的模型项；快捷方式（`itemType == 6`）与深链（`itemType == 1`）不受影响。不会触发 `WorkspaceItemProcessor` 对桌面数据库行的删除，取消隐藏后图标仍可恢复原位
- 应用抽屉隐藏：Hook `com.android.launcher3.OplusAppFilter#shouldShowApp(ComponentName, UserHandle)`，原值为 `false` 时保持原生结果，原值为 `true` 且命中选中集合时返回 `false`
- 刷新：设置中的开关或选中应用集合变化（以及关闭功能恢复原生状态）时，在主线程防抖调用 `LauncherAppState.getInstanceNoCreate().getModel().forceReload()`，重新加载 Workspace 与 AllApps；`LauncherAppState` 尚未创建时跳过，等待下次桌面启动加载
- 回退：找不到 `OplusAppFilter#shouldShowApp`、`BgDataModel#addItem` 或 `LauncherModel#forceReload` 时记录日志并保持原生行为；关闭功能时 Hook 随功能生命周期移除，并触发一次桌面重载恢复显示

## 隐藏开发者模式

- 宿主进程：`system_server`（LSPosed 作用域 `system`；SettingsProvider 运行在 `system` 进程，不需要额外勾选 `com.android.providers.settings` 或目标应用）
- 读取入口：`com.android.providers.settings.SettingsProvider#call(String, String, Bundle)`（SettingsProvider.apk 在 system_server 内由独立 ClassLoader 加载，不在 boot classpath 的 AOT 内联范围内；避免 `ContentProvider$Transport#call` 被内联进 `ContentProviderNative#onTransact` 后绕过 Hook）
- Hook 装载：在 system_server 中优先用宿主 ClassLoader 加载 SettingsProvider；不可见时通过 `ActivityThread#peekPackageInfo("com.android.providers.settings", true)` 取 `LoadedApk` 的 ClassLoader，必要时扫描 `mLocalProviders` / `mProviderMap` 中的 `mLocalProvider`；启动早期 provider 尚未装载时每 500ms 重试，最多 120 次，仍找不到则记录日志并保持原生行为
- 常驻行为：Hook 在 system_server 内常驻，功能开关不安装或卸载 Hook；普通应用（`appId = uid % 100000 >= 10000`）读取 `GET_global` / `GET_secure` / `GET_system` 的 `development_settings_enabled`、`adb_enabled` 或 `adb_wifi_enabled` 时，先复制 extras 并移除 `_track_generation`，再调用原 `SettingsProvider.call`，返回的 `Bundle` 同样移除 `_track_generation`
- 开关生效：功能开启时把返回 `Bundle` 的 `value` 改为 `"0"`；关闭时立即返回系统真实值。被管理键不会进入客户端 `NameValueCache`，已打开的应用无需重新进入，下次读取即生效或失效（应用自行缓存的值不在控制范围内）
- 豁免范围：系统、Settings、shell 与 root（`appId < 10000`）调用原方法且不剥离 tracker，读取真实值；开发者选项、USB 调试与无线调试保持可用
- 只改变读取结果，不修改设置数据库；不向目标应用进程注入代码，不新增 LSPosed 作用域；仅覆盖经 `ContentProvider#call` 的 Settings 读取，不处理 `ContentResolver#query` 直读或 shell `settings` 命令
- 找不到 SettingsProvider 或其 `call(String, String, Bundle)` 入口、安装 Hook 或处理调用失败时记录日志并保留原生行为

## 解除应用分身上限

- 宿主进程：`system_server`（LSPosed 作用域 `system`）
- 配置入口：`com.android.server.am.OplusMultiAppConfigManager#getMaxCloneUserNum()`；它的 `mConfig.getMaxCloneUserNum()` 在 `sys_multi_app_config.xml` 未设置时默认中国区 5（`parseMultiAppConfig, set default MaxCloneUserNum value: 5`）
- 所有上限判定都走这个 getter：`OplusMultiAppManagerService.isValidMultiAppUserId`（`999 - userId < maxNum`）、`getNextAvailableCloneUserId`、`getCanInstallUserId`；`getMaxCreatedNum` 的 1000 不是这里说的上限
- 服务入口：`com.android.server.am.OplusMultiAppManagerService#getMaxCloneUserNum()` 与 `isValidMultiAppUserId(int)` 也要挂（getter 被 AOT 内联时只挂 `OplusMultiAppConfigManager` 不生效）；合法分身 userId 990..999 直接放行
- Hook 行为：功能启用且原值在 1..9 时让两处 `getMaxCloneUserNum()` 都返回 10；应用分身 userId 的合法范围只有 990..999（10 个），10 是可达的最大值。原值 <= 0 或已 >= 10 时返回原值，避免破坏无限制语义
- 恢复：功能关闭时每次调用都回到 `param.callOriginal()` 的原值，无需保存状态

## 允许所有应用分身

- 宿主进程：`system_server`（LSPosed 作用域 `system`）
- 列表入口：`com.android.server.pm.OplusMultiAppDataManager#getMultiAppInfos(int)` 与 `OplusUserManagerServiceEnhance#getMultiAppInfos(int)` 双入口；仅处理 `type = 2`（「其他应用」），推荐列表 `type = 1` 保持原生
- 列表补充：先复制原生「其他应用」列表，再通过系统 `PackageManager` 查询 `ACTION_MAIN` + `CATEGORY_LAUNCHER` 获取有桌面入口的应用，跳过原生「其他应用」与推荐列表中已有的包以及 `OplusMultiAppConfigManager#isRelated(String)` 命中的相关包
- 条目构造：优先调用 `OplusMultiAppDataManager#createMultiAppInfo(String)`，复用系统标题、准入模式、已创建状态与分身上限判断；失败时构造 `com.oplus.multiapp.MultiAppInfo` 兜底并填入包名、标题与可用状态；合并后按 `MultiAppInfo$MultiAppInfoComparator` 排序（反射失败时按标题排序）
- 准入放行：`OplusMultiAppConfigManager#isAllowed(String)` 在功能启用且包名非空、非 related 时返回 `true`，其余情况调用原方法；同时放行启动重建用的私有 3 参 `isAllowed(String, InstalledPackageSource, ArrayMap)`，避免系统重启重建 `mCreatedMap` 时把系统应用分身条目过滤掉
- 创建回调兜底：`OplusMultiAppManagerService#installExistingPackageAsUser(int, String)` 在功能启用、`mHasMultiAppFeature` 为真、`isCloneUserId(userId)` 为真且包名非 `related` 时，按原 true 分支执行 `mConfigManager.addCreated`、`mDependencies.updateMultiInfoToList`、`syncOpsForMultiApp`、`startMultiAppUser` 与 `reportInstallStartResult`，避免 `isAllowed` 被 AOT 内联导致创建流程走失败分支；任一步缺失或异常时回退原方法
- 恢复：功能关闭后 Hook 移除，查询回到原生列表与原生 `isAllowed` 结果；已创建的分身记录仍保留在系统的创建配置中

## 移除倒计时（相册 - 最近删除 - 彻底删除）

- 宿主进程：相册（`com.coloros.gallery3d`，`17.31.17`）
- 弹窗入口：`com.oplus.gallery.business_lib.helper.BottomMenuHelper#q0(String, CharSequence, String, boolean, Function1, int, Function1)`
- 原生逻辑：当第 4 个参数为 `true` 时，构建「彻底删除」确认弹窗（`COUIAlertDialog_BottomWarning`）并把确认按钮设为不可点击，创建 `com.oplus.aiunit.vision.hw8` 这个 `CountDownTimer` 做 3 秒倒计时；该分支仅在 ColorOS 版本阈值满足且操作为 `action_delete_all` 时出现
- Hook 行为：功能生效且目标项勾选时，在 `q0` 进入时把第 4 个参数改写为 `false`，复用同类中已有的非倒计时确认弹窗分支 `r0`；弹窗标题、提示文案、确认/取消回调保持一致，确认按钮立即可点击且不再显示 `彻底删除 (3)` 文案
- 未找到 `BottomMenuHelper` 或确认弹窗方法时保持原生倒计时并记录日志；关闭功能或取消勾选后 Hook 会被移除，恢复原生 3 秒倒计时

## 移除倒计时（手机管家 - 添加到白名单）

- 宿主进程：手机管家（`com.coloros.phonemanager`，适配 `17.11.3`、`17.12.1`）
- 弹窗入口：`com.oplus.phonemanager.virusdetect.adapter.VirusItemAdapter#createAllowVirusConfirmDialog(Context, int, OplusScanResultEntity, boolean)`；病毒查杀结果列表点击「加入白名单」时触发
- 原生逻辑：通过 `DialogCrossActivity.Companion.startDialogCrossActivity` 以 `StartType.COUNTDOWN` 发送「要加入白名单吗？」确认框，确认文案资源为 `R$string.countdown_continues`（初始「继续 (5)」），创建 `CountDownTimer(6000, 1000)`，由 OnShow 监听器把确认按钮置灰并启动计时器，每秒刷新「继续 (N)」，结束后才恢复为「继续」并可点击。`17.11.3` 走 `DialogCrossActivity#initCountdown(DialogCrossData)` 与 `onResume` 注册的 `onResume$lambda$151$lambda$147`；`17.12.1` 经重构与 R8 混淆后改为 `DialogCrossActivity` 内的 `oj1`（计时器）、`ej1`（OnShow 监听器）与 `dj1`（延迟显示弹窗），且资源 ID 被内联
- Hook 行为：功能生效且目标项勾选时，挂系统 `Dialog#setOnShowListener`，仅对 `DialogCrossActivity` 下持有倒计时计时器的弹窗，把 OnShow 监听器替换为直接还原倒计时结束后的原生状态（可点击、文案「继续」、文字颜色 `selector_confirm_add_to_allowlist`）的实现，不执行原监听器，因此不置灰按钮也不启动计时器；弹窗布局、材质效果与加入白名单确认回调保持原生。该入口两版一致，不依赖被混淆的监听器或计时器类名
- 资源解析：优先按资源名从宿主 `Resources` 解析 `string/resume` 与 `color/selector_confirm_add_to_allowlist`，旧版 `com.oplus.phonemanager.common.R` 作为兜底，适配 `17.12.1` 的资源 ID 内联
- 未找到 `DialogCrossActivity` 或系统弹窗入口时保持原生倒计时并记录日志；关闭功能或取消勾选后 Hook 会被移除并恢复原生倒计时

## 文件选择器默认页

- 宿主：`com.coloros.filemanager`（ColorOS 文件管理，`OPEN_DOCUMENT` / `GET_CONTENT` 文件选择流程）
- Activity：`com.oplus.filemanager.picker.PickerActivity`
- 入口：`com.oplus.filemanager.picker.PickerFragment`，主页面 `PickerMainFragment` 保存在字段 `mPickerMainFragment`
- 原生行为：`PickerMainFragment.v1(Bundle)` 在无保存状态时保持字段 `m = 0`（「最近」页），保存状态恢复读取 `key_picker_main_tab_position`；`Z1(int)` 切换「最近 / 文件」两页
- 创建文档与选择目录流程（`CREATE_DOCUMENT` / `OPEN_DOCUMENT_TREE`）只有单页，不在默认页处理范围内

Hook 行为：

- 功能生效且为全新打开 `OPEN_DOCUMENT` / `GET_CONTENT` 时，在 `PickerMainFragment.v1(Bundle)` 调用原实现前将 `m` 设为 `1`（「文件」页）
- 保存状态恢复（旋转、重建）沿用用户当前选中的页，不强制切回文件页
- 保持 ColorOS 原生双页结构与标题菜单切换，仅改变首次打开的默认页
- 找不到主页面、初始化方法或默认页字段时记录日志并保留原生默认页行为

## 解除小布识屏隐私限制

- 宿主进程：小布识屏（`com.coloros.colordirectservice`，`17.7.16`）
- 隐私判定：窗口状态工具类通过 `OplusWindowManager#getVisibleWindowInfo(int)` 返回的窗口列表判断是否存在 `FLAG_SECURE`（`0x2000`）窗口，结果写入窗口状态类的 `hasSecureWindow` 字段（`17.7.16` 为 `z76.c`，`17.7.14` 为 `z66.c`）及依赖检查报告
- 原生行为：存在安全窗口时，启动前判定与采集解析入口 `com.oplus.infocollection.collection.core.a#u(...)` 都会直接中止，并提示「隐私页面无法提取」
- Hook 行为：功能生效时清理 `OplusWindowManager#getVisibleWindowInfo(int)` 与 `getAllVisibleWindowInfo()` 返回窗口的 `FLAG_SECURE` 标记，兼容不同版本混淆类名；同时对 `z76` / `z66` 构造方法的安全窗口实参兜底改写为 `false`
- 截屏策略：对 `com.oplus.screenshot.OplusScreenCapture$CaptureArgs` 构造方法注入 `mCaptureSecureLayers = true`、`mAllowProtected = true` 与 `mUid = -1`，避免安全窗口实际截屏被涂黑
- 找不到窗口查询方法、窗口状态构造方法或截屏参数构造方法时记录日志并保留对应原生限制；关闭功能后 Hook 随功能生命周期移除，恢复原生限制

## 通知中心日期格式

- 宿主进程：SystemUI（`com.android.systemui`）
- 入口布局：`oplus_qs_simple_header.xml` 根视图 `com.oplus.systemui.separate.OplusQSSimpleHeader`，其内 `oplus_qs_simple_button_container.xml` 的 `com.oplus.systemui.qs.widget.OplusQSDateView`（id `oplus_date`，默认 `datePattern` 为 `@string/abbrev_wday_month_day_no_year_alarm`，中文为「1月1日 周五」）
- 原生行为：`OplusQSDateView#updateClock()` 通过 `WeatherInfoParseHelper.getLocalTimeInfo(context, consumer)` 取 `TimeInfo.dateInfo` 并写入 `TextView`；`onAttachedToWindow` 以及 `TimeReceiver` 的时间、时区、语言变化都会触发 `updateClock()`。同一视图类也用于控制中心底部（`OplusQSFooterImpl`）与旧入口 `oplus_qs_date.xml`
- Hook 行为：Hook `OplusQSDateView#updateClock()`；仅当视图向上父链（最多 12 层）包含 `OplusQSSimpleHeader`（即通知中心顶部日期）时生效，用 `DateTimeFormatter.ofPattern(自定义格式, 当前 Locale)` 格式化当前时间并直接写入文本，跳过原生 `getLocalTimeInfo` 异步回写；控制中心底部日期保持原生
- 设置更新：开关或格式变化时在主线程对已追踪的日期视图重新调用 `updateClock()`，立即应用新格式或恢复原生显示；格式非法（空、超过 32 字符、含控制字符或 `DateTimeFormatter` 无法解析）时归一化为默认 `M月d日 EEE`
- 回退：找不到 `OplusQSDateView` 或 `updateClock` 时记录日志并保留原生日期显示；功能关闭或 Hook 释放时恢复原生文本

## 版本边界

上述类名和方法名来自 ColorOS 17.0.2.301 的实际 APK，部分安装器方法名经过混淆。其他版本若改名或调整流程，Hook 安装或回退失败只记录日志，不抛出到宿主进程。
