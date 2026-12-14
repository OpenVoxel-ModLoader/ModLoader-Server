package com.happyuky7.openvoxelmoding.server.block;

import com.happyuky7.openvoxelmoding.server.config.PropertiesFile;
import com.happyuky7.openvoxelmoding.server.net.ClientChannel;
import net.openvoxel.server.plugin.Location;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.Plugin;
import net.openvoxel.server.plugin.VoxelServer;
import net.openvoxel.server.plugin.event.EventHandler;
import net.openvoxel.server.plugin.event.EventPriority;
import net.openvoxel.server.plugin.event.Listener;
import net.openvoxel.server.plugin.event.block.BlockBreakEvent;
import net.openvoxel.server.plugin.event.block.BlockPlaceEvent;
import net.openvoxel.server.plugin.event.player.PlayerRespawnEvent;

/**
 * Right-click on ModLoader tile blocks, server side. The game only reports right clicks that place a block,
 * so the ModLoader client sends {@code /mlinteract <x> <y> <z>} when the player right-clicks a block:
 * <ul>
 *   <li>chest: opens the native container window (contents saved with the world);</li>
 *   <li>crafting table: answers {@code ML:openui crafting3 <x> <y> <z>} (the client opens its 3x3 grid and crafts with {@code /mlcraft});</li>
 *   <li>bed: sets the player's respawn point (kept in {@code plugins/ModLoader/beds.properties}).</li>
 * </ul>
 * Chests get their block entity when placed and drop their contents when broken.
 */
public final class BlockInteractions implements Listener {
    private static final double REACH = 8.0;
    private final Plugin plugin;
    private final ClientChannel channel;
    private final PropertiesFile beds = new PropertiesFile("beds.properties");

    public BlockInteractions(Plugin plugin, ClientChannel channel) {
        this.plugin = plugin;
        this.channel = channel;
        beds.load();
    }

    /** {@code /mlinteract <x> <y> <z>}. @return true if the block was a ModLoader tile */
    public boolean interact(Player p, int x, int y, int z) {
        if (p.getEntity() == null || p.getEntity().dead || !inReach(p, x, y, z)) return false;
        int code = ModBlocks.codeAt(x, y, z);
        if (code == ModBlocks.CHEST) {
            if (!Containers.open(p, x, y, z)) p.sendMessage("&cThis chest cannot be opened.");
            return true;
        }
        if (code == ModBlocks.CRAFTING_TABLE) {
            channel.send(p, "openui crafting3 " + x + " " + y + " " + z);
            return true;
        }
        if (code == ModBlocks.BED) {
            beds.set(p.getUuid(), x + "," + y + "," + z);
            beds.save();
            p.sendMessage("&aRespawn point set.");
            return true;
        }
        return false;
    }

    static boolean inReach(Player p, int x, int y, int z) {
        double dx = p.getX() - (x + 0.5), dy = p.getY() + 1.6 - (y + 0.5), dz = p.getZ() - (z + 0.5);
        return dx * dx + dy * dy + dz * dz <= REACH * REACH;
    }

    /** New chests get their container right away (so the native open-container packet works too). */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        if (ModBlocks.codeIn(e.getNewState()) != ModBlocks.CHEST) return;
        int x = e.getX(), y = e.getY(), z = e.getZ();
        VoxelServer.getScheduler().runLater(plugin, () -> Containers.chestAt(x, y, z, true), 1L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        int code = ModBlocks.codeIn(e.getPreviousState());
        if (code == ModBlocks.CHEST) Containers.dropContents(e.getX(), e.getY(), e.getZ());
    }

    /** Respawn at the player's bed while it is still there (after the world spawn set by the core). */
    @EventHandler(priority = EventPriority.HIGH)
    public void onRespawn(PlayerRespawnEvent e) {
        String at = beds.get(e.getPlayer().getUuid());
        if (at == null) return;
        String[] c = at.split(",");
        try {
            int x = Integer.parseInt(c[0]), y = Integer.parseInt(c[1]), z = Integer.parseInt(c[2]);
            if (ModBlocks.codeAt(x, y, z) != ModBlocks.BED) {
                beds.remove(e.getPlayer().getUuid());
                beds.save();
                e.getPlayer().sendMessage("&7Your bed is missing; respawning at the world spawn.");
                return;
            }
            e.setRespawnLocation(new Location(x + 0.5, y + 1.0, z + 0.5, 0f, 0f));
        } catch (RuntimeException ignored) { }
    }
}
