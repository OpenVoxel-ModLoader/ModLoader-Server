package com.happyuky7.openvoxelmoding.server.command;

import com.happyuky7.openvoxelmoding.server.api.Completions;
import com.happyuky7.openvoxelmoding.server.api.ModLoader;
import com.happyuky7.openvoxelmoding.server.api.ModdedClientJoinEvent;
import com.happyuky7.openvoxelmoding.server.block.BlockInteractions;
import com.happyuky7.openvoxelmoding.server.core.ServerContext;
import com.happyuky7.openvoxelmoding.server.crafting.Crafting;
import com.happyuky7.openvoxelmoding.server.item.ItemBehaviors;
import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import com.happyuky7.openvoxelmoding.server.player.GameModes;
import net.openvoxel.server.api.CommandManager;
import net.openvoxel.server.api.Player;
import net.openvoxel.server.api.VoxelServer;

import java.util.Arrays;
import java.util.List;

/**
 * Commands for ModLoader clients: /gamemode (/gm) and the hidden channel commands /mlhello,
 * /mlcomplete, /mluse (right click in the air with the held item, e.g. eating), /mlinteract (right click on a
 * chest, crafting table or bed) and /mlcraft (crafting) (see {@link com.happyuky7.openvoxelmoding.server.net.ClientChannel}).
 */
public final class PlayerCommands {
    private final ServerContext ctx;

    private final BlockInteractions blocks;

    public PlayerCommands(ServerContext ctx, BlockInteractions blocks) { this.ctx = ctx; this.blocks = blocks; }

    public void register(CommandManager c) {
        ModLoader.command(ctx.plugin, "gamemode").usage("<creative|survival> [player]").description("change game mode (ModLoader clients)")
                .aliases("gm").minArgs(1)
                .arg(0, Completions.of("survival", "creative")).arg(1, Completions.players())
                .executor(this::gamemode).register();
        c.register("mlhello", "", (p, a) -> hello(p, a.length > 0 ? a[0] : "?", a.length > 1 ? Arrays.copyOfRange(a, 1, a.length) : new String[0]), ctx.plugin);
        c.register("mlinv", "", (p, a) -> { if (!Permissions.isConsole(p)) InventoryCommands.run(p, a); }, ctx.plugin);
        c.register("mlknown", "", (p, a) -> { if (!Permissions.isConsole(p)) ctx.discovery.update(p, true); }, ctx.plugin);
        c.register("mlcomplete", "", this::complete, ctx.plugin);
        c.register("mluse", "", (p, a) -> { if (!Permissions.isConsole(p)) ItemBehaviors.use(p); }, ctx.plugin);
        c.register("mlinteract", "", this::interact, ctx.plugin);
        c.register("mlcraft", "", this::craft, ctx.plugin);
        c.register("mlarmor", "", (p, a) -> { if (!Permissions.isConsole(p)) ctx.armor.command(p, a, "creative".equals(ctx.gameModes.of(p))); }, ctx.plugin);
        c.register("mlplace", "", this::place, ctx.plugin);
        c.register("mlmobloot", "", this::mobLoot, ctx.plugin);
        c.register("mlpick", "", this::pick, ctx.plugin);
        BlockInteractions.creativeCheck = p -> "creative".equals(ctx.gameModes.of(p));
    }

    /** First message of a ModLoader client: answers with version, usable commands, game mode and tab list. */
    private void hello(Player p, String clientVersion, String[] handshake) {
        if (Permissions.isConsole(p)) return;
        boolean first = !ctx.channel.isModded(p);
        ctx.channel.markModded(p, clientVersion);
        ctx.channel.send(p, "hello " + ctx.version());
        ctx.channel.send(p, com.happyuky7.openvoxelmoding.server.net.Protocol.negotiate(p, handshake));
        ctx.channel.refreshCommands(p);
        ctx.channel.send(p, "gm " + ctx.gameModes.of(p));
        GameModes.applyNative(p, ctx.gameModes.of(p));
        if (com.happyuky7.openvoxelmoding.server.net.Protocol.has(p, "armor")) ctx.armor.sync(p);
        if (com.happyuky7.openvoxelmoding.server.net.Protocol.has(p, "craft.v2")) ctx.discovery.update(p, true);
        ctx.tabList.send(p);
        Crafting.sendRecipes(ctx.channel, p);
        if (!first) return;
        System.out.println("[ModLoader] " + p.getName() + " uses ModLoader client " + clientVersion);
        VoxelServer.getPluginManager().post(new ModdedClientJoinEvent(p, clientVersion));
    }

    /** {@code /mlinteract <x> <y> <z>}: right click on a block (chest, crafting table, bed). */
    private void interact(Player p, String[] a) {
        if (Permissions.isConsole(p) || a.length < 3 || blocks == null) return;
        try { blocks.interact(p, Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2])); }
        catch (NumberFormatException ignored) { }
    }

    private final java.util.Map<String, Long> lastMobLoot = new java.util.HashMap<>();

    /**
     * {@code /mlmobloot <pig|zombie> <x> <y> <z>}: a ModLoader client killed one of its (client-side) mobs; the
     * server drops the loot as a real item. Limited to the player's reach and one kill per 0.4 s, survival only.
     */
    private void mobLoot(Player p, String[] a) {
        if (Permissions.isConsole(p) || a.length < 4 || p.getEntity() == null || p.getEntity().dead) return;
        if ("creative".equals(ctx.gameModes.of(p))) return;
        double x, y, z;
        try { x = Double.parseDouble(a[1]); y = Double.parseDouble(a[2]); z = Double.parseDouble(a[3]); } catch (NumberFormatException e) { return; }
        double dx = p.getX() - x, dy = p.getY() - y, dz = p.getZ() - z;
        if (dx * dx + dy * dy + dz * dz > 8 * 8) return;
        long now = System.nanoTime();
        Long last = lastMobLoot.get(p.getName());
        if (last != null && now - last < 400_000_000L) return;
        lastMobLoot.put(p.getName(), now);
        java.util.Random r = new java.util.Random();
        String item; int count;
        switch (a[0].toLowerCase(java.util.Locale.ROOT)) {
            case "pig": item = "porkchop"; count = 1 + r.nextInt(2); break;
            case "zombie": if (r.nextFloat() >= 0.8f) return; item = "rotten_flesh"; count = 1 + r.nextInt(2); break;
            default: return;
        }
        net.openvoxel.engine.item.Material m = net.openvoxel.engine.item.Material.byName(item);
        if (m != null) com.happyuky7.openvoxelmoding.server.block.BlockDrops.drop(new net.openvoxel.engine.item.ItemStack(m, count), x, y + 0.3, z);
    }

    /**
     * Creative inventory of ModLoader clients: {@code /mlpick <material> <count> [cursor|auto|<slot>]} puts a new
     * stack on the cursor (default, then placed with the game's own slot clicks), into the inventory
     * ({@code auto}) or into one inventory slot (0..49, hotbar = 40..49); {@code /mlpick clear} deletes the cursor
     * stack. Creative players only, so survival inventories stay server-authoritative.
     */
    private void pick(Player p, String[] a) {
        if (System.getProperty("ml.debuginv") != null) System.out.println("[ModLoader] /mlpick " + String.join(" ", a) + " from " + p.getName());
        if (Permissions.isConsole(p) || a.length == 0 || p.getEntity() == null || p.getEntity().dead) return;
        if (!"creative".equals(ctx.gameModes.of(p))) { System.out.println("[ModLoader] /mlpick refused: " + p.getName() + " is not in creative"); return; }
        if (a[0].equalsIgnoreCase("clear")) { com.happyuky7.openvoxelmoding.server.block.GameAccess.setCursor(p, null); return; }
        net.openvoxel.engine.item.Material m = net.openvoxel.engine.item.Material.byName(a[0]);
        if (m == null) { System.out.println("[ModLoader] /mlpick: unknown material " + a[0]); return; }
        int count = m.maxStack();
        if (a.length > 1) try { count = Integer.parseInt(a[1]); } catch (NumberFormatException ignored) { }
        count = Math.max(1, Math.min(Math.max(1, m.maxStack()), count));
        net.openvoxel.engine.item.ItemStack stack = new net.openvoxel.engine.item.ItemStack(m, count);
        String where = a.length > 2 ? a[2].toLowerCase(java.util.Locale.ROOT) : "cursor";
        if (where.equals("cursor")) {
            boolean ok = com.happyuky7.openvoxelmoding.server.block.GameAccess.setCursor(p, stack);
            if (Boolean.getBoolean("ml.debuginv") || System.getProperty("ml.debuginv") != null) System.out.println("[ModLoader] /mlpick " + m.itemName() + " x" + count + " -> cursor " + ok);
            return;
        }
        if (where.equals("auto")) { com.happyuky7.openvoxelmoding.server.api.ModItems.give(p, m, count); return; }
        net.openvoxel.engine.item.Inventory inv = p.getInventory();
        try {
            int slot = Integer.parseInt(where);
            if (inv != null && slot >= 0 && slot < inv.size()) inv.set(slot, stack);
        } catch (NumberFormatException ignored) { }
    }

    /** {@code /mlplace <x> <y> <z> <facing>}: place the held ModLoader block item. */
    private void place(Player p, String[] a) {
        if (Permissions.isConsole(p) || a.length < 4 || blocks == null) return;
        try { blocks.place(p, Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), "creative".equals(ctx.gameModes.of(p))); }
        catch (NumberFormatException ignored) { }
    }

    /** {@code /mlcraft <recipeId> [times]}. */
    private void craft(Player p, String[] a) {
        if (Permissions.isConsole(p) || a.length == 0) return;
        int times = 1;
        if (a.length > 1) try { times = Integer.parseInt(a[1]); } catch (NumberFormatException ignored) { }
        Crafting.craft(p, a[0], times);
        if (com.happyuky7.openvoxelmoding.server.net.Protocol.has(p, "craft.v2")) ctx.discovery.update(p, false);
    }

    /** {@code /mlcomplete <argIndex> <tokens...>}: answers {@code comp <argIndex> <tokens...>\t<suggestions>}. */
    private void complete(Player p, String[] a) {
        if (Permissions.isConsole(p) || a.length == 0) return;
        int index;
        try { index = Integer.parseInt(a[0]); } catch (NumberFormatException e) { return; }
        String[] tokens = Arrays.copyOfRange(a, 1, a.length);
        List<String> out = CommandRegistry.complete(p, ctx.channel, index, tokens);
        if (out.size() > 50) out = out.subList(0, 50);
        ctx.channel.completions(p, String.join(" ", a), out);
    }

    private void gamemode(Player sender, String[] a) {
        String mode = GameModes.parse(a[0]);
        if (mode == null) { sender.sendMessage("&cUnknown game mode: " + a[0]); return; }
        Player target = sender;
        if (a.length > 1) {
            if (!Permissions.has(sender, "openvoxel.command.gamemode.others")) { sender.sendMessage("&cYou can't change other players' game mode &8(openvoxel.command.gamemode.others)"); return; }
            target = VoxelServer.getPlayer(a[1]);
            if (target == null) { sender.sendMessage("&cPlayer not online: " + a[1]); return; }
        } else if (Permissions.isConsole(sender)) { sender.sendMessage("Usage from console: gamemode <mode> <player>"); return; }
        ctx.gameModes.set(target, mode);
        ctx.channel.send(target, "gm " + mode);
        if (target != sender) sender.sendMessage("&aSet " + target.getName() + "'s game mode to " + mode + ".");
    }
}
