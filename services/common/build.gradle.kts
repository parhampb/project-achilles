import org.gradle.kotlin.dsl.testFixturesImplementation

plugins {
    standardKotlinModule()
    id("java-test-fixtures")
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(libs.kotlinx.serialization.json)

    testFixturesImplementation(libs.postgres)
    testFixturesImplementation(libs.flyway)
    testFixturesImplementation(libs.testContainers)
}
