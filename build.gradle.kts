plugins {
    java
}

group = "com.happyuky7.openvoxelmoding"
val loaderVersion = "1.2.0"
val gameVersion = "0.0.8-Debug"
version = loaderVersion

// Compile-only dependency on the game jar (the dedicated server runs from it): OPENVOXEL_GAME_JAR or a known location.
// OPENVOXEL_SERVER_JAR is still accepted as an alias.
val gameJar: File = (listOfNotNull(System.getenv("OPENVOXEL_GAME_JAR"), System.getenv("OPENVOXEL_SERVER_JAR")).map { file(it) }.firstOrNull { it.exists() }
    ?: listOf("server/openvoxel.jar", "server/openvoxel-$gameVersion.jar", "../../../Game/versions/$gameVersion/openvoxel-$gameVersion.jar")
        .map { projectDir.resolve(it) }.firstOrNull { it.exists() })
    ?: error("Game JAR not found. Set OPENVOXEL_GAME_JAR=<path to openvoxel-$gameVersion.jar> or copy it to server/openvoxel.jar")

repositories { mavenCentral() }

dependencies { compileOnly(files(gameJar)) }

java {
    withJavadocJar()
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(11)
}

tasks.jar {
    archiveFileName.set("ModLoader-v$loaderVersion-vgame-$gameVersion-server.jar")
    destinationDirectory.set(projectDir.resolve("dist"))
    manifest {
        attributes(
            "Main-Class" to "com.happyuky7.openvoxelmoding.server.boot.ServerBoot",
            "Implementation-Title" to "OpenVoxel ModLoader (server)",
            "Implementation-Version" to loaderVersion,
            "Game-Version" to gameVersion,
        )
    }
}

tasks.javadoc {
    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        charSet = "UTF-8"
        windowTitle = "OpenVoxel ModLoader server API $loaderVersion"
        docTitle = "OpenVoxel ModLoader server API $loaderVersion"
        addStringOption("Xdoclint:none", "-quiet")
        overview = "src/main/javadoc/overview.html"
        val p = "com.happyuky7.openvoxelmoding.server"
        group("Plugin API", listOf("$p.api", "$p.permissions"))
        group("Internals", listOf("$p.*"))
    }
}

tasks.named<Jar>("javadocJar") {
    archiveFileName.set("ModLoader-v$loaderVersion-vgame-$gameVersion-server-javadoc.jar")
    destinationDirectory.set(projectDir.resolve("dist"))
}
