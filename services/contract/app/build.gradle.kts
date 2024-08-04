plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":common"))
    implementation(project(":authentication-auth0-auth"))
    implementation(project(":authentication-fake-auth"))
    implementation(project(":contract-domain"))
    implementation(project(":contract-ktor-http"))
    implementation(project(":contract-serialiser"))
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
    mainClass.set("com.siliconatom.achilles.contract.app.AppKt")
}
