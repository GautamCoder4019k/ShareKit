import io.github.gautamcoder4019k.sharekit.buildlogic.lib
import io.github.gautamcoder4019k.sharekit.buildlogic.libs
import io.github.gautamcoder4019k.sharekit.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class ComposeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        with(pluginManager) {
            apply(libs.pluginId("composeMultiplatform"))
            apply(libs.pluginId("composeCompiler"))
        }

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.apply {
                commonMain.dependencies {
                    implementation(libs.lib("compose-runtime"))
                    implementation(libs.lib("compose-foundation"))
                    implementation(libs.lib("compose-ui"))
                    implementation(libs.lib("compose-material3"))
                    implementation(libs.lib("compose-materialIconsExtended"))
                    implementation(libs.lib("compose-components-resources"))
                    implementation(libs.lib("compose-uiToolingPreview"))
                    implementation(libs.lib("androidx-lifecycle-runtimeCompose"))
                }
                androidMain.dependencies {
                    implementation(libs.lib("compose-uiTooling"))
                }
            }
        }
    }
}
