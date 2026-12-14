package com.happyuky7.openvoxelmoding.server.boot;

import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Properties;
import java.util.Random;

/**
 * {@code world.properties} of a world folder, in the format of the game's singleplayer saves
 * ({@code name}, {@code seed}, {@code created}, {@code lastPlayed}): a server world can be copied into
 * {@code saves/} and a singleplayer world can be used as a server world.
 */
final class WorldInfo {
    private WorldInfo() {}

    /** Creates the folder and its world.properties if needed. @return the seed to use */
    static long prepare(File dir, Long requested) throws Exception {
        Files.createDirectories(dir.toPath());
        File meta = new File(dir, "world.properties");
        Properties p = read(meta);
        String stored = p.getProperty("seed");
        if (stored != null) {
            try {
                long seed = Long.parseLong(stored.trim());
                if (requested != null && requested != seed) System.out.println("[ModLoader] world exists with seed " + seed + "; the configured seed " + requested + " only applies to new worlds");
                return seed;
            } catch (NumberFormatException ignored) { }
        }
        long seed = requested != null ? requested : new Random().nextLong();
        long now = System.currentTimeMillis();
        p.setProperty("name", p.getProperty("name", dir.getName()));
        p.setProperty("seed", String.valueOf(seed));
        p.setProperty("created", p.getProperty("created", String.valueOf(now)));
        p.setProperty("lastPlayed", String.valueOf(now));
        write(meta, p);
        return seed;
    }

    /** Updates lastPlayed. */
    static void touch(File dir) {
        if (dir == null) return;
        File meta = new File(dir, "world.properties");
        Properties p = read(meta);
        if (p.isEmpty()) return;
        p.setProperty("lastPlayed", String.valueOf(System.currentTimeMillis()));
        try { write(meta, p); } catch (Exception ignored) { }
    }

    private static Properties read(File f) {
        Properties p = new Properties();
        if (f.isFile()) try (InputStream in = Files.newInputStream(f.toPath())) { p.load(in); } catch (Exception error) { System.err.println("[ModLoader] " + f + ": " + error); }
        return p;
    }

    private static void write(File f, Properties p) throws Exception {
        try (OutputStream out = Files.newOutputStream(f.toPath())) { p.store(out, "OpenVoxel world"); }
    }
}
