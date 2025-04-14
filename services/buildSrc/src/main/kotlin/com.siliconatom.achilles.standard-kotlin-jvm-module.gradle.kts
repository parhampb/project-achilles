group = "com.siliconatom.achilles"

plugins {
    kotlin("jvm")
}

kotlin {
    jvmToolchain(23)
}

repositories {
    mavenCentral()
    gradlePluginPortal()
}

val catalogs = extensions.getByType<VersionCatalogsExtension>()
val libs = catalogs.named("libs")

dependencies {
    implementation(kotlin("stdlib"))
    implementation(libs.findLibrary("slf4j-api").get())
    implementation(libs.findLibrary("slf4j-simple").get())
    testImplementation(kotlin("test"))
    testImplementation(libs.findLibrary("junit-params").get())
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
    }
}
