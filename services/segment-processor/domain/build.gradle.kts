plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":contract-domain"))
    implementation(project(":segment-domain"))
    implementation(project(":eventstore-api"))
}
