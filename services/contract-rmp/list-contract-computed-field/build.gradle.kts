plugins {
    application
    standardKotlinModule()
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    implementation(project(":common"))
    implementation(project(":eventstore-api"))
    implementation(project(":eventstore-postgres"))
    implementation(project(":contract-domain"))
    implementation(project(":contract-serialiser"))
    implementation(libs.postgres)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.flyway)
    testImplementation(libs.testContainers.postgres)
}

sourceSets {
    main {
        resources {
            srcDir("../migrator")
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
    mainClass.set("com.siliconatom.achilles.contractrmp.listcontractcomputedfield.AppKt")
}
