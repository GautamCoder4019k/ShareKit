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

tasks.withType<Test>().configureEach {
    systemProperty("jna.library.path", providers.gradleProperty("libsodium.path").getOrElse("/opt/homebrew/lib"))
}
