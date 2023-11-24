plugins {
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":contract-domain"))
    implementation(project(":contract-serialiser"))
    implementation(libs.postgres)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.flyway)
    testImplementation(libs.testContainers)
}

sourceSets {
    main {
        resources {
            srcDir("../migrator")
        }
    }
}
