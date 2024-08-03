plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":authentication-common"))
    implementation(project(":segment-domain"))
    implementation(project(":contract-domain"))
    implementation(libs.bundles.ktor.server)
    testImplementation(libs.bundles.ktor.client)
}
