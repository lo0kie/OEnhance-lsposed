# 构建与发版

## 本地构建

需要 JDK 21、Android SDK Platform `37.2` 和 Build Tools `36.0.0`。

```powershell
./gradlew gate :app:assembleRelease
```

产物：

- `app/build/outputs/apk/debug/app-debug.apk`
- `app/build/outputs/apk/release/app-release.apk`

`gate` 会执行架构门禁、纯 JVM 单测、Debug Lint 与 Debug APK 构建。Release 包只包含 `arm64-v8a` 原生库。

Release 元数据由 YukiHook KSP 生成：`java_init.list` 指向 `com.lookie.oenhance.inject.OEnhanceYukiHookEntry`，`scope.list` 包含 `system`、`com.android.systemui`、`com.android.launcher`、`com.android.settings`、`com.android.packageinstaller`、`com.oplus.subsys` 和 `com.oplus.nas`，`module.prop` 声明 `minApiVersion=101`、`targetApiVersion=102` 与 `staticScope=true`。

## 发布压缩

Release 构建固定启用：

- R8 混淆、代码优化与全模式；
- 未引用资源裁剪；
- `Log.v` / `Log.d` 移除；
- DEX 与 JNI 旧式压缩打包；
- 移除 Gradle 元数据、版本控制信息和 Kotlin 工具元数据。

## 文案管理

界面文案统一维护在 `ui/src/main/res/values/strings.xml` 的 Android 原生字符串资源表（默认中文；其他语言按 Android 规则新增 `values-<locale>/strings.xml`）。`ui:generateStringResourceIds` 从该表生成逐条引用 `R.string.*` 的 `STRING_RESOURCE_IDS` 索引（让资源裁剪器能静态看到引用），`installI18nBridge(context)` 用 `resources.getString(id)` 建字典，代码仍用 `I18n.get(Strings.KEY)` / `I18n.format(...)` facade 访问。

构建时 `:contract:generateLocals` 从 `ui/src/main/res/values/strings.xml` 的 `<string name>` 生成 `Strings.kt`：类型安全的文案键常量，以及资源查找用的 `Strings.ALL_KEYS` 清单。原来 `locals/*.json` 的 JSON 字典已删除。`:inject` 自己的 `inject/src/main/res/values/strings.xml` 只放 hook 进程需要的一条标题资源。

运行时通过 `I18n.get(Strings.KEY)` / `I18n.format(Strings.KEY, ...)` 取文案；界面层通过 `installI18nBridge(context)` 建立资源字典。不要在 Kotlin 代码或宿主 Hook 内复制用户可见文案；日志与异常诊断文本不属于界面文案。

## 本地正式签名

在仓库根目录创建不入库的 `keystore.properties`：

```properties
storeFile=C:/path/to/oenhance-release.jks
storePassword=...
keyAlias=oenhance-release
keyPassword=...
```

也可使用环境变量 `OENHANCE_RELEASE_STORE_FILE`、`OENHANCE_RELEASE_STORE_PASSWORD`、`OENHANCE_RELEASE_KEY_ALIAS`、`OENHANCE_RELEASE_KEY_PASSWORD`。

本地未配置正式签名时，`assembleRelease` 会使用 Debug 签名生成测试包。发布流水线会调用 `:app:verifyReleaseSigning`，绝不会发布 Debug 签名包。

## 版本号与构建号

基础版本名 `baseVersionName` 在 `app/build.gradle.kts` 中维护，表示产品版本；构建号保存在仓库根目录的 `build-number.txt` 中。Debug 与 Release 共用同一个计数，每次实际打包任意一种 APK 前，Gradle 都会自动把构建号加一，并生成：

```text
versionCode = <构建号>
versionName = <baseVersionName>-build.<构建号>
```

同一次 Gradle 调用同时构建 Debug 与 Release 时，两者使用同一个构建号；Debug 只额外保留现有的 `-debug` 名称后缀，不会再单独计数。

测试、Lint、`printVersion` 等没有打包 APK 的任务不会消耗构建号。`./gradlew :app:printVersion` 会显示下一次打包将使用的版本。提交包含新 APK 的变更时，应同时提交 Gradle 更新后的 `build-number.txt`，不要手工填写构建号。

发布流水线或复现旧包时可通过 `OENHANCE_BUILD_NUMBER` 或 `-Poenhance.buildNumber` 指定构建号；显式指定不会再次递增计数文件。普通本地构建不要设置该参数。

## 源码仓库发版

先执行一次完整打包，让 `build-number.txt` 自动更新。设此时文件中的构建号为 `N`，提交源码和 `build-number.txt` 后，推送与完整 `versionName` 一致的标签：

```powershell
git tag v0.1.0-build.N
git push origin v0.1.0-build.N
```

`Release` workflow 会要求标签中的构建号与 `build-number.txt` 完全一致，并以该构建号重新构建，不会再次递增计数；因此正式版继续使用触发它的开发构建号。流水线校验签名、包名、版本号与 LSPosed 元数据后，在源码仓库创建 GitHub Release。

正式发版需要在源码仓库 Secrets 中配置：

- `OENHANCE_KEYSTORE_BASE64`
- `OENHANCE_STORE_PASSWORD`
- `OENHANCE_KEY_ALIAS`
- `OENHANCE_KEY_PASSWORD`

缺少任意一项都会失败，不会使用 Debug 签名兜底。

## 上架到 LSPosed

源码仓库的 Release 只作存档。LSPosed 管理器读取的是独立模块仓库中的 Release：

https://github.com/Xposed-Modules-Repo/io.github.lo0kie.oenhance

首次上架：

1. 公开源码仓库，并先完成至少一次正式 Release
2. 在 https://modules.lsposed.org/submission 提交包名 `io.github.lo0kie.oenhance`
3. 模块仓库创建并收到协作者邀请后接受邀请
4. 在浏览器中进入模块仓库设置，将 Description 设为 `OEnhance`，Homepage 设为源码仓库或支持链接。Description 为空时模块不会显示
5. 创建对模块仓库有写权限的 token，在源码仓库中添加 Secret `MODULES_REPO_TOKEN`：
   - 优先使用 Fine-grained token。Resource owner 选择 `Xposed-Modules-Repo`，Repository access 仅选择 `io.github.lo0kie.oenhance`，Contents 设为 `Read and write`。如果下拉框选不到该组织，说明当前账号是外部协作者或组织未允许 Fine-grained token，不要用个人账号作为 Resource owner
   - 无法使用 Fine-grained token 时，使用 Classic token 并勾选 `public_repo`
6. 打开 Actions 中的 `Publish to LSPosed`，手动运行并填写源码 Release 标签，例如 `v0.1.0-build.3`

`Publish to LSPosed` 会校验标签、`build-number.txt` 与版本元数据，下载源码 Release 中已经签名的 APK 而不重新构建，同步 `.github/lsposed/` 下的 `README.md`、`SUMMARY`、`SCOPE` 与 `SOURCE_URL`，然后以 `<versionCode>-<versionName>` 作为模块仓库标签发布，例如 `3-0.1.0-build.3`。

需要进入新的产品版本时只修改 `baseVersionName`；普通构建和正式构建的 `versionCode`、构建号与完整 `versionName` 都由 Gradle 自动生成。
