package com.happyuky7.openvoxelmoding.server.api;

import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.event.Cancellable;
import net.openvoxel.server.plugin.event.player.PlayerEvent;

/**
 * Posted before a ModLoader weapon swing hurts another player (the game has no melee of its own;
 * ModLoader adds it for items tagged {@code damage:<n>}). Cancel it to block PvP (grace periods,
 * safe zones, teams) or change the damage. {@link #getPlayer()} is the attacker.
 */
public class PlayerMeleeEvent extends PlayerEvent implements Cancellable {
    private final Player victim;
    private final ItemStack weapon;
    private float damage;
    private boolean cancelled;

    public PlayerMeleeEvent(Player attacker, Player victim, ItemStack weapon, float damage) {
        super(attacker);
        this.victim = victim;
        this.weapon = weapon;
        this.damage = damage;
    }

    public Player getVictim() { return victim; }
    public ItemStack getWeapon() { return weapon; }
    public float getDamage() { return damage; }
    public void setDamage(float damage) { this.damage = Math.max(0f, damage); }
    @Override public boolean isCancelled() { return cancelled; }
    @Override public void setCancelled(boolean cancel) { cancelled = cancel; }
}
