package com.happyuky7.openvoxelmoding.server.core;

import com.happyuky7.openvoxelmoding.server.config.ServerSettings;
import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.VoxelServer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Text placeholders: {online} {max} {player} {prefix} {suffix} {server} {version} {provider}, plus the ones
 * plugins add with {@link #register} (through {@code ModLoader.registerPlaceholder}).
 */
public final class Placeholders {
    private static final Map<String, Function<Player, String>> CUSTOM = new ConcurrentHashMap<>();
    private final ServerSettings settings;
    private final String version;

    public Placeholders(ServerSettings settings, String version) { this.settings = settings; this.version = version; }

    /** Adds or replaces {@code {name}}; a null function removes it. */
    public static void register(String name, Function<Player, String> value) {
        String key = "{" + name.replace("{", "").replace("}", "") + "}";
        if (value == null) CUSTOM.remove(key); else CUSTOM.put(key, value);
    }

    public String apply(String s, Player p) {
        if (s == null) return "";
        int max = settings.maxPlayers();
        String out = s.replace("{online}", String.valueOf(VoxelServer.getOnlinePlayers().size()))
                .replace("{max}", max > 0 ? String.valueOf(max) : "-")
                .replace("{player}", p.getName())
                .replace("{prefix}", Permissions.prefix(p))
                .replace("{suffix}", Permissions.suffix(p))
                .replace("{server}", settings.serverName())
                .replace("{version}", version)
                .replace("{provider}", Permissions.providerName());
        if (out.indexOf('{') < 0) return out;
        for (Map.Entry<String, Function<Player, String>> e : CUSTOM.entrySet()) {
            if (!out.contains(e.getKey())) continue;
            String v;
            try { v = e.getValue().apply(p); } catch (Throwable error) { v = "?"; }
            out = out.replace(e.getKey(), v == null ? "" : v);
        }
        return out;
    }
}
