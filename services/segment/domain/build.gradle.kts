plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":eventstore-api"))
    implementation(project(":contract-domain"))
    implementation(libs.kotlinx.serialization.core)
}
