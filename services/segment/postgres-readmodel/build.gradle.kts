plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":segment-domain"))
    implementation(project(":contract-domain"))
    implementation(libs.postgres)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.flyway)
    testImplementation(libs.testContainers.postgres)
}

sourceSets {
    test {
        resources {
            srcDir("../../segment-rmp/migrator")
        }
    }
}
