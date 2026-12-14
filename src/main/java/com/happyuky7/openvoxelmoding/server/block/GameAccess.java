package com.happyuky7.openvoxelmoding.server.block;

import net.openvoxel.engine.entity.Entity;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.world.Chunk;
import net.openvoxel.engine.world.World;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.VoxelServer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * Reflective access to the parts of the running {@code GameServer} that the plugin API does not expose
 * (the world, a player's connection, opening a container window, spawning item drops). Works for the
 * dedicated server and the integrated (singleplayer) one. Every method fails soft (returns null/false).
 */
public final class GameAccess {
    private GameAccess() {}

    /** The {@code GameServer} behind {@link VoxelServer} ({@code GameServer$1.this$0}). */
    static Object server() {
        try {
            Object api = VoxelServer.getServer();
            if (api == null) return null;
            Field outer = api.getClass().getDeclaredField("this$0");
            outer.setAccessible(true);
            return outer.get(api);
        } catch (Exception e) { return null; }
    }

    /** World folder of the running server (singleplayer: {@code saves/<world>}), or null. */
    public static java.io.File saveDir() {
        try {
            Object gs = server();
            if (gs == null) return null;
            Field f = gs.getClass().getDeclaredField("saveDir");
            f.setAccessible(true);
            return (java.io.File) f.get(gs);
        } catch (Exception e) { return null; }
    }

    static World world() {
        try {
            Object gs = server();
            if (gs == null) return null;
            Field f = gs.getClass().getDeclaredField("world");
            f.setAccessible(true);
            return (World) f.get(gs);
        } catch (Exception e) { return null; }
    }

    static Chunk chunkAt(int x, int z) {
        World w = world();
        return w == null ? null : w.getChunkIfLoaded(Math.floorDiv(x, 16), Math.floorDiv(z, 16));
    }

    /** The player's {@code GameServer$ClientConn}. */
    static Object connection(Player p) {
        try {
            Object gs = server();
            Entity body = p.getEntity();
            if (gs == null || body == null) return null;
            Method m = gs.getClass().getDeclaredMethod("findConn", Entity.class);
            m.setAccessible(true);
            return m.invoke(gs, body);
        } catch (Exception e) { return null; }
    }

    /** Native container window for the block entity at x,y,z (the game checks reach and posts ContainerOpenEvent). */
    static boolean openContainerWindow(Player p, int x, int y, int z) {
        try {
            Object conn = connection(p);
            if (conn == null) return false;
            Method m = conn.getClass().getDeclaredMethod("openContainerWindow", int.class, int.class, int.class);
            m.setAccessible(true);
            m.invoke(conn, x, y, z);
            return true;
        } catch (Exception e) { System.err.println("[ModLoader] cannot open container: " + e); return false; }
    }

    /** Item drop entity at a point, synced to clients like any native drop. */
    static boolean drop(ItemStack stack, double x, double y, double z) {
        try {
            Object gs = server();
            if (gs == null || stack == null) return false;
            Method m = gs.getClass().getDeclaredMethod("spawnDrop", ItemStack.class, double.class, double.class, double.class, double.class, double.class, double.class);
            m.setAccessible(true);
            double vx = (Math.random() - 0.5) * 0.2, vz = (Math.random() - 0.5) * 0.2;
            m.invoke(gs, stack, x, y, z, vx, 0.2, vz);
            return true;
        } catch (Exception e) { System.err.println("[ModLoader] cannot drop item: " + e); return false; }
    }
}
