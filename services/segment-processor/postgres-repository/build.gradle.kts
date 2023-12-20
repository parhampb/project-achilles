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

    testImplementation(libs.testContainers)
    testImplementation(libs.flyway)
}
