plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":data-ingest:domain"))
    implementation(libs.bundles.ktor.server)
    testImplementation(libs.bundles.ktor.client)
}
