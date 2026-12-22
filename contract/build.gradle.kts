import groovy.json.JsonSlurper

plugins {
    id("java-library")
    id("org.jetbrains.kotlin.jvm")
}

val localesDirectory = rootProject.layout.projectDirectory.dir("locals")
val defaultLocaleFile = localesDirectory.file("zh-CN.json")
val generatedLocalsKotlin = layout.buildDirectory.dir("generated/locals/kotlin")
val generatedLocalsClasspath = layout.buildDirectory.dir("generated/locals/resources")
val generatedLocalsAndroidRes = layout.buildDirectory.dir("generated/locals/res")
val generatedLocalsAndroidAssets = layout.buildDirectory.dir("generated/locals/assets")

fun localsConstantName(value: String): String =
    value
        .uppercase()
        .replace(Regex("[^A-Z0-9]+"), "_")
        .trim('_')
        .let { if (it.firstOrNull()?.isDigit() == true) "_$it" else it }

fun loadLocale(file: File): Map<String, String> {
    val raw =
        JsonSlurper().parse(file) as? Map<*, *>
            ?: error("文案文件顶层必须是 JSON 对象：${file.name}")
    return raw.entries.associate { (rawKey, rawValue) ->
        val key = rawKey as? String ?: error("文案键必须是字符串：${file.name}")
        val value = rawValue as? String ?: error("文案值必须是字符串：$key")
        require(key.isNotBlank()) { "文案键不能为空：${file.name}" }
        require(value.isNotBlank()) { "文案值不能为空：$key" }
        key to value
    }
}

fun escapeKotlinString(value: String): String =
    buildString {
        for (character in value) {
            when (character) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '$' -> append('\\').append('$')
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(character)
            }
        }
    }

fun escapeXml(value: String): String =
    value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

val generateLocals =
    tasks.register("generateLocals") {
        group = "build"
        description = "Generate typed string keys, runtime dictionaries, and Android resources from JSON"
        inputs.dir(localesDirectory)
        outputs.dir(generatedLocalsKotlin)
        outputs.dir(generatedLocalsClasspath)
        outputs.dir(generatedLocalsAndroidRes)
        outputs.dir(generatedLocalsAndroidAssets)

        doLast {
            val localeFiles =
                localesDirectory.asFile
                    .listFiles { file -> file.isFile && file.extension == "json" }
                    ?.sortedBy { it.name }
                    .orEmpty()
            require(defaultLocaleFile.asFile in localeFiles) {
                "缺少默认文案文件：${defaultLocaleFile.asFile.name}"
            }
            val localeMaps = localeFiles.associate { it.name to loadLocale(it) }
            val defaultStrings = requireNotNull(localeMaps[defaultLocaleFile.asFile.name])
            val appName = defaultStrings["app.name"] ?: error("文案 JSON 缺少 app.name")
            val moduleDescription =
                defaultStrings["app.module_description"]
                    ?: error("文案 JSON 缺少 app.module_description")

            val constantNames = mutableMapOf<String, String>()
            val constants =
                defaultStrings.keys.sorted().joinToString("\n") { key ->
                    val constantName = localsConstantName(key)
                    val previous = constantNames.put(constantName, key)
                    require(previous == null) {
                        "文案键 $previous 与 $key 生成了相同常量名 $constantName"
                    }
                    "    const val $constantName = \"${escapeKotlinString(key)}\""
                }
            val localsSource =
                buildString {
                    appendLine("package com.lookie.oenhance.contract")
                    appendLine()
                    appendLine("object Strings {")
                    appendLine(constants)
                    appendLine("}")
                }
            val kotlinOutput =
                generatedLocalsKotlin.get().file("com/lookie/oenhance/contract/Strings.kt").asFile
            kotlinOutput.parentFile.mkdirs()
            kotlinOutput.writeText(localsSource)

            for ((fileName, strings) in localeMaps) {
                val keys = strings.keys
                require(keys == defaultStrings.keys) {
                    "语言文件 $fileName 的键集合与 ${defaultLocaleFile.asFile.name} 不一致：" +
                        "缺少=${defaultStrings.keys - keys}，多出=${keys - defaultStrings.keys}"
                }
                val classpathOutput =
                    generatedLocalsClasspath.get().file("locales/$fileName").asFile
                classpathOutput.parentFile.mkdirs()
                classpathOutput.writeText(localesDirectory.file(fileName).asFile.readText())

                val assetsOutput =
                    generatedLocalsAndroidAssets.get().file("locales/$fileName").asFile
                assetsOutput.parentFile.mkdirs()
                assetsOutput.writeText(localesDirectory.file(fileName).asFile.readText())
            }

            val xmlOutput = generatedLocalsAndroidRes.get().file("values/strings.xml").asFile
            xmlOutput.parentFile.mkdirs()
            xmlOutput.writeText(
                """
                <?xml version="1.0" encoding="utf-8"?>
                <resources>
                    <string name="app_name">${escapeXml(appName)}</string>
                    <string name="module_description">${escapeXml(moduleDescription)}</string>
                </resources>
                """.trimIndent() + "\n",
            )
        }
    }

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    sourceSets.named("main") {
        kotlin.srcDir(generatedLocalsKotlin)
        resources.srcDir(generatedLocalsClasspath)
    }
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        allWarningsAsErrors = true
        freeCompilerArgs.add("-Xjsr305=strict")
        freeCompilerArgs.add("-Xno-param-assertions")
    }
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    testImplementation("junit:junit:4.13.2")
}

tasks.named("compileKotlin") {
    dependsOn(generateLocals)
}

tasks.named("processResources") {
    dependsOn(generateLocals)
}

tasks.named("compileTestKotlin") {
    dependsOn(generateLocals)
}
