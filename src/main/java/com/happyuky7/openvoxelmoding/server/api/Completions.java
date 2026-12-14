package com.happyuky7.openvoxelmoding.server.api;

import net.openvoxel.engine.item.Material;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.VoxelServer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.function.Supplier;

/** Ready-made {@link Completer}s for {@link CommandBuilder#arg(int, Completer)}. */
public final class Completions {
    private Completions() {}

    /** Names of the online players. */
    public static Completer players() {
        return (sender, args) -> { List<String> out = new ArrayList<>(); for (Player p : VoxelServer.getOnlinePlayers()) out.add(p.getName()); return out; };
    }

    /** A fixed list of words. */
    public static Completer of(String... options) { List<String> list = Arrays.asList(options); return (sender, args) -> list; }

    /** Words computed each time (for example warp names). */
    public static Completer of(Supplier<? extends Collection<String>> options) { return (sender, args) -> new ArrayList<>(options.get()); }

    /** Every item material name known to the server (native items, ModLoader items, plugin items, {@code block:<name>}). */
    public static Completer materials() {
        return (sender, args) -> { List<String> out = new ArrayList<>(); for (Material m : Material.all()) out.add(m.itemName()); return out; };
    }

    /** No suggestions. */
    public static Completer none() { return (sender, args) -> new ArrayList<>(); }

    /** Candidates that start with {@code prefix} (case-insensitive), sorted, without duplicates. */
    public static List<String> filter(String prefix, Collection<String> candidates) {
        String p = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        TreeSet<String> out = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (String c : candidates) if (c != null && !c.isEmpty() && c.toLowerCase(Locale.ROOT).startsWith(p)) out.add(c);
        return new ArrayList<>(out);
    }
}
