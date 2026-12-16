package com.happyuky7.openvoxelmoding.server.player;

import com.happyuky7.openvoxelmoding.server.api.ModItems;
import com.happyuky7.openvoxelmoding.server.config.PropertiesFile;
import com.happyuky7.openvoxelmoding.server.net.ClientChannel;
import net.openvoxel.engine.item.Inventory;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.item.Material;
import net.openvoxel.server.api.Player;

/**
 * Armor slots (head, chest, legs, feet) kept by the server, because the game's inventory has none.
 * Stored per player with the world save ({@code <world>/modloader/armor.properties}) ({@code key = head,chest,legs,feet}, {@code -} = empty) and sent
 * to ModLoader clients as {@code armor <head>,<chest>,<legs>,<feet>}. An armor item is any material with the tag
 * {@code slot:head|chest|legs|feet} ({@code ModItems.Builder.armor}); every move goes through the player's
 * native inventory, so nothing is created or lost (creative may set slots directly from the item list).
 */
public final class Armor {
    public static final String[] SLOTS = {"head", "chest", "legs", "feet"};
    private final PropertiesFile file = PropertiesFile.inWorld("armor.properties");
    private final ClientChannel channel;

    public Armor(ClientChannel channel) { this.channel = channel; }

    public void load() { file.load(); }

    /** @return 0..3 for an armor material, -1 otherwise */
    public static int slotOf(Material m) {
        String s = ModItems.tagString(m, "slot");
        if (s == null) return -1;
        for (int i = 0; i < SLOTS.length; i++) if (SLOTS[i].equals(s)) return i;
        return -1;
    }

    public String[] of(Player p) {
        String[] out = new String[4];
        String v = file.get(GameModes.key(p));
        if (v != null) {
            String[] parts = v.split(",", -1);
            for (int i = 0; i < 4 && i < parts.length; i++) out[i] = parts[i].isEmpty() || parts[i].equals("-") ? null : parts[i];
        }
        return out;
    }

    private void store(Player p, String[] a) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 4; i++) { if (i > 0) sb.append(','); sb.append(a[i] == null ? "-" : a[i]); }
        file.set(GameModes.key(p), sb.toString());
        file.save();
        sync(p);
    }

    public void sync(Player p) {
        String[] a = of(p);
        StringBuilder sb = new StringBuilder("armor ");
        for (int i = 0; i < 4; i++) { if (i > 0) sb.append(','); sb.append(a[i] == null ? "-" : a[i]); }
        channel.send(p, sb.toString());
    }

    /** @return total armor points ({@code armor:<n>} tags) */
    public int points(Player p) {
        int sum = 0;
        for (String n : of(p)) {
            if (n == null) continue;
            try { String v = ModItems.tagString(Material.byName(n), "armor"); if (v != null) sum += Integer.parseInt(v); } catch (Exception ignored) { }
        }
        return sum;
    }

    /**
     * {@code /mlarmor equip <invSlot>}: wears the armor in that inventory slot (the piece worn before goes back there).
     * {@code /mlarmor take <armorSlot> [invSlot]}: moves a worn piece into the given or the first free inventory slot.
     * {@code /mlarmor set <armorSlot> <material|->}: creative only, sets a slot directly.
     */
    public void command(Player p, String[] a, boolean creative) {
        if (a.length < 2 || p.getEntity() == null || p.getEntity().dead) return;
        Inventory inv = p.getInventory();
        if (inv == null) return;
        String[] worn = of(p);
        try {
            switch (a[0]) {
                case "equip": {
                    int slot = Integer.parseInt(a[1]);
                    if (slot < 0 || slot >= inv.size()) return;
                    ItemStack s = inv.get(slot);
                    if (s == null) return;
                    int k = slotOf(s.material());
                    if (k < 0) return;
                    String before = worn[k];
                    worn[k] = s.material().itemName();
                    inv.set(slot, s.count() > 1 ? new ItemStack(s.material(), s.count() - 1) : null);
                    Material back = before == null ? null : Material.byName(before);
                    if (back != null) {
                        if (inv.get(slot) == null) inv.set(slot, new ItemStack(back, 1)); else ModItems.give(p, back, 1);
                    }
                    store(p, worn);
                    break;
                }
                case "take": {
                    int k = Integer.parseInt(a[1]);
                    if (k < 0 || k > 3 || worn[k] == null) return;
                    Material m = Material.byName(worn[k]);
                    int target = a.length > 2 ? Integer.parseInt(a[2]) : -1;
                    if (target < 0 || target >= inv.size() || inv.get(target) != null) {
                        target = -1;
                        for (int i = 0; i < inv.size(); i++) if (inv.get(i) == null) { target = i; break; }
                    }
                    if (target < 0) return;                       // full: keep wearing it
                    worn[k] = null;
                    if (m != null) inv.set(target, new ItemStack(m, 1));
                    store(p, worn);
                    break;
                }
                case "set": {
                    if (!creative || a.length < 3) return;
                    int k = Integer.parseInt(a[1]);
                    if (k < 0 || k > 3) return;
                    if (a[2].equals("-")) worn[k] = null;
                    else {
                        Material m = Material.byName(a[2]);
                        if (m == null || slotOf(m) != k) return;
                        worn[k] = m.itemName();
                    }
                    store(p, worn);
                    break;
                }
                default:
            }
        } catch (NumberFormatException ignored) { }
    }
}
