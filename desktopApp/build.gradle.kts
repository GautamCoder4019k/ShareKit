import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.decompose.extensions.compose)

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "io.github.gautamcoder4019k.sharekit.MainKt"
        jvmArgs += "-Djna.library.path=${providers.gradleProperty("libsodium.path").getOrElse("/opt/homebrew/lib")}"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "io.github.gautamcoder4019k.sharekit"
            packageVersion = "1.0.0"

            macOS {
                iconFile.set(project.file("icons/ShareKit.icns"))
            }
            windows {
                iconFile.set(project.file("icons/ShareKit.ico"))
            }
            linux {
                iconFile.set(project.file("icons/ShareKit.png"))
            }
        }
    }
}
