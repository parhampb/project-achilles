plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":common"))
    implementation(project(":data-ingest-domain"))
    implementation(project(":data-ingest-http"))
    implementation(project(":data-ingest-postgres-repository"))
    implementation(project(":contract-serialiser"))

    implementation(libs.postgres)
}

tasks {
    distZip {
        enabled = false
    }
    distTar {
        archiveBaseName.set("app")
    }
}

application {
    mainClass.set("com.siliconatom.achilles.dataingest.app.AppKt")
}
