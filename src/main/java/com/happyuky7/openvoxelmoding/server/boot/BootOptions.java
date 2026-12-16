package com.happyuky7.openvoxelmoding.server.boot;

import com.happyuky7.openvoxelmoding.server.config.Yaml;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;

/**
 * Settings of the dedicated server: the {@code server} section of {@code server.properties.yml},
 * overridden by command-line arguments. Uses only the JDK (read before the game jar is on the classpath).
 */
public final class BootOptions {
    public int port = 25565;
    /** null = keep the seed stored in the world, or pick a random one for a new world. */
    public Long seed;
    public boolean onlineMode;
    public String authServer = "https://open-voxel.net";
    /** null/empty = auto (taken from the client). */
    public String serverId;
    public String world = "world";
    public int saveIntervalMinutes = 5;
    public String gameJar = "";
    public String config = "server.properties.yml";
    public boolean help, version;

    static final String USAGE = String.join("\n",
            "OpenVoxel ModLoader dedicated server",
            "",
            "  java -cp <openvoxel-0.0.9-Debug.jar>" + java.io.File.pathSeparator + "<ModLoader server jar> com.happyuky7.openvoxelmoding.server.boot.ServerBoot [options]",
            "  java -jar <ModLoader server jar> --game-jar <openvoxel-0.0.9-Debug.jar> [options]",
            "",
            "Options (defaults come from the 'server' section of server.properties.yml):",
            "  --port <n>                 TCP port (25565)",
            "  --world <dir>              world folder (world); a singleplayer save folder works too",
            "  --seed <n|random>          seed for a NEW world (an existing world keeps its seed)",
            "  --online-mode <true|false> verify sessions with the auth server (false)",
            "  --auth-server <url>        auth server for online mode (https://open-voxel.net)",
            "  --server-id <id>           server id for online mode (auto)",
            "  --save-interval <minutes>  autosave period, 0 = only on stop (5)",
            "  --game-jar <path>          game jar, only needed with java -jar",
            "  --config <file>            settings file (server.properties.yml)",
            "  --version, --help");

    public static BootOptions parse(String[] args) {
        BootOptions o = new BootOptions();
        for (int i = 0; i < args.length; i++) if (args[i].equals("--config") && i + 1 < args.length) o.config = args[i + 1];
        o.readConfig(Paths.get(o.config));
        for (int i = 0; i < args.length; i++) {
            String a = args[i];
            String key = a, value = null;
            int eq = a.indexOf('=');
            if (a.startsWith("--") && eq > 0) { key = a.substring(0, eq); value = a.substring(eq + 1); }
            else if (i + 1 < args.length && !args[i + 1].startsWith("--")) value = args[i + 1];
            boolean consumed = value != null && eq < 0;
            switch (key.toLowerCase(Locale.ROOT)) {
                case "--help": case "-h": case "-?": o.help = true; continue;
                case "--version": case "-v": o.version = true; continue;
                case "--nogui": case "nogui": continue;
                case "--port": o.port = Integer.parseInt(req(key, value)); break;
                case "--world": case "--world-dir": o.world = req(key, value); break;
                case "--seed": o.seed = parseSeed(req(key, value)); break;
                case "--online-mode": o.onlineMode = Boolean.parseBoolean(req(key, value)); break;
                case "--auth-server": o.authServer = req(key, value); break;
                case "--server-id": o.serverId = autoId(req(key, value)); break;
                case "--save-interval": o.saveIntervalMinutes = Integer.parseInt(req(key, value)); break;
                case "--game-jar": o.gameJar = req(key, value); break;
                case "--config": break;
                default: System.err.println("[ModLoader] unknown argument ignored: " + a); consumed = false;
            }
            if (consumed) i++;
        }
        return o;
    }

    private void readConfig(Path file) {
        Yaml y = Yaml.load(file);
        port = y.getInt("server.port", port);
        String s = y.get("server.seed", "").trim();
        if (!s.isEmpty()) seed = parseSeed(s);
        onlineMode = y.getBool("server.online-mode", onlineMode);
        authServer = y.get("server.auth-server", authServer);
        serverId = autoId(y.get("server.server-id", ""));
        world = y.get("server.world", world);
        saveIntervalMinutes = y.getInt("server.save-interval-minutes", saveIntervalMinutes);
        gameJar = y.get("server.game-jar", y.get("server.jar", ""));
    }

    private static String req(String key, String value) {
        if (value == null) throw new IllegalArgumentException(key + " needs a value");
        return value;
    }

    private static Long parseSeed(String s) {
        if (s.equalsIgnoreCase("random") || s.isEmpty()) return null;
        try { return Long.parseLong(s.trim()); } catch (NumberFormatException e) { return (long) s.hashCode(); }
    }

    private static String autoId(String s) {
        String v = s == null ? "" : s.trim();
        return v.isEmpty() || v.equalsIgnoreCase("auto") || v.equalsIgnoreCase("auto-from-client") ? null : v;
    }
}
