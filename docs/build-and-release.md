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

Release 元数据由 YukiHook KSP 生成：`java_init.list` 指向 `com.lookie.oenhance.inject.OEnhanceYukiHookEntry`，`scope.list` 包含 `com.android.systemui`、`com.android.settings`、`com.android.packageinstaller`、`com.oplus.subsys` 和 `com.oplus.nas`，`module.prop` 声明 `minApiVersion=101`、`targetApiVersion=102` 与 `staticScope=true`。

## 发布压缩

Release 构建固定启用：

- R8 混淆、代码优化与全模式；
- 未引用资源裁剪；
- `Log.v` / `Log.d` 移除；
- DEX 与 JNI 旧式压缩打包；
- 移除 Gradle 元数据、版本控制信息和 Kotlin 工具元数据。

## 文案管理

所有用户可见文案统一维护在 `locals/<locale>.json`，采用扁平的 `key -> text` 结构；当前仅提供 `locals/zh-CN.json`。新增语言时添加同名词典，键集合必须与默认中文完全一致。

构建时 `:contract:generateLocals` 会生成：

- `Strings.kt`：类型安全的文案键常量；
- `locales/*.json`：运行时词典资源，同时打进 Jar resources 与 APK assets；
- `values/strings.xml`：仅包含 Manifest 需要的 `app_name` 与 `module_description`。

运行时通过 `I18n.get(Strings.KEY)` / `I18n.format(Strings.KEY, ...)` 取文案；界面层通过 `installI18nBridge()` 订阅词典变化。不要在 Kotlin 代码、`res/values/strings.xml` 或宿主 Hook 内复制用户可见文案；日志与异常诊断文本不属于界面文案。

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

## 源码仓库发版

版本号在 `app/build.gradle.kts` 中维护。推送与 `versionName` 一致的标签后，`Release` workflow 会校验签名、包名、版本号与 LSPosed 元数据，构建正式签名包并在源码仓库创建 GitHub Release：

```powershell
git tag v0.1.0
git push origin v0.1.0
```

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
6. 打开 Actions 中的 `Publish to LSPosed`，手动运行并填写源码 Release 标签，例如 `v0.1.0`

`Publish to LSPosed` 会校验标签与版本号，下载源码 Release 中已经签名的 APK 而不重新构建，同步 `.github/lsposed/` 下的 `README.md`、`SUMMARY`、`SCOPE` 与 `SOURCE_URL`，然后以 `<versionCode>-<versionName>` 作为模块仓库标签发布。当前版本对应的标签是 `1-0.1.0`。

后续发版时，同时递增 `versionCode` 和 `versionName`，推送新的源码标签并等待 `Release` 完成，再手动运行 `Publish to LSPosed`。
