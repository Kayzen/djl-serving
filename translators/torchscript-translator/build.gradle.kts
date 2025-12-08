@file:Suppress("UNCHECKED_CAST")

plugins {
    id("java")
    id("io.freefair.lombok") version "8.4"
}

repositories {
    mavenCentral()
    maven("https://oss.sonatype.org/content/repositories/snapshots/")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(11))   // you compile using JDK 17
    }
}

dependencies {
    implementation(platform("ai.djl:bom:0.34.0"))
    implementation("ai.djl:api")
    implementation("com.fasterxml.jackson.core:jackson-databind:2.12.6")
    implementation("com.fasterxml.jackson.core:jackson-annotations:2.17.1")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.12.6")
    implementation("com.google.code.gson:gson:2.10.1")
    implementation("io.netty:netty-all:4.1.109.Final")
}

tasks {
    withType<JavaCompile> {
        options.compilerArgs.add("-parameters")
    }
}
