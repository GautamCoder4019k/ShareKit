import io.github.gautamcoder4019k.sharekit.buildlogic.lib
import io.github.gautamcoder4019k.sharekit.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class FeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        apply<KmpLibraryConventionPlugin>()
        apply<ComposeConventionPlugin>()

        extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.apply {
                commonMain.dependencies {
                    implementation(project(":core"))
                    implementation(project(":data"))
                    implementation(project(":data:models"))
                    implementation(project(":ui:core"))
                    implementation(project(":ui:designsystem"))
                    implementation(project(":ui:components"))
                    implementation(libs.lib("decompose"))
                    implementation(libs.lib("decompose-extensions-compose"))
                    implementation(libs.lib("decompose-extensions-compose-experimental"))
                    implementation(libs.lib("essenty-lifecycle"))
                    implementation(libs.lib("essenty-lifecycle-coroutines"))
                    implementation(libs.lib("flowext"))
                }
            }
        }
    }
}
