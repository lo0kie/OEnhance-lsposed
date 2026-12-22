import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.isFile) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}
val releaseStoreFile =
    providers.environmentVariable("OENHANCE_RELEASE_STORE_FILE").orNull
        ?: keystoreProperties.getProperty("storeFile")
val releaseStorePassword =
    providers.environmentVariable("OENHANCE_RELEASE_STORE_PASSWORD").orNull
        ?: keystoreProperties.getProperty("storePassword")
val releaseKeyAlias =
    providers.environmentVariable("OENHANCE_RELEASE_KEY_ALIAS").orNull
        ?: keystoreProperties.getProperty("keyAlias")
val releaseKeyPassword =
    providers.environmentVariable("OENHANCE_RELEASE_KEY_PASSWORD").orNull
        ?: keystoreProperties.getProperty("keyPassword")
val hasReleaseSigning =
    listOf(releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword)
        .all { !it.isNullOrBlank() }
val releaseStore = releaseStoreFile?.let { file(it) }
val generatedLocalsAndroidRes =
    project(":contract").layout.buildDirectory.dir("generated/locals/res").get().asFile
val generatedLocalsAndroidAssets =
    project(":contract").layout.buildDirectory.dir("generated/locals/assets").get().asFile
val baseVersionName = "0.1.0"
val buildNumberFile = rootProject.layout.projectDirectory.file("build-number.txt").asFile
val storedBuildNumber =
    buildNumberFile
        .takeIf { it.isFile }
        ?.readText()
        ?.trim()
        ?.toLongOrNull()
        ?: error("缺少有效的 build-number.txt")
require(storedBuildNumber in 1L..2_100_000_000L) {
    "build-number.txt 超出 versionCode 可用范围"
}
val requestedBuildNumber =
    providers.environmentVariable("OENHANCE_BUILD_NUMBER").orNull?.takeIf { it.isNotBlank() }
        ?: providers.gradleProperty("oenhance.buildNumber").orNull?.takeIf { it.isNotBlank() }
val explicitBuildNumber =
    requestedBuildNumber?.let { value ->
        require(value.all(Char::isDigit)) {
            "OENHANCE_BUILD_NUMBER 必须是正整数"
        }
        value.toLong().also { number ->
            require(number in 1L..2_100_000_000L) {
                "OENHANCE_BUILD_NUMBER 超出 versionCode 可用范围"
            }
        }
    }
val generatedBuildNumber = explicitBuildNumber ?: (storedBuildNumber + 1L)
require(generatedBuildNumber in 1L..2_100_000_000L) {
    "构建号超出 versionCode 可用范围：$generatedBuildNumber"
}
val generatedVersionCode = generatedBuildNumber.toInt()
val generatedVersionName = "$baseVersionName-build.$generatedBuildNumber"

android {
    namespace = "com.lookie.oenhance"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "io.github.lo0kie.oenhance"
        minSdk = 33
        targetSdk = 37
        versionCode = generatedVersionCode
        versionName = generatedVersionName
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isDebuggable = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    sourceSets {
        getByName("main") {
            res.directories.add(generatedLocalsAndroidRes.absolutePath)
            assets.directories.add(generatedLocalsAndroidAssets.absolutePath)
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
    }

    packaging {
        dex {
            useLegacyPackaging = true
        }
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes +=
                setOf(
                    "META-INF/*.version",
                    "META-INF/com/android/build/gradle/app-metadata.properties",
                    "META-INF/version-control-info.textproto",
                    "kotlin-tooling-metadata.json",
                )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xjsr305=strict")
        freeCompilerArgs.add("-Xno-param-assertions")
    }
}

dependencies {
    implementation(project(":contract"))
    implementation(project(":domain"))
    implementation(project(":data"))
    implementation(project(":platform"))
    implementation(project(":inject"))
    implementation(project(":designsystem"))
    implementation(project(":ui"))

    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.ui:ui:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.highcapable.yukihookapi:yukihook-runtime-libxposed:1.5.1")
    implementation("com.highcapable.yukihookapi:yukihook-core:1.5.1")
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("androidx.fragment:fragment-ktx:1.8.9")
    ksp("com.highcapable.yukihookapi:yukihook-compiler:1.5.1")
}

tasks.register("printVersion") {
    group = "help"
    description = "Print the generated versionName, versionCode and build number"
    doLast {
        println("versionName=$generatedVersionName")
        println("versionCode=$generatedVersionCode")
        println("buildNumber=$generatedBuildNumber")
    }
}

tasks.register("incrementBuildNumber") {
    group = "build"
    description = "Advance the persisted build number before packaging an APK"
    onlyIf { explicitBuildNumber == null }
    doLast {
        val current = buildNumberFile.readText().trim().toLongOrNull()
        check(current == storedBuildNumber) {
            "build-number.txt 在本次构建期间已被其他构建更新"
        }
        buildNumberFile.writeText("$generatedBuildNumber\n")
    }
}

tasks.configureEach {
    if (name == "preBuild" || name.contains("Resources")) {
        dependsOn(":contract:generateLocals")
    }
    if (name == "packageDebug" || name == "packageRelease") {
        dependsOn("incrementBuildNumber")
    }
}

tasks.register("verifyReleaseSigning") {
    group = "verification"
    description = "发布构建必须配置正式签名"
    doLast {
        check(hasReleaseSigning) {
            "缺少 OENHANCE_RELEASE_* 环境变量或 keystore.properties，不能发布未签名或 Debug 签名包"
        }
        check(releaseStore?.isFile == true) {
            "签名文件不存在：${releaseStore?.absolutePath ?: "(未配置)"}"
        }
    }
}
