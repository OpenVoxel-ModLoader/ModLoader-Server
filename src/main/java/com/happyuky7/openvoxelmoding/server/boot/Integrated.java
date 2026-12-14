package com.happyuky7.openvoxelmoding.server.boot;

import com.happyuky7.openvoxelmoding.server.block.Containers;

import java.io.File;

/**
 * Hook for the integrated (singleplayer) server, called by the ModLoader client.
 *
 * <p>Like on the dedicated server, this jar must be on the game's class path (not inside the plugins
 * folder, whose jars need a root {@code plugin.yml}): the client agent adds it with
 * {@code Instrumentation.appendToSystemClassLoaderSearch(jar)}, then, before
 * {@code PluginManager.loadAll(pluginsDir, api)}, calls {@link #prepare(File)} (by reflection). That writes
 * {@code <pluginsDir>/ModLoader-core.jar} (descriptor only) so the core loads as plugin "ModLoader", and
 * registers the chest block entity type before the world's chunks load.
 */
public final class Integrated {
    private Integrated() {}

    public static void prepare(File pluginsDir) throws Exception {
        CorePlugin.install(pluginsDir);
        Containers.registerTypes();
    }
}
