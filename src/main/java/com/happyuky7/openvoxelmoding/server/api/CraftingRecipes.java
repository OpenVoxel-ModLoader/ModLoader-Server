package com.happyuky7.openvoxelmoding.server.api;

import com.happyuky7.openvoxelmoding.server.core.ModLoaderServer;
import com.happyuky7.openvoxelmoding.server.crafting.Crafting;
import com.happyuky7.openvoxelmoding.server.crafting.Recipes;
import net.openvoxel.server.api.VoxelServer;
import net.openvoxel.server.api.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shaped crafting recipes. Crafting runs on the server (the ModLoader client's crafting screens, key
 * {@code C} and the crafting table, ask the server), so recipes are added here, by a plugin.
 *
 * <pre>{@code
 * // in onEnable(), after declaring the items with ModItems:
 * CraftingRecipes.shaped("ruby_sword", 1, new String[]{"R", "R", "S"}, 'R', "ruby", 'S', "stick");
 * CraftingRecipes.shaped("block:glass", 2, new String[]{"SS"}, 'S', "block:sand");
 * }</pre>
 *
 * <p>Items are native material names: {@code block:<name>} for blocks, otherwise the item name. A recipe
 * matches its shape in the grid; up to 2x2 it can be crafted anywhere, bigger ones need a crafting table
 * nearby. A recipe whose result or ingredient does not exist on the server is kept but not offered.
 * Changes reach players who are online right away.
 *
 * <p>How players see it (ModLoader client 1.3, protocol feature {@code craft.v2}): every recipe is a card in the
 * crafting screen (result, ingredients with have/need counts, craft 1 / x5 / all), sorted into the category of its
 * result (blocks, tools, combat, food, materials; recipes for mod items also appear under Mods) and searchable by
 * name. A recipe is listed once the player has held one of its ingredients (or its result): discovery is kept per
 * player on the server, with the world save. Creative players see every recipe. The shape only
 * decides the station: up to 2x2 by hand, bigger needs a crafting table within {@code Crafting.TABLE_RADIUS} blocks.
 * Give armor items the {@code ModItems.Builder.armor(slot, points)} tags and they can be worn in the armor slots.
 */
public final class CraftingRecipes {
    private CraftingRecipes() {}

    /**
     * Adds a shaped recipe, or replaces the recipe with the same id (the result without {@code block:}).
     *
     * @param result material produced
     * @param count how many one craft gives (1..64)
     * @param pattern rows of the shape, one character per cell, space = empty (at most 3x3)
     * @param keys pairs of character and material: {@code 'R', "ruby", 'S', "stick"}
     * @return the recipe id
     * @throws IllegalArgumentException for a bad shape, count or key list
     */
    public static String shaped(String result, int count, String[] pattern, Object... keys) {
        if (result == null || result.isEmpty()) throw new IllegalArgumentException("result is empty");
        if (count < 1 || count > 64) throw new IllegalArgumentException("count must be 1..64");
        if (pattern == null || pattern.length == 0 || pattern.length > 3) throw new IllegalArgumentException("pattern must have 1..3 rows");
        if (keys.length % 2 != 0) throw new IllegalArgumentException("keys must be pairs of character and material");
        Map<Character, String> map = new LinkedHashMap<>();
        for (int i = 0; i < keys.length; i += 2) {
            if (!(keys[i] instanceof Character) || !(keys[i + 1] instanceof String))
                throw new IllegalArgumentException("keys must be pairs of character and material, e.g. 'S', \"stick\"");
            map.put((Character) keys[i], (String) keys[i + 1]);
        }
        for (String row : pattern) {
            if (row.length() > 3) throw new IllegalArgumentException("pattern rows are at most 3 wide");
            for (char c : row.toCharArray())
                if (c != ' ' && !map.containsKey(c)) throw new IllegalArgumentException("no material for '" + c + "' in the pattern");
        }
        String id = Recipes.register(result, count, pattern, map).id;
        resend();
        return id;
    }

    /** Removes a recipe (also a built-in one) by id or result. @return false if there was none */
    public static boolean remove(String id) {
        boolean removed = Recipes.remove(id);
        if (removed) resend();
        return removed;
    }

    /** @return ids of every recipe, including those not offered because a material is missing */
    public static List<String> ids() {
        List<String> out = new ArrayList<>();
        for (Recipes.Recipe r : Recipes.all()) out.add(r.id);
        return out;
    }

    /** Sends the recipe list again to every ModLoader client online. */
    private static void resend() {
        if (ModLoaderServer.context() == null) return; // during startup: players get it when they join
        for (Player p : VoxelServer.getOnlinePlayers())
            if (ModLoaderServer.context().channel.isModded(p)) Crafting.sendRecipes(ModLoaderServer.context().channel, p);
    }
}
