plugins {
    id("com.android.library")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.lookie.oenhance.inject"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "36.1.0"

    defaultConfig {
        minSdk = 33
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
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
    implementation("com.highcapable.yukihookapi:yukihook-runtime-libxposed:1.5.2")
    implementation("com.highcapable.yukihookapi:yukihook-core:1.5.2")
    compileOnly("io.github.libxposed:api:102.0.0")
    ksp("com.highcapable.yukihookapi:yukihook-compiler:1.5.2")
    testImplementation("junit:junit:4.13.2")
}
