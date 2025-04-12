plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(libs.postgres)

    testImplementation(testFixtures(project(":common-database")))
    testImplementation(libs.kotlinx.serialization.json)
}
