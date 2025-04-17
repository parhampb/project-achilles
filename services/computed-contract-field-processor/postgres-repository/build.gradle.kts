plugins {
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":computed-contract-field-processor-domain"))
    implementation(project(":contract-domain"))
    implementation(libs.postgres)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.testContainers.postgres)
    testImplementation(libs.flyway)
}

sourceSets {
    main {
        resources {
            srcDir("../../contract-rmp/migrator")
        }
    }
}
