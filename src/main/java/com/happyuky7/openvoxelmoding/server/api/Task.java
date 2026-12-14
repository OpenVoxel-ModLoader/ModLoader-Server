package com.happyuky7.openvoxelmoding.server.api;

/** Handle of a task started with {@link Tasks}. */
public final class Task {
    volatile int id;
    private volatile boolean cancelled;

    Task(int id) { this.id = id; }

    /** Native scheduler id (for {@code VoxelServer.getScheduler().cancel(id)}). */
    public int id() { return id; }

    public boolean isCancelled() { return cancelled; }

    /** Stops the task; safe to call twice or from inside the task. */
    public void cancel() {
        if (cancelled) return;
        cancelled = true;
        if (id >= 0) Tasks.scheduler().cancel(id);
    }
}
