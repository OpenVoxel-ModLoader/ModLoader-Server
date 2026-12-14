package com.happyuky7.openvoxelmoding.server.command;

import com.happyuky7.openvoxelmoding.server.api.Completions;
import com.happyuky7.openvoxelmoding.server.api.ModLoader;
import com.happyuky7.openvoxelmoding.server.boot.DedicatedServer;
import com.happyuky7.openvoxelmoding.server.core.ServerContext;
import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.VoxelServer;

import java.util.Arrays;
import java.util.Locale;

/** Operators and server control: /op /deop /ops /perms /kick /say /heal /save /stop. */
public final class AdminCommands {
    private final ServerContext ctx;

    public AdminCommands(ServerContext ctx) { this.ctx = ctx; }

    public void register() {
        ModLoader.command(ctx.plugin, "op").usage("<player>").description("give operator").minArgs(1)
                .arg(0, Completions.players()).executor((p, a) -> op(p, a, true)).register();
        ModLoader.command(ctx.plugin, "deop").usage("<player>").description("remove operator").minArgs(1)
                .arg(0, Completions.of(Permissions::ops)).executor((p, a) -> op(p, a, false)).register();
        ModLoader.command(ctx.plugin, "ops").description("list operators")
                .executor((p, a) -> p.sendMessage("&eOperators (" + Permissions.ops().size() + "): &f" + String.join(", ", Permissions.ops()))).register();
        ModLoader.command(ctx.plugin, "perms").usage("<check|reload>").description("permission tools")
                .arg(0, Completions.of("check", "reload")).arg(1, Completions.players()).executor(this::perms).register();
        ModLoader.command(ctx.plugin, "kick").usage("<player> [reason]").description("kick a player").minArgs(1)
                .arg(0, Completions.players()).executor(this::kick).register();
        ModLoader.command(ctx.plugin, "say").usage("<message>").description("broadcast a message").minArgs(1)
                .executor((p, a) -> VoxelServer.broadcast("&d[" + p.getName() + "] &f" + String.join(" ", a))).register();
        ModLoader.command(ctx.plugin, "heal").usage("[player]").description("restore health").arg(0, Completions.players())
                .executor(this::heal).register();
        ModLoader.command(ctx.plugin, "save").description("save the world now").aliases("save-all")
                .executor((p, a) -> p.sendMessage(DedicatedServer.save() ? "&aWorld saved." : "&cSaving is only available on the ModLoader dedicated server.")).register();
        ModLoader.command(ctx.plugin, "stop").description("stop the server (saves the world)").executor((p, a) -> {
            VoxelServer.broadcast("&cServer is stopping.");
            System.out.println("[console] stopping server");
            if (DedicatedServer.isRunning()) DedicatedServer.requestStop();
            else new Thread(() -> { try { Thread.sleep(300); } catch (InterruptedException ignored) { } System.exit(0); }, "stop").start();
        }).register();
    }

    private void op(Player sender, String[] a, boolean give) {
        Player target = VoxelServer.getPlayer(a[0]);
        String name = target != null ? target.getName() : a[0];
        if (give) {
            Permissions.op(name, target != null ? target.getUuid() : "");
            sender.sendMessage("&aMade " + name + " a server operator.");
            if (target != null && target != sender) target.sendMessage("&eYou are now a server operator.");
        } else {
            sender.sendMessage(Permissions.deop(name) ? "&aRemoved operator: " + name : "&c" + name + " is not an operator.");
            if (target != null && target != sender) target.sendMessage("&eYou are no longer a server operator.");
        }
        if (target != null) ctx.channel.refreshCommands(target);
    }

    private void perms(Player p, String[] a) {
        String sub = a.length > 0 ? a[0].toLowerCase(Locale.ROOT) : "";
        if (sub.equals("reload")) {
            ctx.reload();
            ctx.tabList.start();
            for (Player online : VoxelServer.getOnlinePlayers()) ctx.channel.refreshCommands(online);
            p.sendMessage("&aReloaded permissions, tablist and server settings.");
            return;
        }
        if (sub.equals("check") && a.length >= 3) {
            Player t = VoxelServer.getPlayer(a[1]);
            if (t == null) { p.sendMessage("&cPlayer not online: " + a[1]); return; }
            p.sendMessage("&e" + t.getName() + " &7" + a[2] + " = " + (Permissions.has(t, a[2]) ? "&atrue" : "&cfalse") + " &8(provider: " + Permissions.providerName() + ", op: " + Permissions.isOp(t) + ")");
            return;
        }
        p.sendMessage("&eProvider: &f" + Permissions.providerName() + "&e. Usage: /perms check <player> <node> | /perms reload");
    }

    private void kick(Player p, String[] a) {
        Player target = VoxelServer.getPlayer(a[0]);
        if (target == null) { p.sendMessage("No such player: " + a[0]); return; }
        VoxelServer.kickPlayer(target, a.length > 1 ? String.join(" ", Arrays.copyOfRange(a, 1, a.length)) : "Kicked by " + p.getName());
    }

    private void heal(Player p, String[] a) {
        Player target = p;
        if (a.length > 0) {
            if (!Permissions.has(p, "openvoxel.command.heal.others")) { p.sendMessage("&cYou can't heal other players &8(openvoxel.command.heal.others)"); return; }
            target = VoxelServer.getPlayer(a[0]);
            if (target == null) { p.sendMessage("&cPlayer not online: " + a[0]); return; }
        } else if (Permissions.isConsole(p)) { p.sendMessage("Usage from console: heal <player>"); return; }
        if (target.getEntity() == null) { p.sendMessage("&c" + target.getName() + " has not spawned yet."); return; }
        target.getEntity().health = target.getEntity().maxHealth;
        target.sendMessage("&aYou have been healed.");
        if (target != p) p.sendMessage("&aHealed " + target.getName() + ".");
    }
}
