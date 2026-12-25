plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.serialization") version "2.4.21"
    application
    id("com.gradleup.shadow") version "9.2.2"
}

repositories {
    mavenCentral()
}

val mockAgent = configurations.create("mockAgent") {
    isTransitive = false
}

dependencies {
    implementation("io.ktor:ktor-server-core:2.3.7")
    implementation("io.ktor:ktor-server-netty:2.3.7")
    implementation("io.ktor:ktor-server-content-negotiation:2.3.7")
    implementation("io.ktor:ktor-serialization-kotlinx-json:2.3.7")
    implementation("io.ktor:ktor-server-auth-jwt:2.3.7")
    implementation("io.ktor:ktor-server-status-pages:2.3.7")
    implementation("io.ktor:ktor-server-call-logging:2.3.7")
    implementation("io.ktor:ktor-server-metrics-micrometer:2.3.7")

    implementation("com.github.ben-manes.caffeine:caffeine:3.1.8")
    implementation("io.micrometer:micrometer-registry-prometheus:1.12.2")
    implementation("org.mindrot:jbcrypt:0.4")
    runtimeOnly("ch.qos.logback:logback-classic:1.4.14")

    implementation("org.jetbrains.exposed:exposed-core:0.50.1")
    implementation("org.jetbrains.exposed:exposed-dao:0.50.1")
    implementation("org.jetbrains.exposed:exposed-jdbc:0.50.1")
    implementation("org.jetbrains.exposed:exposed-java-time:0.50.1")
    implementation("org.postgresql:postgresql:42.7.2")
    implementation("com.zaxxer:HikariCP:5.1.0")

    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation(kotlin("test-junit5"))
    testImplementation("io.ktor:ktor-server-test-host:2.3.7")
    testImplementation("io.mockk:mockk:1.13.9")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    add(mockAgent.name, "net.bytebuddy:byte-buddy-agent:1.14.6")
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("com.example.finalproject.ApplicationKt")
}

sourceSets.main {
    kotlin.srcDirs(
        "../lab7/src/main/kotlin",
        "../lab9/src/main/kotlin",
        "../lab10/src/main/kotlin",
        "../lab12/src/main/kotlin"
    )
}

sourceSets.test {
    kotlin.srcDir("../lab9/src/test/kotlin")
}

tasks.test {
    useJUnitPlatform()
    jvmArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-javaagent:${mockAgent.singleFile.absolutePath}")
    })
    testLogging.events("passed", "failed", "skipped")
}

tasks.shadowJar {
    archiveFileName.set("task-api.jar")
    mergeServiceFiles()
}