plugins {
    standardKotlinModule()
    application
}

dependencies {
    implementation(project(":common"))
    implementation(project(":computed-contract-field-processor-domain"))
    implementation(project(":computed-contract-field-processor-postgres-repository"))
    implementation(project(":contract-domain"))
    implementation(project(":contract-postgres-readmodel"))
    implementation(project(":data-ingest-domain"))
    implementation(project(":data-ingest-postgres-repository"))
    implementation(libs.postgres)
    implementation(libs.hikariCP)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.testContainers.postgres)
    testImplementation(libs.flyway)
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
    mainClass.set("com.siliconatom.achilles.computedcontractfieldprocessor.appinput.AppKt")
}
