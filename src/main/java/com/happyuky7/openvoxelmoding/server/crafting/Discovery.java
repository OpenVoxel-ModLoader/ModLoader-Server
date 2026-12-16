package com.happyuky7.openvoxelmoding.server.crafting;

import com.happyuky7.openvoxelmoding.server.config.PropertiesFile;
import com.happyuky7.openvoxelmoding.server.net.ClientChannel;
import com.happyuky7.openvoxelmoding.server.player.GameModes;
import net.openvoxel.engine.item.Inventory;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.server.api.Player;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Recipe discovery (protocol 2, feature {@code craft.v2}): a recipe becomes known to a player the first time
 * they hold one of its ingredients (or its result). Kept per player with the world save ({@code <world>/modloader/recipes-known.properties}) and sent
 * as {@code known clear} + {@code known <id>,<id>...}. The ModLoader client asks with {@code /mlknown} when it
 * opens a crafting screen. Discovery only decides what the client lists: {@code /mlcraft} still checks the
 * ingredients and the station, so an unknown recipe can never be crafted without its items anyway.
 */
public final class Discovery {
    private final PropertiesFile file = PropertiesFile.inWorld("recipes-known.properties");
    private final ClientChannel channel;

    public Discovery(ClientChannel channel) { this.channel = channel; }

    public void load() { file.load(); }

    public Set<String> known(Player p) {
        String v = file.get(GameModes.key(p));
        if (v == null || v.isEmpty()) return new LinkedHashSet<>();
        Set<String> out = new LinkedHashSet<>();
        Collections.addAll(out, v.split(","));
        return out;
    }

    /** Scans the inventory, stores newly discovered recipes and (if {@code send} or something changed) sends the list. */
    public void update(Player p, boolean send) {
        Set<String> known = known(p);
        Set<String> held = new HashSet<>();
        Inventory inv = p.getInventory();
        if (inv != null) for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.get(i);
            if (s != null && s.material() != null) held.add(s.material().itemName());
        }
        boolean changed = false;
        for (Recipes.Recipe r : Crafting.available()) {
            if (known.contains(r.id)) continue;
            boolean found = held.contains(r.result);
            for (String m : r.ingredients.keySet()) found |= held.contains(m);
            if (found) { known.add(r.id); changed = true; }
        }
        if (changed) { file.set(GameModes.key(p), String.join(",", known)); file.save(); }
        if (!changed && !send) return;
        channel.send(p, "known clear");
        StringBuilder line = new StringBuilder();
        for (String id : known) {
            if (line.length() > 800) { channel.send(p, "known " + line); line.setLength(0); }
            if (line.length() > 0) line.append(',');
            line.append(id);
        }
        if (line.length() > 0) channel.send(p, "known " + line);
    }
}
