plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(libs.postgres)

    testImplementation(libs.flyway)
    testImplementation(libs.testContainers)
    testImplementation(libs.kotlinx.serialization.json)
}
