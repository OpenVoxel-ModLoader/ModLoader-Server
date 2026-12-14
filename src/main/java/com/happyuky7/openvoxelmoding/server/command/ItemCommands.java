package com.happyuky7.openvoxelmoding.server.command;

import com.happyuky7.openvoxelmoding.server.api.Completer;
import com.happyuky7.openvoxelmoding.server.api.Completions;
import com.happyuky7.openvoxelmoding.server.api.ModLoader;
import com.happyuky7.openvoxelmoding.server.core.ServerContext;
import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import net.openvoxel.engine.entity.PlayerEntity;
import net.openvoxel.engine.item.Inventory;
import net.openvoxel.engine.item.ItemFactory;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.item.Material;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.VoxelServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * {@code /give [player] <item> [count]} on top of the game's server-side items (replaces the built-in
 * {@code /give <material> [count]}, which only gives to yourself and has no permission): items go to the
 * target's real inventory, what does not fit is dropped at its feet. {@code /items [filter]} lists names.
 * Nodes: {@code openvoxel.command.give}, {@code openvoxel.command.give.others}, {@code openvoxel.command.items}.
 */
public final class ItemCommands {
    private static final int MAX_GIVE = 64 * 36;
    private final ServerContext ctx;

    public ItemCommands(ServerContext ctx) { this.ctx = ctx; }

    public void register() {
        ModLoader.command(ctx.plugin, "give").usage("[player] <item> [count]").description("give items")
                .minArgs(1).completer(giveCompleter()).executor(this::give).register();
        ModLoader.command(ctx.plugin, "clear").usage("[player] [item]").description("empty an inventory (or remove one item)")
                .arg(0, Completions.players()).arg(1, Completions.materials()).executor(this::clear).register();
        ModLoader.command(ctx.plugin, "items").usage("[filter]").description("list item names for /give")
                .arg(0, Completions.none()).executor(this::items).register();
    }

    private static Completer giveCompleter() {
        return (sender, args) -> {
            List<String> out = new ArrayList<>();
            boolean first = args.length == 1;
            boolean afterPlayer = args.length >= 2 && VoxelServer.getPlayer(args[0]) != null;
            if (first) { out.addAll(Completions.players().complete(sender, args)); out.addAll(Completions.materials().complete(sender, args)); }
            else if (args.length == 2 && afterPlayer) out.addAll(Completions.materials().complete(sender, args));
            else if (args.length == 2 || (args.length == 3 && afterPlayer)) { out.add("1"); out.add("16"); out.add("64"); }
            return out;
        };
    }

    /** Material by name: exact, lowercase, {@code block:<name>}, without {@code minecraft:}/{@code modloader:}. */
    public static Material material(String input) {
        String n = input.trim();
        for (String prefix : new String[]{"minecraft:", "modloader:"}) if (n.toLowerCase(Locale.ROOT).startsWith(prefix)) n = n.substring(prefix.length());
        Material m = Material.byName(n);
        if (m == null) m = Material.byName(n.toLowerCase(Locale.ROOT));
        if (m == null) m = Material.byName("block:" + n.toLowerCase(Locale.ROOT));
        return m;
    }

    /** {@code /clear [player] [item]}: empties the inventory (hotbar, storage, hands) or removes one kind of item. */
    private void clear(Player sender, String[] a) {
        Player target = sender;
        int i = 0;
        if (a.length > 0 && VoxelServer.getPlayer(a[0]) != null && (a.length > 1 || material(a[0]) == null)) { target = VoxelServer.getPlayer(a[0]); i = 1; }
        else if (Permissions.isConsole(sender)) { sender.sendMessage("Usage from console: clear <player> [item]"); return; }
        if (target != sender && !Permissions.has(sender, "openvoxel.command.clear.others")) { sender.sendMessage("&cYou can't clear other players &8(openvoxel.command.clear.others)"); return; }
        Material only = null;
        if (i < a.length) {
            only = material(a[i]);
            if (only == null) { sender.sendMessage("&cUnknown item: " + a[i]); return; }
        }
        Inventory inv = target.getInventory();
        if (inv == null) { sender.sendMessage("&c" + target.getName() + " has not spawned yet."); return; }
        int removed = 0;
        for (int s = 0; s < inv.size(); s++) {
            ItemStack st = inv.get(s);
            if (st == null || (only != null && st.material() != only)) continue;
            removed += st.count();
            inv.set(s, null);
        }
        String what = removed + " item(s)" + (only != null ? " of " + only.itemName() : "");
        if (target != sender) { sender.sendMessage("&aRemoved " + what + " from " + target.getName() + "."); target.sendMessage("&7Your inventory was cleared."); }
        else sender.sendMessage("&aRemoved " + what + ".");
    }

    private void give(Player sender, String[] a) {
        Player target = sender;
        int i = 0;
        Player named = a.length >= 2 ? VoxelServer.getPlayer(a[0]) : null;
        if (named != null && (a.length >= 3 || material(a[0]) == null)) { target = named; i = 1; }
        else if (a.length >= 3) { sender.sendMessage("&cPlayer not online: " + a[0]); return; }
        else if (Permissions.isConsole(sender)) { sender.sendMessage("Usage from console: give <player> <item> [count]"); return; }
        if (target != sender && !Permissions.has(sender, "openvoxel.command.give.others")) { sender.sendMessage("&cYou can't give items to other players &8(openvoxel.command.give.others)"); return; }
        if (i >= a.length) { sender.sendMessage("&cUsage: /give [player] <item> [count]"); return; }
        Material m = material(a[i]);
        if (m == null) { sender.sendMessage("&cUnknown item: " + a[i] + " &7(/items lists them)"); return; }
        int count = 1;
        if (a.length > i + 1) {
            try { count = Math.max(1, Math.min(MAX_GIVE, Integer.parseInt(a[i + 1]))); }
            catch (NumberFormatException e) { sender.sendMessage("&cNot a number: " + a[i + 1]); return; }
        }
        if (target.getEntity() == null) { sender.sendMessage("&c" + target.getName() + " has not spawned yet."); return; }
        int stack = Math.max(1, m.maxStack());
        for (int left = count; left > 0; left -= stack) give(target, ItemFactory.create(m).count(Math.min(stack, left)).build());
        String what = count + " x " + m.itemName();
        if (target != sender) { sender.sendMessage("&aGave " + what + " to " + target.getName() + "."); target.sendMessage("&7You received " + what + "."); }
        else sender.sendMessage("&aGave " + what + ".");
    }

    /**
     * Like Minecraft: a new kind of item goes to the first free hotbar slot (so it is ready in hand), stacks merge
     * with existing ones, the rest goes to the inventory and what does not fit is dropped (native giveItem).
     */
    public static void give(Player target, ItemStack stack) {
        Inventory inv = target.getInventory();
        if (inv != null && !hasRoomFor(inv, stack)) {
            for (int i = 0; i < HOTBAR_SIZE; i++) {
                int slot = PlayerEntity.MAIN_HAND_SLOT + i;
                if (slot < inv.size() && inv.get(slot) == null && inv.set(slot, stack)) return;
            }
        }
        target.giveItem(stack);
    }

    private static final int HOTBAR_SIZE = 9;

    private static boolean hasRoomFor(Inventory inv, ItemStack stack) {
        for (int i = 0; i < inv.size(); i++) {
            ItemStack s = inv.get(i);
            if (s != null && s.isStackableWith(stack) && s.count() < s.maxStack()) return true;
        }
        return false;
    }

    private void items(Player sender, String[] a) {
        String filter = a.length > 0 ? a[0].toLowerCase(Locale.ROOT) : "";
        TreeSet<String> names = new TreeSet<>();
        for (Material m : Material.all()) if (m.itemName().toLowerCase(Locale.ROOT).contains(filter)) names.add(m.itemName());
        sender.sendMessage("&eItems (" + names.size() + "): &f" + String.join(", ", names));
    }
}
