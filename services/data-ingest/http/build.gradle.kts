plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":authentication-common"))
    implementation(project(":data-ingest-domain"))
    implementation(project(":data-ingest-serialiser"))
    implementation(libs.bundles.ktor.server)
    testImplementation(libs.bundles.ktor.client)
}
