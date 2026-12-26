import javax.xml.parsers.DocumentBuilderFactory

plugins {
    id("java-library")
    id("org.jetbrains.kotlin.jvm")
}

val stringsResourceFile =
    rootProject.layout.projectDirectory.file("ui/src/main/res/values/strings.xml")
val generatedLocalsKotlin = layout.buildDirectory.dir("generated/locals/kotlin")

fun localsConstantName(value: String): String =
    value
        .uppercase()
        .replace(Regex("[^A-Z0-9]+"), "_")
        .trim('_')
        .let { if (it.firstOrNull()?.isDigit() == true) "_$it" else it }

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

fun loadStringResourceNames(file: File): List<String> {
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
    val nodes = document.getElementsByTagName("string")
    val names =
        (0 until nodes.length).map { index ->
            val element = nodes.item(index) as? org.w3c.dom.Element
                ?: error("无效的字符串资源节点：${file.name}")
            element.getAttribute("name").takeIf(String::isNotBlank)
                ?: error("字符串资源缺少 name：${file.name}")
        }
    val duplicates = names.groupingBy { it }.eachCount().filterValues { it > 1 }
    require(duplicates.isEmpty()) { "字符串资源出现重复 name：$duplicates" }
    return names.sorted()
}

val generateLocals =
    tasks.register("generateLocals") {
        group = "build"
        description = "Generate typed string key constants from the Android string resource table"
        inputs.file(stringsResourceFile)
        outputs.dir(generatedLocalsKotlin)

        doLast {
            val keys = loadStringResourceNames(stringsResourceFile.asFile)
            val constantNames = mutableMapOf<String, String>()
            val constants =
                keys.joinToString("\n") { key ->
                    val constantName = localsConstantName(key)
                    val previous = constantNames.put(constantName, key)
                    require(previous == null) {
                        "字符串资源 $previous 与 $key 生成了相同常量名 $constantName"
                    }
                    "    const val $constantName = \"${escapeKotlinString(key)}\""
                }
            val allKeys =
                keys.joinToString(",\n") { key ->
                    "        \"${escapeKotlinString(key)}\""
                }
            val localsSource =
                buildString {
                    appendLine("package com.lookie.oenhance.contract")
                    appendLine()
                    appendLine("object Strings {")
                    appendLine(constants)
                    appendLine("    val ALL_KEYS: List<String> =")
                    appendLine("        listOf(")
                    appendLine(allKeys)
                    appendLine("        )")
                    appendLine("}")
                }
            val kotlinOutput =
                generatedLocalsKotlin.get().file("com/lookie/oenhance/contract/Strings.kt").asFile
            kotlinOutput.parentFile.mkdirs()
            kotlinOutput.writeText(localsSource)
        }
    }

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    sourceSets.named("main") {
        kotlin.srcDir(generatedLocalsKotlin)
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
