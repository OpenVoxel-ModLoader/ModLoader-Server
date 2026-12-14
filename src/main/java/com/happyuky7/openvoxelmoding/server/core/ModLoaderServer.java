package com.happyuky7.openvoxelmoding.server.core;

import com.happyuky7.openvoxelmoding.server.command.AdminCommands;
import com.happyuky7.openvoxelmoding.server.command.ChatCommands;
import com.happyuky7.openvoxelmoding.server.command.DebugCommands;
import com.happyuky7.openvoxelmoding.server.command.ItemCommands;
import com.happyuky7.openvoxelmoding.server.command.PlayerCommands;
import com.happyuky7.openvoxelmoding.server.command.WorldCommands;
import com.happyuky7.openvoxelmoding.server.item.ItemBehaviors;
import com.happyuky7.openvoxelmoding.server.item.ModLoaderItems;
import com.happyuky7.openvoxelmoding.server.listener.CommandGate;
import com.happyuky7.openvoxelmoding.server.listener.PlayerListener;
import com.happyuky7.openvoxelmoding.server.listener.WorldListener;
import com.happyuky7.openvoxelmoding.server.world.WorldFeatures;
import net.openvoxel.server.plugin.CommandManager;
import net.openvoxel.server.plugin.Plugin;
import net.openvoxel.server.plugin.PluginManager;
import net.openvoxel.server.plugin.VoxelServer;

/** Plugin entry point: loads the configuration, registers items, listeners and commands, starts the tab list and the console. */
public final class ModLoaderServer extends Plugin {
    private static volatile ServerContext context;

    /** The running core, or null when the plugin is not enabled (used by the public API). */
    public static ServerContext context() { return context; }

    @Override public void onEnable() {
        ServerContext ctx = new ServerContext(this);
        ctx.reload();

        if (ctx.settings.modloaderItems()) {
            int added = ModLoaderItems.registerAll(this);
            if (added > 0) getLogger().info(added + " ModLoader items registered as native items (synced to every client)");
        }

        PluginManager plugins = VoxelServer.getPluginManager();
        plugins.registerEvents(new CommandGate(), this);
        plugins.registerEvents(new ItemBehaviors(), this);
        plugins.registerEvents(new PlayerListener(ctx), this);
        plugins.registerEvents(new WorldListener(new WorldFeatures(ctx.config.asMap())), this);

        context = ctx;
        CommandManager commands = VoxelServer.getCommandManager();
        new ChatCommands(ctx).register(commands);
        new AdminCommands(ctx).register();
        new PlayerCommands(ctx).register(commands);
        new ItemCommands(ctx).register();
        new WorldCommands(ctx).register();
        new DebugCommands(ctx).register(commands);

        ctx.tabList.start();
        ServerConsole.start();
    }

    @Override public void onDisable() { context = null; }
}
