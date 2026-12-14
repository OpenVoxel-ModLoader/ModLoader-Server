package com.happyuky7.openvoxelmoding.server.block;

import net.openvoxel.server.plugin.VoxelServer;

/**
 * ModLoader block codes, identical to the client's {@code BlockRegistry}: a ModLoader block is stored as an
 * engine base block whose state carries a 24-bit code (FNV-1a of the namespaced id) in bits 32..55 and the
 * facing in bits 56..57.
 */
public final class ModBlocks {
    private ModBlocks() {}

    public static final int CODE_SHIFT = 32, FACING_SHIFT = 56;
    static final long CODE_MASK = 0xFFFFFFL;

    public static final int CHEST = codeOf("modloader:chest");
    public static final int CRAFTING_TABLE = codeOf("modloader:crafting_table");
    public static final int BED = codeOf("modloader:bed");

    /** Same hash as the client: FNV-1a folded to 24 bits, never 0. */
    public static int codeOf(String id) {
        int h = 0x811C9DC5;
        for (int i = 0; i < id.length(); i++) { h ^= id.charAt(i); h *= 0x01000193; }
        int c = (h ^ (h >>> 24)) & 0xFFFFFF;
        return c == 0 ? 1 : c;
    }

    public static int codeIn(long state) { return (int) ((state >>> CODE_SHIFT) & CODE_MASK); }

    /** ModLoader block code at a position (0 = plain engine block). */
    public static int codeAt(int x, int y, int z) {
        try { return codeIn(VoxelServer.getBlock(x, y, z)); } catch (RuntimeException e) { return 0; }
    }

    /** True if a block with {@code code} is within {@code radius} blocks (cube) of the point. */
    public static boolean near(int code, double x, double y, double z, int radius) {
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        for (int dy = -radius; dy <= radius; dy++)
            for (int dx = -radius; dx <= radius; dx++)
                for (int dz = -radius; dz <= radius; dz++)
                    if (codeAt(bx + dx, by + dy, bz + dz) == code) return true;
        return false;
    }
}
