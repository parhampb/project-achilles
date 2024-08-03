plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":common"))
    implementation(project(":authentication-fake-auth"))
    implementation(project(":data-ingest-domain"))
    implementation(project(":data-ingest-http"))
    implementation(project(":data-ingest-postgres-repository"))
    implementation(project(":contract-domain"))
    implementation(project(":contract-postgres-readmodel"))

    implementation(libs.postgres)
}

tasks {
    distZip {
        enabled = false
    }
}

application {
    applicationName = "app"
    mainClass.set("com.siliconatom.achilles.dataingest.app.AppKt")
}
