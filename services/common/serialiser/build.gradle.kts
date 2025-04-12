plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(libs.kotlinx.serialization.json)
}
