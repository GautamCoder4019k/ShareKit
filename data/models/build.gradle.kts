plugins {
    id(libs.plugins.sharekitKmpLibrary.get().pluginId)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
        }
    }
}
