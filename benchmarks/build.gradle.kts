plugins {
    java
    id("me.champeau.jmh") version "0.7.2"
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

dependencies {
    jmh("org.openjdk.jmh:jmh-core:1.37")
    jmh("org.openjdk.jmh:jmh-generator-annprocess:1.37")
    jmh("org.openjdk.jol:jol-core:0.17")
    jmh("it.unimi.dsi:fastutil:8.5.18")
}

jmh {
    warmupIterations.set(5)
    iterations.set(8)
    fork.set(3)
    timeOnIteration.set("1s")
    resultFormat.set("JSON")
    resultsFile.set(layout.buildDirectory.file("results/face-support-jmh.json"))
    jvmArgs.set(listOf("-Xms2g", "-Xmx2g"))
    benchmarkMode.set(listOf("avgt"))
    timeUnit.set("ns")
    profilers.set(listOf("gc"))
}

tasks.register<JavaExec>("footprint") {
    dependsOn(tasks.named("jmhClasses"))
    classpath = sourceSets["jmh"].runtimeClasspath
    mainClass = "org.doublemc.benchmark.FaceSupportFootprint"
}
