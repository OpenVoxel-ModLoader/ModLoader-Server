package com.happyuky7.openvoxelmoding.server.command;

import com.happyuky7.openvoxelmoding.server.api.Completions;
import com.happyuky7.openvoxelmoding.server.api.ModLoader;
import com.happyuky7.openvoxelmoding.server.core.ServerContext;
import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import com.happyuky7.openvoxelmoding.server.world.Warps;
import net.openvoxel.server.plugin.Location;
import net.openvoxel.server.plugin.Player;

import java.util.Locale;

/**
 * Spawn, warps and whitelist: /spawn /setspawn /warp /setwarp /delwarp /warps /whitelist.
 * Spawn and warps are planned to move to a separate plugin (like EssentialsX in Minecraft).
 */
public final class WorldCommands {
    private final ServerContext ctx;

    public WorldCommands(ServerContext ctx) { this.ctx = ctx; }

    public void register() {
        ModLoader.command(ctx.plugin, "spawn").description("teleport to the world spawn").playerOnly().executor((p, a) -> {
            Location l = ctx.warps.spawn();
            if (l == null) { p.sendMessage("&cNo spawn set (/setspawn)."); return; }
            p.setLocation(l);
            p.sendMessage("&aTeleported to spawn.");
        }).register();
        ModLoader.command(ctx.plugin, "setspawn").description("set the world spawn here").playerOnly().executor((p, a) -> {
            ctx.warps.setSpawn(p.getLocation());
            p.sendMessage("&aWorld spawn set.");
        }).register();
        ModLoader.command(ctx.plugin, "warp").usage("<name>").description("teleport to a warp")
                .arg(0, Completions.of(ctx.warps::names)).executor(this::warp).register();
        ModLoader.command(ctx.plugin, "setwarp").usage("<name>").description("create a warp here").playerOnly().minArgs(1)
                .executor(this::setwarp).register();
        ModLoader.command(ctx.plugin, "delwarp").usage("<name>").description("delete a warp").minArgs(1)
                .arg(0, Completions.of(ctx.warps::names))
                .executor((p, a) -> p.sendMessage(ctx.warps.delete(a[0]) ? "&aWarp deleted." : "&cNo such warp.")).register();
        ModLoader.command(ctx.plugin, "warps").description("list warps")
                .executor((p, a) -> p.sendMessage("&eWarps: &f" + String.join(", ", ctx.warps.names()))).register();
        ModLoader.command(ctx.plugin, "whitelist").usage("<add|remove|list> [player]").description("manage the whitelist")
                .arg(0, Completions.of("add", "remove", "list", "on", "off"))
                .arg(1, (sender, args) -> args[0].equalsIgnoreCase("remove") ? new java.util.ArrayList<>(ctx.whitelist.names()) : Completions.players().complete(sender, args))
                .executor(this::whitelist).register();
    }

    private void warp(Player p, String[] a) {
        if (a.length == 0) { p.sendMessage("&eWarps: &f" + String.join(", ", ctx.warps.names())); return; }
        Location l = ctx.warps.get(a[0]);
        if (l == null) { p.sendMessage("&cNo such warp: " + a[0]); return; }
        if (Permissions.isConsole(p)) return;
        String name = a[0].toLowerCase(Locale.ROOT);
        if (!Permissions.has(p, "openvoxel.warp." + name) && !Permissions.has(p, "openvoxel.warp.*") && !Permissions.has(p, "openvoxel.command.warp")) { p.sendMessage("&cYou can't use that warp."); return; }
        p.setLocation(l);
        p.sendMessage("&aWarped to " + a[0] + ".");
    }

    private void setwarp(Player p, String[] a) {
        String name = a[0].toLowerCase(Locale.ROOT);
        if (!Warps.validName(name)) { p.sendMessage("&cWarp names: a-z, 0-9, _ and -"); return; }
        ctx.warps.set(name, p.getLocation());
        p.sendMessage("&aWarp " + name + " set.");
    }

    private void whitelist(Player p, String[] a) {
        String sub = a.length > 0 ? a[0].toLowerCase(Locale.ROOT) : "list";
        switch (sub) {
            case "add": if (a.length > 1) { ctx.whitelist.add(a[1]); p.sendMessage("&aAdded " + a[1] + " to the whitelist."); } break;
            case "remove": if (a.length > 1) { ctx.whitelist.remove(a[1]); p.sendMessage("&aRemoved " + a[1] + " from the whitelist."); } break;
            case "on": case "off": p.sendMessage("&eSet gameplay.whitelist: " + sub.equals("on") + " in server.properties.yml and run /perms reload."); break;
            default: p.sendMessage("&eWhitelist (" + (ctx.settings.whitelist() ? "on" : "off") + "): &f" + String.join(", ", ctx.whitelist.names()));
        }
    }
}
