plugins {
    standardKotlinModule()
}

dependencies {
    api(project(":authentication-common"))
    implementation(libs.jwt)
}
