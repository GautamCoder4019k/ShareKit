plugins {
    id(libs.plugins.sharekitKmpLibrary.get().pluginId)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.transfer.protocol)
            api(projects.transfer.crypto)
            api(projects.transfer.transport)
        }
        commonTest.dependencies {
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.network)
        }
    }
}
