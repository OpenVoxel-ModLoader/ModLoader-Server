package com.happyuky7.openvoxelmoding.server.api;

import net.openvoxel.server.plugin.Plugin;
import net.openvoxel.server.plugin.YamlConfig;

import java.io.File;
import java.nio.file.Files;

/**
 * Extra YAML files in a plugin's data folder ({@code plugins/<Name>/}), next to the native
 * {@code getConfig()} / {@code saveDefaultConfig()} for {@code config.yml}.
 *
 * <pre>{@code
 * YamlConfig messages = Configs.load(this, "messages.yml");   // copied from the jar the first time
 * String hello = Configs.color(messages.getString("join", "&aWelcome {player}"));
 * }</pre>
 */
public final class Configs {
    private Configs() {}

    /**
     * Loads {@code plugins/<Name>/<file>}. If the file is missing it is first copied from the same path inside
     * the plugin jar (when present). Missing keys fall back to the jar's version as defaults.
     */
    public static YamlConfig load(Plugin plugin, String file) {
        File target = new File(plugin.getDataFolder(), file);
        byte[] bundled;
        try { bundled = plugin.getResourceBytes(file); } catch (Throwable missing) { bundled = null; }
        try {
            if (!target.exists() && bundled != null) {
                Files.createDirectories(target.getAbsoluteFile().getParentFile().toPath());
                Files.write(target.toPath(), bundled);
            }
        } catch (Exception error) { plugin.getLogger().warning("cannot write " + target + ": " + error); }
        YamlConfig config = YamlConfig.load(target);
        if (bundled != null) config.setDefaults(YamlConfig.load(new java.io.ByteArrayInputStream(bundled)));
        return config;
    }

    /** Writes {@code config} to {@code plugins/<Name>/<file>}. @return false on error (logged) */
    public static boolean save(Plugin plugin, String file, YamlConfig config) {
        File target = new File(plugin.getDataFolder(), file);
        try {
            Files.createDirectories(target.getAbsoluteFile().getParentFile().toPath());
            config.save(target);
            return true;
        } catch (Exception error) { plugin.getLogger().warning("cannot save " + target + ": " + error); return false; }
    }

    /** Converts {@code §} codes to {@code &} codes (OpenVoxel chat uses {@code &}); handy for text from other tools. */
    public static String color(String text) { return text == null ? "" : text.replace('§', '&'); }
}
