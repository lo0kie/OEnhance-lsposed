pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
    repositories {
        exclusiveContent {
            forRepository {
                mavenCentral()
            }
            filter {
                includeGroup("io.github.lyxnx.compose.ui")
            }
        }
        google()
        mavenCentral()
    }
}

rootProject.name = "OEnhance-lsposed"

include(":contract")
include(":domain")
include(":data")
include(":platform")
include(":inject")
include(":designsystem")
include(":ui")
include(":app")
