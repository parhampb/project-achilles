plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":common"))
    implementation(project(":contract-domain"))
    implementation(project(":contract-ktor-http"))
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
    mainClass.set("com.siliconatom.achilles.contract.app.AppKt")
}
