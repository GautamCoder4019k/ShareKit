plugins {
    id(libs.plugins.sharekitKmpLibrary.get().pluginId)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.data.models)
            api(projects.transfer.engine)
            implementation(projects.core)
            implementation(libs.filekit.core)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}
