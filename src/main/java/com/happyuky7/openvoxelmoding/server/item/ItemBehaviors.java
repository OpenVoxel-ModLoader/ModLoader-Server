package com.happyuky7.openvoxelmoding.server.item;

import com.happyuky7.openvoxelmoding.server.api.ModItems;
import com.happyuky7.openvoxelmoding.server.api.PlayerMeleeEvent;
import net.openvoxel.engine.entity.PlayerEntity;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.item.Material;
import net.openvoxel.engine.nbt.NbtCompound;
import net.openvoxel.server.plugin.Location;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.VoxelServer;
import net.openvoxel.server.plugin.event.EventHandler;
import net.openvoxel.server.plugin.event.EventPriority;
import net.openvoxel.server.plugin.event.Listener;
import net.openvoxel.server.plugin.event.block.BlockBreakEvent;
import net.openvoxel.server.plugin.event.entity.EntityDamageEvent;
import net.openvoxel.server.plugin.event.player.PlayerAnimationEvent;
import net.openvoxel.server.plugin.event.player.PlayerInteractEvent;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side gameplay of items declared with {@link ModItems} (read from their tags), on native events:
 * <ul>
 *   <li>{@code food:<n>}: right click on a block (or {@code /mluse} from a ModLoader client, for right click
 *       in the air) eats one: +n health, one item consumed. Not while at full health.</li>
 *   <li>{@code damage:<n>}: a swing ({@link PlayerAnimationEvent}) hits the closest player in front within
 *       3.5 blocks for n health (the game has no melee damage of its own). 0.5 s cooldown.</li>
 *   <li>{@code durability:<uses>}: block breaks (tools) and hits (weapons) add 1 to the stack's NBT
 *       {@code modloader:damage}; the item breaks at the limit.</li>
 * </ul>
 */
public final class ItemBehaviors implements Listener {
    public static final String NBT_DAMAGE = "modloader:damage";
    private static final double REACH = 3.5;
    private final Map<String, Long> lastHit = new ConcurrentHashMap<>();

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() == PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK && use(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler
    public void onSwing(PlayerAnimationEvent e) { swing(e.getPlayer()); }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        if (p == null) return;
        ItemStack hand = p.getMainHand();
        if (hand != null && hand.material().tags().contains("tool")) wear(p, hand);
    }

    /** Right-click use of the held item. @return true if something happened (food eaten) */
    public static boolean use(Player p) {
        PlayerEntity body = p.getEntity();
        ItemStack hand = p.getMainHand();
        if (body == null || body.dead || hand == null) return false;
        int food = ModItems.tagValue(hand.material(), ModItems.TAG_FOOD, 0);
        if (food <= 0) return false;
        if (body.health >= body.maxHealth) return false;
        body.health = Math.min(body.maxHealth, body.health + food);
        p.setMainHand(withCount(hand, hand.count() - 1));
        return true;
    }

    /** Melee hit with a weapon in the main hand. */
    void swing(Player attacker) {
        PlayerEntity body = attacker.getEntity();
        ItemStack hand = attacker.getMainHand();
        if (body == null || body.dead || hand == null) return;
        int damage = ModItems.tagValue(hand.material(), ModItems.TAG_DAMAGE, 0);
        if (damage <= 0) return;
        long now = System.currentTimeMillis();
        Long last = lastHit.get(attacker.getName());
        if (last != null && now - last < 500) return;
        Player target = targetOf(attacker);
        if (target == null) return;
        lastHit.put(attacker.getName(), now);
        PlayerMeleeEvent event = new PlayerMeleeEvent(attacker, target, hand, damage);
        VoxelServer.getPluginManager().post(event);
        if (event.isCancelled() || event.getDamage() <= 0f) return;
        VoxelServer.damage(target.getEntity(), event.getDamage(), EntityDamageEvent.Cause.PLUGIN);
        wear(attacker, hand);
    }

    /** Closest living player in front of {@code p} (horizontal cone, the game's yaw convention: forward = (-sin, -cos)). */
    static Player targetOf(Player p) {
        Location from = p.getLocation();
        double yaw = Math.toRadians(from.getYaw());
        double fx = -Math.sin(yaw), fz = -Math.cos(yaw);
        Player best = null;
        double bestDist = REACH * REACH;
        for (Player other : VoxelServer.getOnlinePlayers()) {
            if (other == p || other.getEntity() == null || other.getEntity().dead) continue;
            Location to = other.getLocation();
            double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), dy = to.getY() - from.getY();
            double d2 = dx * dx + dz * dz;
            if (d2 > bestDist || Math.abs(dy) > 2.5) continue;
            double len = Math.sqrt(d2);
            if (len > 0.6 && (dx * fx + dz * fz) / len < 0.6) continue;           // not in front
            best = other; bestDist = d2;
        }
        return best;
    }

    /** One use of a durability item; breaks it at the limit. */
    static void wear(Player p, ItemStack hand) {
        Material m = hand.material();
        int max = ModItems.tagValue(m, ModItems.TAG_DURABILITY, 0);
        if (max <= 0) return;
        NbtCompound data = hand.data() == null ? new NbtCompound() : hand.data().copy();
        int used = data.getInt(NBT_DAMAGE, 0) + 1;
        if (used >= max) {
            p.setMainHand(withCount(hand, hand.count() - 1));
            p.sendMessage("&7Your " + m.itemName() + " broke.");
            return;
        }
        data.putInt(NBT_DAMAGE, used);
        p.setMainHand(new ItemStack(m, hand.count(), data));
    }

    private static ItemStack withCount(ItemStack s, int count) {
        if (count <= 0) return null;
        ItemStack copy = s.copy();
        copy.setCount(count);
        return copy;
    }
}
