plugins {
    standardKotlinModule()
    application
}

dependencies {
    implementation(project(":common"))
    implementation(project(":contract-domain"))
    implementation(project(":computed-contract-field-processor-domain"))
    implementation(project(":computed-contract-field-processor-postgres-repository"))
    implementation(libs.postgres)
    implementation(libs.hikariCP)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.bundles.ktor.client)

    testImplementation(libs.testContainers.postgres)
    testImplementation(libs.flyway)
    testImplementation(libs.ktor.client.mock)
}

sourceSets {
    test {
        resources {
            srcDir("../../contract-rmp/migrator")
        }
    }
}

tasks {
    distZip {
        enabled = false
    }
}

application {
    applicationName = "app"
    mainClass.set("com.siliconatom.achilles.computedcontractfieldprocessor.appoutput.AppKt")
}
