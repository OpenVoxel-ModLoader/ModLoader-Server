package com.happyuky7.openvoxelmoding.server.block;

import net.openvoxel.engine.item.Inventory;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.world.Chunk;
import net.openvoxel.engine.world.blockentity.BlockEntity;
import net.openvoxel.engine.world.blockentity.BlockEntityType;
import net.openvoxel.engine.world.blockentity.ContainerBlockEntity;
import net.openvoxel.server.plugin.Player;

import java.util.Collections;

/**
 * ModLoader chests as native container block entities: the contents live in the chunk (saved with the
 * world by the game) and open in the game's own container screen with server-side slot clicks.
 *
 * <p>The chest block is an OAK_LOG with the chest code, so the type cannot be bound to a block type
 * (every log would become a chest); the block entity is added when the chest is placed or first opened.
 */
public final class Containers {
    private Containers() {}

    /** Block entity type name and fixed id (saved in chunks, so it must never change). */
    public static final String CHEST_TYPE = "modloader:chest";
    public static final int CHEST_TYPE_ID = 0x4D4C01;       // "ML" 01
    public static final int CHEST_SIZE = 27;

    /**
     * Registers the block entity type. Must run before chunks holding chests load (they would drop an unknown
     * type): the dedicated boot calls it before creating the server, the plugin again in onEnable.
     */
    public static synchronized void registerTypes() {
        if (BlockEntityType.byName(CHEST_TYPE) != null) return;
        try { BlockEntityType.registerContainer(CHEST_TYPE, CHEST_TYPE_ID, CHEST_SIZE, Collections.emptySet(), "Chest"); }
        catch (IllegalArgumentException taken) { System.err.println("[ModLoader] chest block entity: " + taken.getMessage()); }
    }

    /** The chest's container at x,y,z, created if the block is a ModLoader chest without one; null otherwise. */
    public static ContainerBlockEntity chestAt(int x, int y, int z, boolean create) {
        Chunk chunk = GameAccess.chunkAt(x, z);
        if (chunk == null) return null;
        BlockEntity be = chunk.getBlockEntity(Math.floorMod(x, 16), y, Math.floorMod(z, 16));
        if (be instanceof ContainerBlockEntity) return (ContainerBlockEntity) be;
        if (!create || ModBlocks.codeAt(x, y, z) != ModBlocks.CHEST) return null;
        registerTypes();
        BlockEntityType type = BlockEntityType.byName(CHEST_TYPE);
        if (type == null) return null;
        BlockEntity made = type.create(x, y, z);
        if (!(made instanceof ContainerBlockEntity)) return null;
        ((ContainerBlockEntity) made).setCustomName("Chest");
        chunk.putBlockEntity(made);
        return (ContainerBlockEntity) made;
    }

    /** Opens the chest at x,y,z in the player's native container screen. */
    public static boolean open(Player p, int x, int y, int z) {
        return chestAt(x, y, z, true) != null && GameAccess.openContainerWindow(p, x, y, z);
    }

    /** Drops the contents of the chest at x,y,z (call when it is broken, before the block changes). */
    public static void dropContents(int x, int y, int z) {
        ContainerBlockEntity chest = chestAt(x, y, z, false);
        if (chest == null) return;
        Inventory inv = chest.inventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.get(i);
            if (s == null) continue;
            inv.setSilently(i, null);
            GameAccess.drop(s, x + 0.5, y + 0.5, z + 0.5);
        }
    }
}
