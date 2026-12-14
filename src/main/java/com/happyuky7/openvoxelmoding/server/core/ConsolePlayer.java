package com.happyuky7.openvoxelmoding.server.core;

import net.openvoxel.engine.entity.Entity;
import net.openvoxel.engine.entity.PlayerEntity;
import net.openvoxel.engine.item.Inventory;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.server.CommandManagerImpl;
import net.openvoxel.server.api.Location;
import net.openvoxel.server.api.Player;
import net.openvoxel.server.api.Ui;
import net.openvoxel.server.api.VoxelServer;

import java.util.function.Consumer;

/**
 * The server console as a command sender. {@link Player} is an interface since the 2026-12-14
 * 0.0.8-Debug build, so the console implements it: it has a name and receives messages, and
 * everything that needs a body in the world is a no-op.
 */
public final class ConsolePlayer implements Player {
    private final Consumer<String> sink;

    public ConsolePlayer(Consumer<String> sink) { this.sink = sink; }

    /** Runs a command line ({@code /name args}) as {@code sender}, through the game's command manager. */
    public static boolean dispatch(Player sender, String line) {
        return ((CommandManagerImpl) VoxelServer.getCommandManager()).dispatch(sender, line);
    }

    @Override public String getName() { return "CONSOLE"; }
    @Override public String getUuid() { return "console"; }
    @Override public String getAddress() { return "127.0.0.1"; }
    @Override public void sendMessage(String message) { sink.accept(message); }
    @Override public int getGameMode() { return 1; }
    @Override public void setGameMode(int mode) { }
    @Override public PlayerEntity getEntity() { return null; }
    @Override public Inventory getInventory() { return null; }
    @Override public ItemStack getMainHand() { return null; }
    @Override public void setMainHand(ItemStack stack) { }
    @Override public ItemStack getOffHand() { return null; }
    @Override public void setOffHand(ItemStack stack) { }
    @Override public int giveItem(ItemStack stack) { return 0; }
    @Override public Location getLocation() { return null; }
    @Override public void setLocation(Location location) { }
    @Override public double getX() { return 0; }
    @Override public double getY() { return 0; }
    @Override public double getZ() { return 0; }
    @Override public float getHealth() { return 20f; }
    @Override public boolean isDead() { return false; }
    @Override public boolean startRiding(Entity vehicle) { return false; }
    @Override public void stopRiding() { }
    @Override public Entity getVehicle() { return null; }
    @Override public boolean isInsideVehicle() { return false; }
    @Override public void setSitting(boolean sitting) { }
    @Override public boolean isSitting() { return false; }
    @Override public void openUi(Ui ui) { }
    @Override public void closeUi() { }
    @Override public void updateUi(String id, String key, String value) { }
}
