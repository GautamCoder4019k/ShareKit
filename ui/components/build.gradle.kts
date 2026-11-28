plugins {
    id(libs.plugins.sharekitKmpLibrary.get().pluginId)
    id(libs.plugins.sharekitCompose.get().pluginId)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.ui.designsystem)
            api(projects.ui.core)
        }
    }
}
