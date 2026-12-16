package com.happyuky7.openvoxelmoding.server.command;

import com.happyuky7.openvoxelmoding.server.block.GameAccess;
import com.happyuky7.openvoxelmoding.server.net.Protocol;
import net.openvoxel.engine.item.Inventory;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.server.api.Player;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * {@code /mlinv} (protocol 2): inventory actions the game's slot protocol has no message for. They work on the
 * player's own inventory (window 0, slots 0..49) and its cursor stack, are validated here and synced with the
 * game's own inventory sync, so client and server cannot disagree.
 * <ul>
 *   <li>{@code /mlinv drag <0|1> <slot>,<slot>,...}: spreads the cursor stack over the slots; 0 = evenly
 *       (the remainder stays on the cursor), 1 = one item per slot. Slots that hold another item or are full are skipped.</li>
 *   <li>{@code /mlinv collect}: fills the cursor stack with matching items from the inventory (smallest stacks first).</li>
 * </ul>
 */
public final class InventoryCommands {
    private InventoryCommands() {}

    static final int PLAYER_SLOTS = 50;

    public static void run(Player p, String[] a) {
        if (a.length == 0 || p.getEntity() == null || p.getEntity().dead || Protocol.version(p) < 2) return;
        Inventory inv = p.getInventory();
        ItemStack cursor = GameAccess.getCursor(p);
        if (inv == null || cursor == null || cursor.material() == null || cursor.count() <= 0) return;
        switch (a[0]) {
            case "drag": if (a.length >= 3) drag(p, inv, cursor, a[1].equals("1"), parse(a[2], inv)); break;
            case "collect": collect(p, inv, cursor); break;
            default:
        }
    }

    private static List<Integer> parse(String list, Inventory inv) {
        Set<Integer> out = new LinkedHashSet<>();
        for (String s : list.split(",")) {
            try {
                int i = Integer.parseInt(s.trim());
                if (i >= 0 && i < Math.min(PLAYER_SLOTS, inv.size())) out.add(i);
            } catch (NumberFormatException ignored) { }
        }
        return new ArrayList<>(out);
    }

    private static boolean accepts(ItemStack slot, ItemStack cursor) {
        return slot == null || (slot.isStackableWith(cursor) && slot.count() < slot.maxStack());
    }

    static void drag(Player p, Inventory inv, ItemStack cursor, boolean oneEach, List<Integer> slots) {
        slots.removeIf(i -> !accepts(inv.get(i), cursor));
        if (slots.isEmpty()) return;
        int left = cursor.count();
        int per = oneEach ? 1 : Math.max(1, left / slots.size());
        for (int i : slots) {
            if (left <= 0) break;
            ItemStack s = inv.get(i);
            int room = s == null ? cursor.maxStack() : s.maxStack() - s.count();
            int put = Math.min(Math.min(per, room), left);
            if (put <= 0) continue;
            ItemStack placed = cursor.copy();
            placed.setCount((s == null ? 0 : s.count()) + put);
            inv.set(i, placed);
            left -= put;
        }
        ItemStack rest = null;
        if (left > 0) { rest = cursor.copy(); rest.setCount(left); }
        GameAccess.setCursor(p, rest);
    }

    static void collect(Player p, Inventory inv, ItemStack cursor) {
        int have = cursor.count(), max = cursor.maxStack();
        if (have >= max) return;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < Math.min(PLAYER_SLOTS, inv.size()); i++) {
            ItemStack s = inv.get(i);
            if (s != null && s.isStackableWith(cursor)) order.add(i);
        }
        order.sort((x, y) -> Integer.compare(inv.get(x).count(), inv.get(y).count()));
        for (int i : order) {
            if (have >= max) break;
            ItemStack s = inv.get(i);
            int take = Math.min(max - have, s.count());
            have += take;
            if (take >= s.count()) inv.set(i, null);
            else { ItemStack r = s.copy(); r.setCount(s.count() - take); inv.set(i, r); }
        }
        ItemStack full = cursor.copy();
        full.setCount(have);
        GameAccess.setCursor(p, full);
    }
}
