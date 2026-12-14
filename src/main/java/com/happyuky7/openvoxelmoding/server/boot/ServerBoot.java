package com.happyuky7.openvoxelmoding.server.boot;

import com.happyuky7.openvoxelmoding.server.core.BuildInfo;

import java.io.File;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Entry point of the dedicated server for game builds without a server main class (0.0.8-Debug).
 * The game jar must be on the classpath next to this jar; when started with {@code java -jar} the
 * boot finds the game jar ({@code --game-jar}, {@code server.game-jar}, {@code OPENVOXEL_GAME_JAR}...)
 * and restarts itself with the right classpath. Everything game-related lives in {@link DedicatedServer}.
 */
public final class ServerBoot {
    private ServerBoot() {}

    public static void main(String[] args) throws Exception {
        BootOptions options;
        try { options = BootOptions.parse(args); }
        catch (RuntimeException error) { System.err.println("[ModLoader] " + error.getMessage()); System.err.println(BootOptions.USAGE); System.exit(2); return; }
        if (options.help) { System.out.println(BootOptions.USAGE); return; }
        if (options.version) { System.out.println("OpenVoxel ModLoader server " + BuildInfo.VERSION + " (game " + BuildInfo.GAME_VERSION + ")"); return; }
        if (ServerBoot.class.getClassLoader().getResource("net/openvoxel/server/GameServer.class") == null) {
            System.exit(relaunch(options, args));
            return;
        }
        // Loaded by name so this class never links against game classes before the check above.
        Class.forName("com.happyuky7.openvoxelmoding.server.boot.DedicatedServer")
                .getMethod("run", BootOptions.class).invoke(null, options);
    }

    /** Starts a child JVM with the game jar on the classpath (same JVM flags, console attached). */
    private static int relaunch(BootOptions options, String[] args) throws Exception {
        Path game = findGameJar(options.gameJar);
        if (game == null) {
            System.err.println("EN: Game jar not found. Pass --game-jar <openvoxel-0.0.8-Debug.jar>, set server.game-jar in server.properties.yml or OPENVOXEL_GAME_JAR.");
            System.err.println("ES: No se encontró el jar del juego. Usa --game-jar <openvoxel-0.0.8-Debug.jar>, server.game-jar en server.properties.yml u OPENVOXEL_GAME_JAR.");
            return 1;
        }
        Path self = Paths.get(ServerBoot.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<String> cmd = new ArrayList<>();
        cmd.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
        cmd.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments());
        cmd.add("-cp");
        cmd.add(game.toAbsolutePath() + File.pathSeparator + self.toAbsolutePath());
        cmd.add(ServerBoot.class.getName());
        cmd.addAll(Arrays.asList(args));
        System.out.println("[ModLoader] game jar: " + game.toAbsolutePath());
        Process child = new ProcessBuilder(cmd).inheritIO().start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (child.isAlive()) { child.destroy(); try { child.waitFor(); } catch (InterruptedException ignored) { } }
        }, "ModLoader-relaunch"));
        return child.waitFor();
    }

    /** Game jar from the option/config, OPENVOXEL_GAME_JAR, OPENVOXEL_SERVER_JAR or the usual folders. */
    static Path findGameJar(String configured) {
        List<String> candidates = new ArrayList<>();
        if (configured != null && !configured.trim().isEmpty()) candidates.add(configured.trim());
        for (String env : new String[]{"OPENVOXEL_GAME_JAR", "OPENVOXEL_SERVER_JAR"}) if (System.getenv(env) != null) candidates.add(System.getenv(env));
        candidates.add("server/openvoxel.jar");
        candidates.add("server/openvoxel-" + BuildInfo.GAME_VERSION + ".jar");
        candidates.add("../../../Game/versions/" + BuildInfo.GAME_VERSION + "/openvoxel-" + BuildInfo.GAME_VERSION + ".jar");
        for (String c : candidates) {
            Path p = Paths.get(c);
            if (Files.isRegularFile(p)) return p;
        }
        return null;
    }
}
