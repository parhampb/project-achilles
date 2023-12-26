plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":fallow-groups-domain"))
    implementation(project(":eventstore-api"))
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
}
