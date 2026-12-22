plugins {
    id("com.android.application") version "9.1.0" apply false
    id("com.android.library") version "9.1.0" apply false
    id("org.jetbrains.kotlin.jvm") version "2.4.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.10" apply false
    id("com.google.devtools.ksp") version "2.3.12" apply false
}

tasks.register<Exec>("verifyArchitecture") {
    group = "verification"
    description = "Verify module boundaries and forbidden framework imports"
    val python = if (System.getProperty("os.name").lowercase().contains("windows")) "python" else "python3"
    commandLine(python, rootProject.file("tools/verify-architecture.py").absolutePath, rootProject.projectDir.absolutePath)
}

tasks.register("gate") {
    group = "verification"
    description = "Run architecture checks, unit tests, lint, and assemble the debug APK"
    dependsOn(
        "verifyArchitecture",
        ":contract:test",
        ":domain:test",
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
