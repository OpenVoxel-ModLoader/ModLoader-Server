package com.happyuky7.openvoxelmoding.server.boot;

import com.happyuky7.openvoxelmoding.server.core.BuildInfo;
import net.openvoxel.engine.EngineVersion;
import net.openvoxel.server.GameServer;
import net.openvoxel.server.api.Plugin;
import net.openvoxel.server.api.PluginManager;
import net.openvoxel.server.api.VoxelServer;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.CountDownLatch;

/**
 * Headless dedicated server built from the game's own classes: the same {@link GameServer} the client
 * starts for singleplayer, plus the plugin system ({@code plugins/}) the old dedicated jar had.
 *
 * <ol>
 *   <li>world folder + seed ({@link WorldInfo}, same {@code world.properties} as singleplayer saves)</li>
 *   <li>{@code new GameServer(seed, onlineMode, authServer, serverId, worldDir)}</li>
 *   <li>{@code enablePlugins(new PluginManager())} then {@code loadAll(plugins/)} (ModLoader core included, see {@link CorePlugin})</li>
 *   <li>{@code start(port)}; autosave timer; on exit {@code GameServer.stop()} disables plugins and saves the world.</li>
 * </ol>
 */
public final class DedicatedServer {
    private DedicatedServer() {}

    private static volatile GameServer server;
    private static volatile Object world;
    private static volatile File worldDir;
    private static volatile int port = -1;
    private static final CountDownLatch STOPPED = new CountDownLatch(1);
    private static boolean stopping;
    private static volatile boolean dedicated;

    /** true when this JVM runs the ModLoader dedicated server (false inside a client/integrated server). */
    public static boolean isRunning() { return dedicated; }

    /** Port the server listens on, or -1. */
    public static int port() { return port; }

    public static void run(BootOptions o) throws Exception {
        dedicated = true;
        System.setProperty("openvoxel.headless", "true");
        System.setProperty("java.awt.headless", "true");
        String game = EngineVersion.get();
        System.out.println("[ModLoader] OpenVoxel ModLoader " + BuildInfo.VERSION + " dedicated server - game " + game
                + (game.equals(BuildInfo.GAME_VERSION) ? "" : " (built for " + BuildInfo.GAME_VERSION + ", may not work)"));
        worldDir = new File(o.world).getAbsoluteFile();
        long seed = WorldInfo.prepare(worldDir, o.seed);
        System.out.println("[ModLoader] world " + worldDir + " (seed " + seed + ")");
        File plugins = new File("plugins");
        CorePlugin.install(plugins);
        com.happyuky7.openvoxelmoding.server.block.Containers.registerTypes();   // before any chunk with a chest loads

        GameServer gs = new GameServer(seed, o.onlineMode, o.authServer, o.serverId, worldDir);
        net.openvoxel.server.PluginManagerImpl manager = new net.openvoxel.server.PluginManagerImpl();
        gs.enablePlugins(manager);
        manager.loadAll(plugins, gs.pluginApi());
        world = readWorld(gs);
        server = gs;
        Runtime.getRuntime().addShutdownHook(new Thread(DedicatedServer::shutdown, "ModLoader-shutdown"));
        try { gs.start(o.port); }
        catch (Exception error) {
            System.err.println("[ModLoader] cannot listen on port " + o.port + ": " + error.getMessage());
            System.exit(1);
            return;
        }
        port = gs.actualPort();
        scheduleAutosave(manager, o.saveIntervalMinutes);
        System.out.println("[ModLoader] Done! Listening on port " + port + (o.onlineMode ? " (online mode)" : " (offline mode)")
                + ", " + manager.getPlugins().size() + " plugin(s). Type 'help' or 'stop'.");
        STOPPED.await();
    }

    /** Saves every loaded chunk and entity now. @return false if the world could not be saved */
    public static boolean save() {
        Object w = world;
        if (w == null) return false;
        try {
            Method m = w.getClass().getMethod("save");
            synchronized (DedicatedServer.class) { m.invoke(w); }
            return true;
        } catch (Throwable error) {
            System.err.println("[ModLoader] world save failed: " + error);
            return false;
        }
    }

    /** Stops the server from any thread: plugins are disabled and the world is saved by the shutdown hook. */
    public static void requestStop() {
        Thread t = new Thread(() -> System.exit(0), "ModLoader-stop");
        t.start();
    }

    private static void shutdown() {
        GameServer gs;
        synchronized (DedicatedServer.class) {
            if (stopping) return;
            stopping = true;
            gs = server;
        }
        if (gs != null) {
            System.out.println("[ModLoader] stopping: disabling plugins and saving the world...");
            try { gs.stop(); System.out.println("[ModLoader] world saved, bye."); }
            catch (Throwable error) { System.err.println("[ModLoader] error while stopping: " + error); error.printStackTrace(); }
            WorldInfo.touch(worldDir);
        }
        server = null;
        STOPPED.countDown();
    }

    /** Autosave on the server tick thread through the scheduler (owned by the ModLoader core plugin). */
    private static void scheduleAutosave(PluginManager manager, int minutes) {
        if (minutes <= 0) return;
        long period = minutes * 60L * 20L;
        Runnable task = () -> { if (save()) System.out.println("[ModLoader] autosave done"); };
        Plugin owner = manager.getPlugin(BuildInfo.PLUGIN_NAME);
        if (owner != null) { VoxelServer.getScheduler().runTimer(owner, task, period, period); return; }
        Thread t = new Thread(() -> {
            while (server != null) {
                try { Thread.sleep(minutes * 60_000L); } catch (InterruptedException e) { return; }
                task.run();
            }
        }, "ModLoader-autosave");
        t.setDaemon(true);
        t.start();
    }

    private static Object readWorld(GameServer gs) {
        try { Field f = GameServer.class.getDeclaredField("world"); f.setAccessible(true); return f.get(gs); }
        catch (Throwable error) { System.err.println("[ModLoader] autosave unavailable: " + error); return null; }
    }
}
