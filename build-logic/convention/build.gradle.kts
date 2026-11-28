import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    `kotlin-dsl`
}

group = "io.github.gautamcoder4019k.sharekit.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.compose.compiler.gradlePlugin)
    compileOnly(libs.koin.compiler.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "sharekit.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("compose") {
            id = "sharekit.compose"
            implementationClass = "ComposeConventionPlugin"
        }
        register("feature") {
            id = "sharekit.feature"
            implementationClass = "FeatureConventionPlugin"
        }
    }
}
