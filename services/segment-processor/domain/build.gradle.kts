plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":segment-domain"))
    implementation(project(":eventstore-api"))

    testImplementation(project(":contract-domain"))
}
