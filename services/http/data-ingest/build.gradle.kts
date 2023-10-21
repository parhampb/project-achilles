plugins {
    standardKotlinModule()
}

dependencies {
    implementation(libs.bundles.ktor.server)
    testImplementation(libs.bundles.ktor.client)
}
