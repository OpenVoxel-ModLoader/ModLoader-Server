package com.happyuky7.openvoxelmoding.server.crafting;

import com.happyuky7.openvoxelmoding.server.api.ModItems;
import com.happyuky7.openvoxelmoding.server.block.ModBlocks;
import com.happyuky7.openvoxelmoding.server.net.ClientChannel;
import net.openvoxel.engine.item.Inventory;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.item.Material;
import net.openvoxel.server.plugin.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Crafting on the player's native inventory. The ModLoader client shows the recipe book / crafting grids
 * and asks the server with {@code /mlcraft <recipeId> [times]}; the server checks and removes the
 * ingredients and gives the result. 3x3 recipes need a crafting table within {@link #TABLE_RADIUS} blocks.
 *
 * <p>Recipe list for the client: {@code ML:recipes clear}, then one or more {@code ML:recipes <entry>\u0002<entry>...}
 * lines to append, each entry {@code <id>\t<result>\t<count>\t<grid 2|3>\t<material>*<n>,<material>*<n>...}.
 */
public final class Crafting {
    private Crafting() {}

    public static final int TABLE_RADIUS = 6, MAX_TIMES = 64;
    private static final int LINE_LIMIT = 900;

    /** Recipes whose result and ingredients all exist on this server. */
    public static List<Recipes.Recipe> available() {
        List<Recipes.Recipe> out = new ArrayList<>();
        for (Recipes.Recipe r : Recipes.all()) {
            boolean ok = Material.byName(r.result) != null;
            for (String m : r.ingredients.keySet()) ok &= Material.byName(m) != null;
            if (ok) out.add(r);
        }
        return out;
    }

    public static String entry(Recipes.Recipe r) {
        StringBuilder ing = new StringBuilder();
        for (Map.Entry<String, Integer> e : r.ingredients.entrySet()) {
            if (ing.length() > 0) ing.append(',');
            ing.append(e.getKey()).append('*').append(e.getValue());
        }
        return r.id + "\t" + r.result + "\t" + r.count + "\t" + r.grid() + "\t" + ing;
    }

    /** Sends the recipe list to a ModLoader client (several lines so no chat line gets too long). */
    public static void sendRecipes(ClientChannel channel, Player p) {
        channel.send(p, "recipes clear");
        StringBuilder line = new StringBuilder();
        for (Recipes.Recipe r : available()) {
            String e = entry(r);
            if (line.length() > 0 && line.length() + e.length() + 1 > LINE_LIMIT) { channel.send(p, "recipes " + line); line.setLength(0); }
            if (line.length() > 0) line.append(ClientChannel.SEP);
            line.append(e);
        }
        if (line.length() > 0) channel.send(p, "recipes " + line);
    }

    /** {@code /mlcraft <recipeId> [times]}. @return how many times it was crafted */
    public static int craft(Player p, String id, int times) {
        Recipes.Recipe r = Recipes.byId(id);
        Material result = r == null ? null : Material.byName(r.result);
        if (r == null || result == null) { p.sendMessage("&cUnknown recipe: " + id); return 0; }
        Inventory inv = p.getInventory();
        if (inv == null || p.getEntity() == null || p.getEntity().dead) return 0;
        if (r.grid() == 3 && !ModBlocks.near(ModBlocks.CRAFTING_TABLE, p.getX(), p.getY() + 1, p.getZ(), TABLE_RADIUS)) {
            p.sendMessage("&cYou need a crafting table nearby.");
            return 0;
        }
        int can = Math.max(1, Math.min(MAX_TIMES, times));
        for (Map.Entry<String, Integer> e : r.ingredients.entrySet())
            can = Math.min(can, count(inv, e.getKey()) / e.getValue());
        if (can <= 0) { p.sendMessage("&cMissing ingredients for " + r.id + "."); return 0; }
        for (Map.Entry<String, Integer> e : r.ingredients.entrySet()) take(inv, e.getKey(), e.getValue() * can);
        ModItems.give(p, result, r.count * can);
        return can;
    }

    static int count(Inventory inv, String material) {
        int n = 0;
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.get(i);
            if (s != null && s.material() != null && material.equals(s.material().itemName())) n += s.count();
        }
        return n;
    }

    static void take(Inventory inv, String material, int amount) {
        for (int i = 0; i < inv.size() && amount > 0; i++) {
            ItemStack s = inv.get(i);
            if (s == null || s.material() == null || !material.equals(s.material().itemName())) continue;
            int used = Math.min(amount, s.count());
            amount -= used;
            if (used >= s.count()) inv.set(i, null);
            else { ItemStack rest = s.copy(); rest.setCount(s.count() - used); inv.set(i, rest); }
        }
    }
}
