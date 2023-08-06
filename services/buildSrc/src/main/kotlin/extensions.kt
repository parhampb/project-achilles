import org.gradle.plugin.use.PluginDependenciesSpec
import org.gradle.plugin.use.PluginDependencySpec

fun PluginDependenciesSpec.standardKotlinModule(): PluginDependencySpec {
    return id("com.siliconatom.achilles.standard-kotlin-jvm-module")
}
