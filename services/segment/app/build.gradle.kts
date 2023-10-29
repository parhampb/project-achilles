plugins {
    application
    standardKotlinModule()
}

dependencies {
    implementation(project(":eventstore-api"))
    implementation(project(":common"))
    implementation(project(":segment-domain"))
    implementation(project(":segment-ktor-http"))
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
