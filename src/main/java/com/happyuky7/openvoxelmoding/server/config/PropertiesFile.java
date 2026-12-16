package com.happyuky7.openvoxelmoding.server.config;

import com.happyuky7.openvoxelmoding.server.permissions.Permissions;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** A {@code .properties} file in {@code plugins/ModLoader}, loaded on {@link #load()} and written on every {@link #save()}. */
public final class PropertiesFile {
    private final String name;
    private final Properties props = new Properties();

    private final boolean perWorld;
    private Path loadedFrom;

    public PropertiesFile(String name) { this(name, false); }

    private PropertiesFile(String name, boolean perWorld) { this.name = name; this.perWorld = perWorld; }

    /** A file kept with the world save ({@code <world>/modloader/<name>}), like the player inventories it belongs to. */
    public static PropertiesFile inWorld(String name) { return new PropertiesFile(name, true); }

    private Path folder() {
        if (perWorld) {
            java.io.File save = com.happyuky7.openvoxelmoding.server.block.GameAccess.saveDir();
            if (save != null) return save.toPath().resolve("modloader");
        }
        return Permissions.dataFolder();
    }

    public Path path() { return folder().resolve(name); }

    /** Per-world files follow the running world: reloaded when it changed. */
    private void ensureLoaded() { if (perWorld && !path().equals(loadedFrom)) load(); }

    public PropertiesFile load() {
        props.clear();
        Path f = path();
        loadedFrom = f;
        if (!Files.isRegularFile(f)) return this;
        try (InputStream in = Files.newInputStream(f)) { props.load(in); }
        catch (Exception error) { System.err.println("[ModLoader] " + name + ": " + error); }
        return this;
    }

    public void save() {
        try {
            Files.createDirectories(folder());
            try (OutputStream out = Files.newOutputStream(path())) { props.store(out, "OpenVoxel ModLoader"); }
        } catch (Exception error) { System.err.println("[ModLoader] " + name + ": " + error); }
    }

    public String get(String key) { ensureLoaded(); return props.getProperty(key); }
    public String get(String key, String def) { ensureLoaded(); return props.getProperty(key, def); }
    public void set(String key, String value) { ensureLoaded(); props.setProperty(key, value); }
    public boolean remove(String key) { return props.remove(key) != null; }
    public java.util.Set<String> keys() { return props.stringPropertyNames(); }
}
