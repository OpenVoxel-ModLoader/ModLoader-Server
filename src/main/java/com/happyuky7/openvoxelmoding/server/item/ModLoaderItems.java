package com.happyuky7.openvoxelmoding.server.item;

import com.happyuky7.openvoxelmoding.server.api.ModItems;
import net.openvoxel.engine.item.Material;
import net.openvoxel.server.plugin.Plugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The ModLoader item set (tools, swords, armor, food, materials, tiles) registered as native server items.
 * The game syncs the registry and the textures ({@code modloader/textures/items/*.png} in this jar, served
 * as {@code plugins/ModLoader/...}) to every client, so {@code /give iron_sword} works for vanilla
 * 0.0.8-Debug clients too. Item names match the ModLoader client's item ids.
 *
 * <p>Gameplay data travels in the material tags (read by the ModLoader client):
 * {@code modloader}, a group ({@code weapon}, {@code tool}, {@code armor}, {@code food}, {@code material}, {@code tile}),
 * {@code kind:<sword|pickaxe|shovel|axe|helmet|chestplate|leggings|boots|food|material|tile>}, {@code tier:<tier>}
 * and the stats: {@code damage:<n>} (swords), {@code speed:<n>} (tools), {@code durability:<uses>} (tools, swords),
 * {@code armor:<points>} + {@code slot:<head|chest|legs|feet>} (armor), {@code food:<points>} (food).
 * Built with {@link ModItems}, the same API other plugins use.
 */
public final class ModLoaderItems {
    private ModLoaderItems() {}

    /** name kind tier value — same table as the ModLoader client ({@code loader.item.Items}). */
    private static final String[] TABLE = {
            "wooden_sword SWORD wooden 4", "stone_sword SWORD stone 5", "iron_sword SWORD iron 6", "golden_sword SWORD golden 4", "diamond_sword SWORD diamond 7",
            "wooden_pickaxe PICKAXE wooden 2", "wooden_shovel SHOVEL wooden 2", "wooden_axe AXE wooden 2",
            "stone_pickaxe PICKAXE stone 4", "stone_shovel SHOVEL stone 4", "stone_axe AXE stone 4",
            "iron_pickaxe PICKAXE iron 6", "iron_shovel SHOVEL iron 6", "iron_axe AXE iron 6",
            "golden_pickaxe PICKAXE golden 12", "golden_shovel SHOVEL golden 12", "golden_axe AXE golden 12",
            "diamond_pickaxe PICKAXE diamond 8", "diamond_shovel SHOVEL diamond 8", "diamond_axe AXE diamond 8",
            "leather_helmet HELMET leather 1", "leather_chestplate CHESTPLATE leather 3", "leather_leggings LEGGINGS leather 2", "leather_boots BOOTS leather 1",
            "iron_helmet HELMET iron 2", "iron_chestplate CHESTPLATE iron 6", "iron_leggings LEGGINGS iron 5", "iron_boots BOOTS iron 2",
            "golden_helmet HELMET golden 2", "golden_chestplate CHESTPLATE golden 5", "golden_leggings LEGGINGS golden 3", "golden_boots BOOTS golden 1",
            "diamond_helmet HELMET diamond 3", "diamond_chestplate CHESTPLATE diamond 8", "diamond_leggings LEGGINGS diamond 6", "diamond_boots BOOTS diamond 3",
            "oak_planks TILE wood 0", "stick MATERIAL wood 0", "coal MATERIAL coal 0", "copper_ingot MATERIAL copper 0", "iron_ingot MATERIAL iron 0",
            "gold_ingot MATERIAL golden 0", "diamond MATERIAL diamond 0", "emerald MATERIAL emerald 0", "redstone MATERIAL redstone 0", "lapis MATERIAL lapis 0",
            "crafting_table TILE wood 0", "chest TILE wood 0", "bed TILE wool 0",
            "apple FOOD food 4", "golden_apple FOOD food 4", "bread FOOD food 5", "cooked_beef FOOD food 8", "porkchop FOOD food 3", "rotten_flesh FOOD food 2",
    };

    private static final List<String> REGISTERED = new ArrayList<>();

    /** Names registered by {@link #registerAll}. */
    public static List<String> names() { return Collections.unmodifiableList(REGISTERED); }

    /** Uses before breaking, like Minecraft (block breaks for tools, hits for swords). */
    static int durability(String tier) {
        switch (tier) { case "wooden": return 59; case "stone": return 131; case "iron": return 250; case "golden": return 32; case "diamond": return 1561; default: return 0; }
    }

    /** Registers every item not yet known to the server (safe to call again after a reload). */
    public static synchronized int registerAll(Plugin owner) {
        ModItems items = ModItems.of(owner);
        int added = 0;
        for (String row : TABLE) {
            String[] f = row.split(" ");
            String name = f[0], kind = f[1].toLowerCase(), tier = f[2];
            int value = Integer.parseInt(f[3]);
            if (Material.byName(name) != null) continue;               // native, or another plugin already has it
            try {
                ModItems.Builder b = items.item(name).texture("modloader/textures/items/" + name + ".png").tags("modloader", "tier:" + tier);
                switch (kind) {
                    case "sword": b.tags("kind:sword").weapon(value).durability(durability(tier)); break;
                    case "pickaxe": case "shovel": case "axe": b.tool(kind, tier, value).durability(durability(tier)); break;
                    case "helmet": b.tags("kind:helmet").armor("head", value); break;
                    case "chestplate": b.tags("kind:chestplate").armor("chest", value); break;
                    case "leggings": b.tags("kind:leggings").armor("legs", value); break;
                    case "boots": b.tags("kind:boots").armor("feet", value); break;
                    case "food": b.food(value); break;
                    case "tile": b.tags("tile", "kind:tile").placesBlock("modloader:" + name, name.equals("bed") ? "slab" : "oak_log"); break;
                    default: b.tags(kind, "kind:" + kind).maxStack(64);
                }
                b.register();
                REGISTERED.add(name);
                added++;
            } catch (RuntimeException error) {
                System.err.println("[ModLoader] item " + name + ": " + error.getMessage());
            }
        }
        return added;
    }
}
