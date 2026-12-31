plugins {
    java
}

// -PcoreOnly        : compile and test the Bukkit-free core only (no Paper repository needed)
// -PpaperApiJar=path: compile against a locally built paper-api jar instead of repo.papermc.io
val coreOnly = providers.gradleProperty("coreOnly").isPresent
val localApi = providers.gradleProperty("paperApiJar").orNull

java {
    toolchain.languageVersion = JavaLanguageVersion.of(25)
}

repositories {
    // Paper first: its group serves paper-api and also proxies what paper-api depends on
    if (!coreOnly && localApi == null) {
        maven("https://repo.papermc.io/repository/maven-public/")
    }
    mavenCentral()
}

dependencies {
    val paper = "io.papermc.paper:paper-api:${providers.gradleProperty("paperVersion").get()}"
    when {
        coreOnly -> {
            compileOnly("org.joml:joml:1.10.9")
            compileOnly("org.yaml:snakeyaml:2.2")
        }
        localApi != null -> {
            compileOnly(files(localApi))
            listOf("net.kyori:adventure-api:5.2.0", "net.kyori:adventure-text-minimessage:5.2.0",
                "net.kyori:adventure-text-serializer-plain:5.2.0", "com.google.guava:guava:33.6.0-jre",
                "org.jetbrains:annotations:26.1.0", "org.jspecify:jspecify:1.0.0", "net.md-5:bungeecord-chat:1.21-R0.4",
                "org.joml:joml:1.10.9", "org.yaml:snakeyaml:2.2").forEach { compileOnly(it) }
        }
        else -> compileOnly(paper)
    }
    testImplementation("org.joml:joml:1.10.9")
    testImplementation("org.yaml:snakeyaml:2.2")
    testImplementation(platform("org.junit:junit-bom:5.13.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

if (coreOnly) {
    sourceSets.main {
        java.setIncludes(listOf("dev/bobbyboss/core/**"))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release = 25
    options.compilerArgs.add("-Xlint:deprecation")
}

tasks.processResources {
    val props = mapOf("version" to project.version)
    inputs.properties(props)
    filesMatching("plugin.yml") { expand(props) }
}

tasks.test {
    useJUnitPlatform()
}

tasks.jar {
    archiveBaseName = "BobbyBoss"
    if (coreOnly) archiveClassifier = "core-only-not-a-plugin"
}

tasks.register<JavaExec>("preview") {
    description = "Renders the boss model and animations to docs/preview (headless)."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "dev.bobbyboss.preview.Preview"
    jvmArgs("-Djava.awt.headless=true")
    args(layout.projectDirectory.dir("docs/preview").asFile.absolutePath)
}

tasks.register<JavaExec>("review") {
    description = "Contact sheets of recorded attacks: -PrecDir=<folder of recordings>"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("dev.bobbyboss.preview.Review")
    args(providers.gradleProperty("recDir").getOrElse("rec"), "docs/preview/attacks")
}

tasks.register<JavaExec>("bedrockSim") {
    description = "Draws the boss as Java and as the Bedrock pack compose it"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("dev.bobbyboss.preview.BedrockSim")
    args("docs/preview")
}
