plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":common"))
    implementation(project(":authentication-fake-auth"))
    implementation(project(":segment-domain"))
    implementation(project(":segment-postgres-readmodel"))
    implementation(project(":segment-ktor-http"))
    implementation(project(":segment-serialiser"))

    implementation(libs.postgres)
}

tasks {
    distZip {
        enabled = false
    }
}

application {
    applicationName = "app"
    mainClass.set("com.siliconatom.achilles.segment.app.AppKt")
}
