package com.happyuky7.openvoxelmoding.server.command;

import com.happyuky7.openvoxelmoding.server.api.Completions;
import com.happyuky7.openvoxelmoding.server.api.ModLoader;
import com.happyuky7.openvoxelmoding.server.core.BuildInfo;
import com.happyuky7.openvoxelmoding.server.core.ServerContext;
import com.happyuky7.openvoxelmoding.server.net.ClientChannel;
import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import net.openvoxel.engine.EngineVersion;
import net.openvoxel.server.api.CommandManager;
import net.openvoxel.server.api.PluginManager;
import net.openvoxel.server.api.Player;
import net.openvoxel.server.api.VoxelServer;

import java.util.Arrays;
import java.util.StringJoiner;

/** Information and messaging: /help /version /players /list /msg /tell. */
public final class ChatCommands {
    private final ServerContext ctx;

    public ChatCommands(ServerContext ctx) { this.ctx = ctx; }

    public void register(CommandManager c) {
        c.register("help", "Lists available commands", (p, a) -> {
            p.sendMessage("&e--- OpenVoxel Server Commands ---");
            for (String command : c.describeAll()) {
                String name = command.substring(1).split(" ", 2)[0];
                if (ClientChannel.isHidden(name) || !Permissions.has(p, Permissions.nodeFor(name))) continue;
                p.sendMessage("&a" + command.replaceFirst(" - ", " &7- "));
            }
        }, ctx.plugin);
        c.register("version", "Shows server and mod versions", (p, a) -> {
            p.sendMessage("&eOpenVoxel " + EngineVersion.get() + " &7| &eModLoader server " + ctx.version() + " &7(plugin API " + PluginManager.API_VERSION + ")");
            if (!EngineVersion.get().equals(BuildInfo.GAME_VERSION)) p.sendMessage("&7ModLoader was built for game " + BuildInfo.GAME_VERSION + ".");
            if (!Permissions.isConsole(p)) p.sendMessage("&7Your client: " + (ctx.channel.isModded(p) ? "ModLoader " + ctx.channel.version(p) : "vanilla"));
        }, ctx.plugin);
        c.register("players", "Lists online players", (p, a) -> {
            StringJoiner names = new StringJoiner(", ");
            for (Player online : VoxelServer.getOnlinePlayers()) names.add(online.getName());
            int max = ctx.settings.maxPlayers();
            p.sendMessage("Online (" + VoxelServer.getOnlinePlayers().size() + (max > 0 ? "/" + max : "") + "): " + names);
        }, ctx.plugin);
        c.register("list", "Alias of /players", (p, a) -> com.happyuky7.openvoxelmoding.server.core.ConsolePlayer.dispatch(p, "/players"), ctx.plugin);
        ModLoader.command(ctx.plugin, "msg").usage("<player> <message>").description("private message").aliases("tell", "w")
                .minArgs(2).arg(0, Completions.players()).executor(this::msg).register();
        Permissions.registerCommand("list", "openvoxel.command.list");
    }

    private void msg(Player p, String[] a) {
        Player t = VoxelServer.getPlayer(a[0]);
        if (t == null) { p.sendMessage("&cPlayer not online: " + a[0]); return; }
        String text = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
        p.sendMessage("&7[me -> " + t.getName() + "] &f" + text);
        t.sendMessage("&7[" + p.getName() + " -> me] &f" + text);
    }
}
