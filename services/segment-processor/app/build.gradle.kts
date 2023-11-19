plugins {
    standardKotlinModule()
    application
}

dependencies {
    implementation(project(":common"))
    implementation(project(":segment-domain"))
    implementation(project(":segment-serialiser"))
    implementation(project(":segment-processor-domain"))
    implementation(project(":segment-processor-postgres-repository"))
    implementation(project(":data-ingest-domain"))
    implementation(project(":data-ingest-postgres-repository"))
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))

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
    mainClass.set("com.siliconatom.achilles.segmentprocessor.app.AppKt")
}

