import javax.xml.parsers.DocumentBuilderFactory

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val stringsResourceFile =
    rootProject.layout.projectDirectory.file("ui/src/main/res/values/strings.xml")
val generatedStringResourceIds =
    layout.buildDirectory.dir("generated/stringResourceIds/kotlin").get().asFile

fun loadStringResourceNames(file: File): List<String> =
    DocumentBuilderFactory
        .newInstance()
        .newDocumentBuilder()
        .parse(file)
        .getElementsByTagName("string")
        .let { nodes ->
            (0 until nodes.length).map { index ->
                (nodes.item(index) as org.w3c.dom.Element).getAttribute("name")
            }
        }
        .sorted()

val generateStringResourceIds =
    tasks.register("generateStringResourceIds") {
        group = "build"
        description = "Generate a direct R.string id index for the I18n resource dictionary"
        inputs.file(stringsResourceFile)
        outputs.dir(generatedStringResourceIds)

        doLast {
            val names = loadStringResourceNames(stringsResourceFile.asFile)
            val source =
                buildString {
                    appendLine("package com.lookie.oenhance.ui")
                    appendLine()
                    appendLine("internal val STRING_RESOURCE_IDS: Map<String, Int> =")
                    appendLine("    mapOf(")
                    names.forEach { name ->
                        appendLine("        \"$name\" to R.string.$name,")
                    }
                    appendLine("    )")
                }
            val output = generatedStringResourceIds.resolve("com/lookie/oenhance/ui/StringResourceIds.kt")
            output.parentFile.mkdirs()
            output.writeText(source)
        }
    }

android {
    namespace = "com.lookie.oenhance.ui"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "36.1.0"

    defaultConfig {
        minSdk = 33
    }

    sourceSets {
        getByName("main") {
            java.srcDir(generatedStringResourceIds)
            kotlin.srcDir(generatedStringResourceIds)
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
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
    api(project(":designsystem"))
    implementation(project(":contract"))
    implementation(project(":domain"))
    implementation("androidx.compose.animation:animation:1.13.1")
    implementation("androidx.compose.foundation:foundation:1.13.1")
    implementation("androidx.compose.ui:ui:1.13.1")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("io.github.suqi8.coui.kmp:coui-blur-android:2.3.0")
    implementation("io.github.suqi8.coui.kmp:coui-ui-android:2.3.0")
    implementation("io.github.suqi8.coui.kmp:coui-preference-android:2.3.0")
    api("io.github.suqi8.coui.kmp:coui-nav-android:2.3.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
}

tasks.configureEach {
    if (name == "preBuild") {
        dependsOn(generateStringResourceIds)
    }
}
