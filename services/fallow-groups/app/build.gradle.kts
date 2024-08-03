plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":common"))
    implementation(project(":authentication-api-auth"))
    implementation(project(":authentication-fake-auth"))
    implementation(project(":fallow-groups-domain"))
    implementation(project(":fallow-groups-ktor-http"))
    implementation(project(":fallow-groups-serialiser"))

    implementation(libs.postgres)
}

tasks {
    distZip {
        enabled = false
    }
}

application {
    applicationName = "app"
    mainClass.set("com.siliconatom.achilles.fallowgroups.app.AppKt")
}
