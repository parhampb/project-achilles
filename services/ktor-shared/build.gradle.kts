plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":authentication-common"))
    implementation(libs.bundles.ktor.server)
}
