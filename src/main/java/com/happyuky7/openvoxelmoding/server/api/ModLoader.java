package com.happyuky7.openvoxelmoding.server.api;

import com.happyuky7.openvoxelmoding.server.boot.DedicatedServer;
import com.happyuky7.openvoxelmoding.server.config.ServerSettings;
import com.happyuky7.openvoxelmoding.server.core.BuildInfo;
import com.happyuky7.openvoxelmoding.server.core.ModLoaderServer;
import com.happyuky7.openvoxelmoding.server.core.Placeholders;
import com.happyuky7.openvoxelmoding.server.core.ServerContext;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.Plugin;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Entry point of the ModLoader server API for other plugins (add {@code softdepend: [ModLoader]} or
 * {@code depend: [ModLoader]} to your plugin.yml and compile against the ModLoader server jar).
 *
 * <ul>
 *   <li>commands with permission, usage and Tab completion: {@link #command(Plugin, String)}</li>
 *   <li>permissions and operators: {@link com.happyuky7.openvoxelmoding.server.permissions.Permissions}</li>
 *   <li>titles, action bar and sidebar for ModLoader clients ({@link #sendTitle}, {@link #sendActionBar}, {@link #setSidebar})</li>
 *   <li>server list MOTD and max players, tab list placeholders ({@link #registerPlaceholder})</li>
 *   <li>scheduler and config short forms: {@link Tasks}, {@link Configs}</li>
 *   <li>event {@link ModdedClientJoinEvent}</li>
 * </ul>
 *
 * Text supports {@code &} color codes. Players with a vanilla client get titles as chat lines; the
 * action bar and the sidebar are ModLoader-client only.
 */
public final class ModLoader {
    private ModLoader() {}

    /** ModLoader server version, e.g. {@code 1.2.0-pre1}. */
    public static String version() { return BuildInfo.VERSION; }

    /** true when the ModLoader core plugin is enabled (safe to call from a softdepend plugin: check this first). */
    public static boolean isEnabled() { return ModLoaderServer.context() != null; }

    /** true when running on the ModLoader dedicated server (not the client's integrated server). */
    public static boolean isDedicatedServer() { return DedicatedServer.isRunning(); }

    // ---- commands -------------------------------------------------------------------------

    /** Starts a command; finish with {@link CommandBuilder#register()}. */
    public static CommandBuilder command(Plugin owner, String name) { return new CommandBuilder(owner, name); }

    /** Re-sends the list of usable commands to a ModLoader client (after changing its permissions). */
    public static void refreshCommands(Player player) { ctx().channel.refreshCommands(player); }

    // ---- ModLoader clients ----------------------------------------------------------------

    public static boolean hasModLoaderClient(Player player) { return ctx().channel.isModded(player); }

    /** ModLoader client version, or "" for a vanilla client. */
    public static String clientVersion(Player player) { return ctx().channel.version(player); }

    /** Big centered text. Times in ticks (20 = 1 s). Vanilla clients get a chat line. */
    public static void sendTitle(Player player, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        ServerContext c = ctx();
        if (c.channel.isModded(player)) c.channel.title(player, title, subtitle, fadeIn, stay, fadeOut);
        else player.sendMessage(title + (subtitle == null || subtitle.isEmpty() ? "" : " &7- &r" + subtitle));
    }

    /** Title shown for 3 seconds with short fades. */
    public static void sendTitle(Player player, String title, String subtitle) { sendTitle(player, title, subtitle, 10, 60, 10); }

    /** Text above the hotbar (ModLoader clients). Empty text clears it. */
    public static void sendActionBar(Player player, String text) { ServerContext c = ctx(); if (c.channel.isModded(player)) c.channel.actionBar(player, text); }

    /** Scoreboard-like box on the right side of the screen (ModLoader clients), up to 15 lines. Send again to update. */
    public static void setSidebar(Player player, String title, List<String> lines) {
        ServerContext c = ctx();
        if (c.channel.isModded(player)) c.channel.sidebar(player, title, lines.size() > 15 ? lines.subList(0, 15) : lines);
    }

    public static void setSidebar(Player player, String title, String... lines) { setSidebar(player, title, Arrays.asList(lines)); }

    public static void clearSidebar(Player player) { ServerContext c = ctx(); if (c.channel.isModded(player)) c.channel.sidebar(player, null, null); }

    // ---- server list / tab list -----------------------------------------------------------

    /** Server list text (two lines with {@code \n}); shown when the server runs with the ModLoader agent. Not saved. */
    public static void setMotd(String motd) { System.setProperty(ServerSettings.MOTD_PROPERTY, motd == null ? "" : motd); }

    public static String getMotd() { return System.getProperty(ServerSettings.MOTD_PROPERTY, ""); }

    /** Max players shown and enforced (0 = no ModLoader limit). Not saved; server.properties.yml wins on reload. */
    public static void setMaxPlayers(int max) { ctx().settings.overrideMaxPlayers(max); }

    public static int getMaxPlayers() { return ctx().settings.maxPlayers(); }

    /**
     * Adds a placeholder usable in the tab list, the welcome message and {@link #applyPlaceholders}:
     * {@code registerPlaceholder("kills", p -> String.valueOf(kills(p)))} makes {@code {kills}} work.
     */
    public static void registerPlaceholder(String name, Function<Player, String> value) { Placeholders.register(name, value); }

    /** Replaces {@code {player} {online} {max} {prefix} {suffix} {server} {version} {provider}} and registered placeholders. */
    public static String applyPlaceholders(String text, Player player) { return ctx().placeholders.apply(text, player); }

    // ---- world ------------------------------------------------------------------------------

    /** Saves the world now (dedicated server only). @return false if not available */
    public static boolean saveWorld() { return DedicatedServer.save(); }

    private static ServerContext ctx() {
        ServerContext c = ModLoaderServer.context();
        if (c == null) throw new IllegalStateException("The ModLoader core plugin is not enabled");
        return c;
    }
}
