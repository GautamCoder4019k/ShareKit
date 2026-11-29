plugins {
    id(libs.plugins.sharekitFeature.get().pluginId)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.qrose)
        }
    }
}
