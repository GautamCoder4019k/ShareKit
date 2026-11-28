import io.github.gautamcoder4019k.sharekit.buildlogic.configureAndroidLibrary
import io.github.gautamcoder4019k.sharekit.buildlogic.configureKotlinMultiplatform
import io.github.gautamcoder4019k.sharekit.buildlogic.libs
import io.github.gautamcoder4019k.sharekit.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.koin.compiler.plugin.KoinGradleExtension

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        with(pluginManager) {
            apply(libs.pluginId("kotlinMultiplatform"))
            apply(libs.pluginId("androidMultiplatformLibrary"))
            apply(libs.pluginId("kotlinSerialization"))
            apply(libs.pluginId("koinCompiler"))
        }

        extensions.configure<KoinGradleExtension> {
            userLogs.set(false)
            debugLogs.set(false)
            compileSafety.set(false)
        }

        extensions.configure<KotlinMultiplatformExtension> {
            configureKotlinMultiplatform(this)
            configureAndroidLibrary(this)
        }
    }
}
