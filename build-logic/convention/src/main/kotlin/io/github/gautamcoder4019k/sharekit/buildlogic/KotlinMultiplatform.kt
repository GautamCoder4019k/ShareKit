package io.github.gautamcoder4019k.sharekit.buildlogic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

private const val BASE_PACKAGE = "io.github.gautamcoder4019k.sharekit"

internal fun Project.configureKotlinMultiplatform(extension: KotlinMultiplatformExtension) = extension.apply {
    jvmToolchain(21)

    iosArm64()
    iosSimulatorArm64()
    jvm()

    applyDefaultHierarchyTemplate()

    targets.configureEach {
        compilations.configureEach {
            compileTaskProvider.configure {
                compilerOptions.freeCompilerArgs.add("-Xexpect-actual-classes")
            }
        }
    }

    sourceSets.apply {
        commonMain.dependencies {
            implementation(libs.lib("koin-core"))
            implementation(libs.lib("koin-annotations"))
            implementation(libs.lib("kotlinx-coroutines-core"))
            implementation(libs.lib("kotlinx-serialization-json"))
        }
        commonTest.dependencies {
            implementation(libs.lib("kotlin-test"))
        }
    }
}

internal fun Project.configureAndroidLibrary(extension: KotlinMultiplatformExtension) {
    val modulePath = path.split(":").filter(String::isNotEmpty).joinToString(".")
    extension.extensions.configure<KotlinMultiplatformAndroidLibraryExtension> {
        namespace = if (modulePath.isEmpty()) BASE_PACKAGE else "$BASE_PACKAGE.$modulePath"
        compileSdk = libs.intVersion("android-compileSdk")
        minSdk = libs.intVersion("android-minSdk")
    }
}
