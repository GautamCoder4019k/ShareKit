plugins {
    id(libs.plugins.sharekitKmpLibrary.get().pluginId)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.io.core)
            implementation(libs.ktor.network)
        }
        jvmMain.dependencies {
            implementation(libs.jmdns)
        }
    }
}
