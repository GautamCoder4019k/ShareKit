import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    id(libs.plugins.sharekitFeature.get().pluginId)
}

kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(libs.decompose)
            export(libs.essenty.lifecycle)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.decompose)
            api(libs.essenty.lifecycle)
            implementation(projects.feature.welcome)
            implementation(projects.feature.send)
            implementation(projects.feature.receive)
            implementation(projects.feature.history)
            implementation(projects.feature.settings)
        }
    }
}
