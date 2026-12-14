package com.happyuky7.openvoxelmoding.server.crafting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Shaped recipes, the same list as the ModLoader client's recipe book. Items are native material names:
 * {@code block:<name>} for blocks, otherwise the item name. A recipe's id is its result name without
 * {@code block:}. Recipes up to 2x2 can be crafted anywhere, bigger ones need a crafting table nearby.
 */
public final class Recipes {
    private Recipes() {}

    public static final class Recipe {
        public final String id, result;
        public final int count;
        public final String[] pattern;
        /** Ingredient material -> amount used by one craft. */
        public final Map<String, Integer> ingredients;

        Recipe(String result, int count, String[] pattern, Map<Character, String> keys) {
            this.result = result;
            this.count = count;
            this.pattern = pattern;
            this.id = result.startsWith("block:") ? result.substring(6) : result;
            Map<String, Integer> need = new LinkedHashMap<>();
            for (String row : pattern)
                for (char c : row.toCharArray()) {
                    String m = keys.get(c);
                    if (m != null) need.merge(m, 1, Integer::sum);
                }
            this.ingredients = Collections.unmodifiableMap(need);
        }

        public int width() { int w = 0; for (String r : pattern) w = Math.max(w, r.length()); return w; }
        public int height() { return pattern.length; }
        /** 2 = fits the inventory grid, 3 = needs a crafting table. */
        public int grid() { return width() <= 2 && height() <= 2 ? 2 : 3; }
    }

    /** Read on the tick thread while plugins may add recipes from theirs. */
    private static final List<Recipe> ALL = new CopyOnWriteArrayList<>();

    public static List<Recipe> all() { return Collections.unmodifiableList(ALL); }

    public static Recipe byId(String id) {
        if (id == null) return null;
        for (Recipe r : ALL) if (r.id.equalsIgnoreCase(id) || r.result.equalsIgnoreCase(id)) return r;
        return null;
    }

    /** Adds a recipe, replacing one with the same id (its result without {@code block:}). */
    public static Recipe register(String result, int count, String[] pattern, Map<Character, String> keys) {
        Recipe r = new Recipe(result, count, pattern.clone(), keys);
        ALL.removeIf(old -> old.id.equalsIgnoreCase(r.id));
        ALL.add(r);
        return r;
    }

    /** @return false if no recipe has this id */
    public static boolean remove(String id) {
        return ALL.removeIf(r -> r.id.equalsIgnoreCase(id) || r.result.equalsIgnoreCase(id));
    }

    private static void add(String result, int count, String[] pattern, Object... keyValues) {
        Map<Character, String> keys = new LinkedHashMap<>();
        for (int k = 0; k + 1 < keyValues.length; k += 2) keys.put((Character) keyValues[k], (String) keyValues[k + 1]);
        ALL.add(new Recipe(result, count, pattern, keys));
    }

    static {
        String log = "block:oak_log", planks = "oak_planks", stone = "block:stone", stick = "stick";
        add("oak_planks", 4, new String[]{"L"}, 'L', log);
        add("stick", 4, new String[]{"P", "P"}, 'P', planks);
        add("crafting_table", 1, new String[]{"PP", "PP"}, 'P', planks);
        add("chest", 1, new String[]{"PPP", "P P", "PPP"}, 'P', planks);
        add("bed", 1, new String[]{"FFF", "PPP"}, 'F', "block:oak_leaves", 'P', planks);
        add("block:torch", 4, new String[]{"C", "S"}, 'C', "coal", 'S', stick);
        add("block:slab", 6, new String[]{"SSS"}, 'S', stone);
        add("block:stair", 4, new String[]{"S  ", "SS ", "SSS"}, 'S', stone);
        add("block:door", 3, new String[]{"PP", "PP", "PP"}, 'P', planks);
        add("block:glass", 1, new String[]{"S", "C"}, 'S', "block:sand", 'C', "coal");
        add("golden_apple", 1, new String[]{"GGG", "GAG", "GGG"}, 'G', "gold_ingot", 'A', "apple");
        add("bread", 1, new String[]{"PPP"}, 'P', "block:pumpkin");
        String[] tiers = {"wooden", "stone", "iron", "golden", "diamond"};
        String[] mats = {planks, stone, "iron_ingot", "gold_ingot", "diamond"};
        for (int t = 0; t < tiers.length; t++) {
            String m = mats[t];
            add(tiers[t] + "_sword", 1, new String[]{"M", "M", "S"}, 'M', m, 'S', stick);
            add(tiers[t] + "_pickaxe", 1, new String[]{"MMM", " S ", " S "}, 'M', m, 'S', stick);
            add(tiers[t] + "_shovel", 1, new String[]{"M", "S", "S"}, 'M', m, 'S', stick);
            add(tiers[t] + "_axe", 1, new String[]{"MM", "MS", " S"}, 'M', m, 'S', stick);
        }
        String[] armorTiers = {"leather", "iron", "golden", "diamond"};
        String[] armorMats = {"block:oak_leaves", "iron_ingot", "gold_ingot", "diamond"};
        for (int t = 0; t < armorTiers.length; t++) {
            String m = armorMats[t];
            add(armorTiers[t] + "_helmet", 1, new String[]{"MMM", "M M"}, 'M', m);
            add(armorTiers[t] + "_chestplate", 1, new String[]{"M M", "MMM", "MMM"}, 'M', m);
            add(armorTiers[t] + "_leggings", 1, new String[]{"MMM", "M M", "M M"}, 'M', m);
            add(armorTiers[t] + "_boots", 1, new String[]{"M M", "M M"}, 'M', m);
        }
    }
}
