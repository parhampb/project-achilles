plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":segment-domain"))
    implementation(libs.bundles.ktor.server)
    testImplementation(libs.bundles.ktor.client)
}
