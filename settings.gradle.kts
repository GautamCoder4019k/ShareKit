rootProject.name = "ShareKit"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":desktopApp")
include(":shared")

include(":core")
include(":data")
include(":data:models")

include(":ui:core")
include(":ui:designsystem")
include(":ui:components")

include(":transfer:protocol")
include(":transfer:crypto")
include(":transfer:transport")
include(":transfer:engine")

include(":feature:welcome")
include(":feature:send")
include(":feature:receive")
include(":feature:history")
include(":feature:settings")