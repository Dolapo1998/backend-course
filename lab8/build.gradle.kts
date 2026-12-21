plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.serialization") version "2.4.21"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")
    implementation("io.ktor:ktor-server-core:2.3.7")
    implementation("io.ktor:ktor-server-netty:2.3.7")
    implementation("io.ktor:ktor-server-content-negotiation:2.3.7")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.7")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.example.concurrent.ApplicationKt")
}

tasks.register<JavaExec>("benchmark") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.example.concurrent.BenchmarkKt")
}