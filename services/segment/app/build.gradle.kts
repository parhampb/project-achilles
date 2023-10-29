plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":common"))
    implementation(project(":segment-domain"))
    implementation(project(":segment-ktor-http"))
    implementation(project(":segment-serialiser"))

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
    mainClass.set("com.siliconatom.achilles.segment.app.AppKt")
}
