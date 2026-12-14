package com.happyuky7.openvoxelmoding.server.api;

import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.event.player.PlayerEvent;

/**
 * Posted when a player's ModLoader client introduces itself (a moment after {@code PlayerJoinEvent}).
 * From here on {@link ModLoader#hasModLoaderClient(Player)} is true and titles, the sidebar and Tab
 * completion reach this player. Listen to it like any native event ({@code @EventHandler}).
 */
public class ModdedClientJoinEvent extends PlayerEvent {
    private final String clientVersion;

    public ModdedClientJoinEvent(Player player, String clientVersion) {
        super(player);
        this.clientVersion = clientVersion;
    }

    /** ModLoader version of the client, e.g. {@code 1.2.0-pre1}. */
    public String getClientVersion() { return clientVersion; }
}
