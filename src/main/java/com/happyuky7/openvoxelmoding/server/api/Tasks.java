package com.happyuky7.openvoxelmoding.server.api;

import net.openvoxel.server.plugin.Plugin;
import net.openvoxel.server.plugin.Scheduler;
import net.openvoxel.server.plugin.VoxelServer;

import java.util.function.IntConsumer;

/**
 * Short forms over the native {@link Scheduler} (20 ticks = 1 second). Every method returns a {@link Task}
 * that can be cancelled; all tasks of a plugin are cancelled by the server when it is disabled.
 * Sync tasks run on the server tick thread, so they may touch the world and players.
 */
public final class Tasks {
    private Tasks() {}

    public static final int TICKS_PER_SECOND = 20;

    public static long ticks(double seconds) { return Math.max(0L, Math.round(seconds * TICKS_PER_SECOND)); }

    public static Task later(Plugin plugin, long delayTicks, Runnable action) { return new Task(scheduler().runLater(plugin, action, delayTicks)); }

    public static Task laterSeconds(Plugin plugin, double seconds, Runnable action) { return later(plugin, ticks(seconds), action); }

    public static Task every(Plugin plugin, long delayTicks, long periodTicks, Runnable action) {
        return new Task(scheduler().runTimer(plugin, action, delayTicks, Math.max(1L, periodTicks)));
    }

    public static Task everySeconds(Plugin plugin, double seconds, Runnable action) { long t = Math.max(1L, ticks(seconds)); return every(plugin, t, t, action); }

    /** Runs off the tick thread (files, web requests). Do not touch the world from it; hop back with {@link #later}. */
    public static Task async(Plugin plugin, Runnable action) { return new Task(scheduler().runAsync(plugin, action)); }

    /**
     * Calls {@code eachSecond} with {@code seconds, seconds-1, ..., 1} once per second, then {@code done}.
     * Cancelling the returned task stops both.
     */
    public static Task countdown(Plugin plugin, int seconds, IntConsumer eachSecond, Runnable done) {
        Task task = new Task(-1);
        int[] left = {Math.max(0, seconds)};
        task.id = scheduler().runTimer(plugin, () -> {
            if (task.isCancelled()) return;
            if (left[0] <= 0) { task.cancel(); if (done != null) done.run(); return; }
            if (eachSecond != null) eachSecond.accept(left[0]);
            left[0]--;
        }, 0L, TICKS_PER_SECOND);
        return task;
    }

    static Scheduler scheduler() { return VoxelServer.getScheduler(); }
}
