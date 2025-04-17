plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":data-ingest-domain"))
    implementation(project(":data-ingest-serialiser"))
    implementation(libs.postgres)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.flyway)
    testImplementation(libs.testContainers.postgres)
}
