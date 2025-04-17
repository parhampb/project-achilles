plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":segment-processor-domain"))
    implementation(project(":segment-domain"))
    implementation(project(":contract-domain"))
    implementation(project(":eventstore-api"))
    implementation(libs.postgres)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.testContainers.postgres)
    testImplementation(libs.flyway)
}
