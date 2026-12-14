package com.happyuky7.openvoxelmoding.server.block;

import com.happyuky7.openvoxelmoding.server.api.ModItems;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.item.Material;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.VoxelServer;
import net.openvoxel.server.plugin.event.EventHandler;
import net.openvoxel.server.plugin.event.EventPriority;
import net.openvoxel.server.plugin.event.Listener;
import net.openvoxel.server.plugin.event.block.BlockBreakEvent;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Block loot. The game (0.0.8-Debug) breaks blocks without dropping anything, so the server drops them like
 * Minecraft, with the rules the ModLoader client used before 1.2.0: grass gives dirt, ores give their material,
 * stone and ores need a pickaxe, leaves sometimes give an apple, glass and tall grass give nothing.
 * Nothing drops in creative. ModLoader tile blocks (chest, crafting table, bed) are handled by
 * {@link BlockInteractions}.
 */
public final class BlockDrops implements Listener {
    private static final Random RANDOM = new Random();
    /** block name → tool needed for a drop ("pickaxe"), absent = drops by hand. */
    private static final Map<String, String> NEEDS_TOOL = new HashMap<>();
    /** block name → "material*count" ("" = no drop); absent = the block itself. */
    private static final Map<String, String> LOOT = new HashMap<>();

    static {
        for (String b : new String[]{"stone", "slab", "stair", "coal_ore", "copper_ore", "iron_ore", "gold_ore",
                "redstone_ore", "lapis_ore", "diamond_ore", "emerald_ore"}) NEEDS_TOOL.put(b, "pickaxe");
        LOOT.put("grass", "block:dirt*1");
        LOOT.put("snowy_grass", "block:dirt*1");
        LOOT.put("door_upper", "block:door*1");
        LOOT.put("glass", "");
        LOOT.put("tallgrass", "");
        LOOT.put("bedrock", "");
        LOOT.put("water", "");
        LOOT.put("lava", "");
        LOOT.put("coal_ore", "coal*1");
        LOOT.put("copper_ore", "copper_ingot*1");
        LOOT.put("iron_ore", "iron_ingot*1");
        LOOT.put("gold_ore", "gold_ingot*1");
        LOOT.put("diamond_ore", "diamond*1");
        LOOT.put("emerald_ore", "emerald*1");
        LOOT.put("redstone_ore", "redstone*4");
        LOOT.put("lapis_ore", "lapis*4");
    }

    private final Predicate<Player> creative;

    public BlockDrops(Predicate<Player> creative) { this.creative = creative; }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (p == null || creative.test(p)) return;
        long state = e.getPreviousState();
        if (ModBlocks.codeIn(state) != 0) return;                       // tile blocks drop their own item
        String block;
        try { block = VoxelServer.blockName(state); } catch (RuntimeException ex) { return; }
        if (block == null) return;
        block = block.toLowerCase(Locale.ROOT);
        int colon = block.indexOf(':');
        if (colon >= 0) block = block.substring(colon + 1);
        if (block.equals("air")) return;
        String tool = NEEDS_TOOL.get(block);
        if (tool != null && !holds(p, tool)) return;
        ItemStack drop = dropFor(block);
        if (drop != null) GameAccess.drop(drop, e.getX() + 0.5, e.getY() + 0.3, e.getZ() + 0.5);
    }

    static boolean holds(Player p, String kind) {
        ItemStack hand = p.getMainHand();
        return hand != null && hand.material() != null && kind.equals(ModItems.tagString(hand.material(), ModItems.TAG_KIND));
    }

    static ItemStack dropFor(String block) {
        if (block.equals("oak_leaves")) {
            if (RANDOM.nextFloat() >= 0.08f) return null;
            return stack("apple", 1);
        }
        String loot = LOOT.get(block);
        if (loot == null) return stack("block:" + block, 1);
        if (loot.isEmpty()) return null;
        int star = loot.lastIndexOf('*');
        return stack(loot.substring(0, star), Integer.parseInt(loot.substring(star + 1)));
    }

    /** Drops an item entity, synced to clients like any native drop. */
    public static void drop(ItemStack stack, double x, double y, double z) { GameAccess.drop(stack, x, y, z); }

    static ItemStack stack(String material, int count) {
        Material m = Material.byName(material);
        return m == null ? null : new ItemStack(m, count);
    }
}
