plugins {
    java
    alias(libs.plugins.shadow)
}

group = "dev.nandi0813"
version = "0.3.0"

java { toolchain.languageVersion = JavaLanguageVersion.of(25) }

dependencies {
    implementation(libs.bstats.bukkit)
    compileOnly(libs.paper.api)
    compileOnly(libs.zonepractice.api)
    compileOnly(libs.packetevents.spigot)
    compileOnly(libs.json)
    compileOnly(libs.lombok)
    annotationProcessor(libs.lombok)
    testImplementation(libs.paper.api)
    testImplementation(libs.zonepractice.api)
    testImplementation(libs.json)
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
tasks.withType<Jar>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
    manifest.attributes["paperweight-mappings-namespace"] = "mojang"
}

tasks.processResources {
    inputs.property("version", project.version.toString())
    filesMatching("plugin.yml") { expand("version" to project.version.toString()) }
}

tasks.test {
    useJUnitPlatform()
    failOnNoDiscoveredTests = false
}

tasks.jar { enabled = false }

tasks.shadowJar {
    archiveClassifier = ""
    relocate("org.bstats", "dev.nandi0813.zppreplay.bstats")
}

tasks.assemble { dependsOn(tasks.shadowJar) }
