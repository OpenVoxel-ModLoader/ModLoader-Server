package com.happyuky7.openvoxelmoding.server.api;

import net.openvoxel.server.plugin.Player;

import java.util.List;

/**
 * Tab completion for a command (ModLoader clients press Tab while typing).
 * {@code args} are the arguments typed so far; the last one is the partial word being completed
 * (empty right after a space). Return candidates for that last word; the result is filtered by the
 * typed prefix (case-insensitive) and sorted, so returning every option is fine.
 */
@FunctionalInterface
public interface Completer {
    List<String> complete(Player sender, String[] args);
}
