plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":eventstore-api"))
    implementation(libs.kotlinx.serialization.core)
}
