plugins {
    id("com.android.application") version "9.5.3" apply false
    id("com.android.library") version "9.5.3" apply false
    id("org.jetbrains.kotlin.jvm") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.5.0" apply false
    id("com.google.devtools.ksp") version "2.3.16" apply false
}

val verificationPython = if (System.getProperty("os.name").lowercase().contains("windows")) "python" else "python3"

tasks.register<Exec>("verifyArchitecture") {
    group = "verification"
    description = "Verify module boundaries and forbidden framework imports"
    commandLine(verificationPython, rootProject.file("tools/verify-architecture.py").absolutePath, rootProject.projectDir.absolutePath)
}

tasks.register<Exec>("verifyConsistency") {
    group = "verification"
    description = "Verify metadata, docs, and workflow consistency"
    commandLine(verificationPython, rootProject.file("tools/verify-consistency.py").absolutePath)
}

tasks.register("gate") {
    group = "verification"
    description = "Run architecture checks, unit tests, lint, and assemble the debug APK"
    dependsOn(
        "verifyArchitecture",
        "verifyConsistency",
        "detektAll",
        "ktlintCheckAll",
        ":contract:test",
        ":domain:test",
        ":data:test",
        ":platform:test",
        ":inject:test",
        ":app:lintDebug",
        ":app:assembleDebug",
    )
}

tasks.register("releaseGate") {
    group = "verification"
    description = "Run the main gate and produce the compressed release APK"
    dependsOn(
        "gate",
        ":app:lintRelease",
        ":app:assembleRelease",
    )
}

val detektCli = configurations.create("detektCli")
val ktlintCli = configurations.create("ktlintCli") {
    attributes {
        attribute(org.gradle.api.attributes.Attribute.of("org.gradle.dependency.bundling", String::class.java), "shadowed")
    }
}

dependencies {
    detektCli("io.gitlab.arturbosch.detekt:detekt-cli:1.23.8")
    ktlintCli("com.pinterest.ktlint:ktlint-cli:1.8.0")
}

fun kotlinSourceDirs(): List<String> =
    rootProject.subprojects
        .flatMap { project ->
            listOf(
                project.file("src/main/kotlin"),
                project.file("src/test/kotlin"),
            )
        }
        .filter { it.isDirectory }
        .map { it.absolutePath }

tasks.register<JavaExec>("detektAll") {
    group = "verification"
    description = "Run detekt static analysis on all Kotlin sources"
    classpath = detektCli
    mainClass.set("io.gitlab.arturbosch.detekt.cli.Main")
    workingDir = rootProject.projectDir
    val args = mutableListOf(
        "--input",
        kotlinSourceDirs().joinToString(","),
        "--config",
        rootProject.file("config/detekt/detekt.yml").absolutePath,
        "--build-upon-default-config",
        "--baseline",
        rootProject.file("config/detekt/baseline.xml").absolutePath,
        "--report",
        "sarif:${rootProject.file("build/reports/detekt/detekt.sarif").absolutePath}",
    )
    if (project.hasProperty("createBaseline")) {
        args += "--create-baseline"
    }
    this.args(args)
}

tasks.register<JavaExec>("ktlintCheckAll") {
    group = "verification"
    description = "Run ktlint style checks on all Kotlin sources"
    classpath = ktlintCli
    mainClass.set("com.pinterest.ktlint.Main")
    workingDir = rootProject.projectDir
    val args = mutableListOf<String>()
    if (project.hasProperty("ktlintFormat")) args += "--format"
    args += kotlinSourceDirs().flatMap { dir ->
        rootProject.file(dir).walkTopDown().filter { it.isFile && it.extension == "kt" }.map { it.relativeTo(rootProject.projectDir).invariantSeparatorsPath }.toList()
    }
    this.args(args)
}
