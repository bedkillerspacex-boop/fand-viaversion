plugins {
    `java-library`
}

group = "io.fand"
version = "0.1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

val bundledRuntime by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

val fandApiJar = providers.environmentVariable("FAND_API_JAR")
    .map { file(it) }
    .orElse(layout.projectDirectory.file("libs/fand-api.jar").asFile)

dependencies {
    compileOnly(files(fandApiJar))
    compileOnly("com.google.code.gson:gson:2.11.0")
    compileOnly("net.kyori:adventure-api:4.17.0")
    compileOnly("net.kyori:adventure-text-serializer-gson:4.17.0")
    compileOnly("io.netty:netty-transport:4.2.15.Final")
    compileOnly("io.netty:netty-codec:4.2.15.Final")
    compileOnly("org.jetbrains:annotations:24.1.0")
    compileOnly("org.jspecify:jspecify:1.0.0")
    compileOnly("org.slf4j:slf4j-api:2.0.13")

    implementation("com.viaversion:viaversion-common:5.9.1")
    bundledRuntime("com.viaversion:viaversion-common:5.9.1")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.named<Jar>("jar") {
    archiveBaseName.set("fand-viaversion")
    archiveClassifier.set("")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    from({
        bundledRuntime.resolvedConfiguration.resolvedArtifacts.map {
            if (it.file.isDirectory) it.file else zipTree(it.file)
        }
    })
    manifest {
        attributes(
            "Implementation-Title" to "Fand ViaVersion",
            "Implementation-Version" to project.version,
        )
    }
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA")
    exclude("META-INF/versions/*/module-info.class")
    exclude("**/module-info.class")
}
