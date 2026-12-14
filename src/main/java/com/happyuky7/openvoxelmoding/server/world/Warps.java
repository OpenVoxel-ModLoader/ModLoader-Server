package com.happyuky7.openvoxelmoding.server.world;

import com.happyuky7.openvoxelmoding.server.config.PropertiesFile;
import net.openvoxel.server.plugin.Location;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** World spawn ({@code @spawn}) and named warps, stored in {@code warps.properties}. */
public final class Warps {
    private final PropertiesFile file;

    public Warps(PropertiesFile file) { this.file = file; }

    public Location spawn() { return parse(file.get("@spawn")); }
    public void setSpawn(Location l) { file.set("@spawn", format(l)); file.save(); }

    public Location get(String name) { return parse(file.get(name.toLowerCase(Locale.ROOT))); }
    public void set(String name, Location l) { file.set(name.toLowerCase(Locale.ROOT), format(l)); file.save(); }
    public boolean delete(String name) { boolean r = file.remove(name.toLowerCase(Locale.ROOT)); file.save(); return r; }

    public List<String> names() {
        List<String> n = new ArrayList<>();
        for (String k : file.keys()) if (!k.startsWith("@")) n.add(k);
        Collections.sort(n);
        return n;
    }

    public static boolean validName(String name) { return name.matches("[a-z0-9_-]{1,32}"); }

    private static String format(Location l) { return l.getX() + "," + l.getY() + "," + l.getZ() + "," + l.getYaw() + "," + l.getPitch(); }

    private static Location parse(String s) {
        if (s == null) return null;
        try {
            String[] p = s.split(",");
            return new Location(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]), p.length > 3 ? Float.parseFloat(p[3]) : 0f, p.length > 4 ? Float.parseFloat(p[4]) : 0f);
        } catch (Exception e) { return null; }
    }
}
