plugins {
    id(libs.plugins.sharekitKmpLibrary.get().pluginId)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.decompose)
            api(libs.essenty.lifecycle)
            api(libs.essenty.lifecycle.coroutines)
            api(libs.flowext)
        }
    }
}
