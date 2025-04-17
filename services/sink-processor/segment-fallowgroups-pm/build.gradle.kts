plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":segment-processor-domain"))
    implementation(project(":segment-processor-postgres-repository"))
    implementation(project(":segment-domain"))
    implementation(project(":eventstore-api"))
    implementation(libs.postgres)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.bundles.ktor.client)

    testImplementation(libs.testContainers.postgres)
    testImplementation(libs.flyway)
    testImplementation(libs.ktor.client.mock)
}

tasks {
    distZip {
        enabled = false
    }
}

application {
    applicationName = "app"
    mainClass.set("com.siliconatom.achilles.sinkprocessor.segmentfallowgroupspm.AppKt")
}
