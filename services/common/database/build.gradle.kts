import org.gradle.kotlin.dsl.testFixturesImplementation

plugins {
    standardKotlinModule()
    id("java-test-fixtures")
}

dependencies {
    testFixturesImplementation(libs.postgres)
    testFixturesImplementation(libs.flyway)
    testFixturesImplementation(libs.testContainers.postgres)
    testFixturesImplementation(libs.testContainers.cockroach)
}
