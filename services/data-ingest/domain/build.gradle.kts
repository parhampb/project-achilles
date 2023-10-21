plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":domain:contract"))
    implementation(project(":eventstore:api"))
}
