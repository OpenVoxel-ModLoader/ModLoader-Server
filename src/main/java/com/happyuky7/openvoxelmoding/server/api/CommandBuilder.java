package com.happyuky7.openvoxelmoding.server.api;

import com.happyuky7.openvoxelmoding.server.command.CommandRegistry;
import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import net.openvoxel.server.plugin.CommandManager;
import net.openvoxel.server.plugin.Player;
import net.openvoxel.server.plugin.Plugin;
import net.openvoxel.server.plugin.VoxelServer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Registers a command on the native {@link CommandManager} with the usual checks done for you:
 *
 * <pre>{@code
 * ModLoader.command(this, "heal")
 *         .description("Restores health")
 *         .usage("[player]")
 *         .permission("myplugin.heal")          // checked before the executor runs (default: openvoxel.command.heal)
 *         .arg(0, Completions.players())         // Tab completion of the first argument
 *         .aliases("h")
 *         .executor((sender, args) -> { ... })
 *         .register();
 * }</pre>
 *
 * Wrong argument counts print {@code Usage: /name <usage>}; {@link #playerOnly()} rejects the console;
 * the command is listed in {@code /help} and in the ModLoader client's Tab completion only for players
 * who have the permission.
 */
public final class CommandBuilder {
    private final Plugin owner;
    private final String name;
    private String description = "", usage = "", permission;
    private final List<String> aliases = new ArrayList<>();
    private boolean playerOnly, grantByDefault;
    private int minArgs;
    private Completer completer;
    private final Map<Integer, Completer> positions = new HashMap<>();
    private CommandManager.CommandExecutor executor;

    CommandBuilder(Plugin owner, String name) {
        if (owner == null) throw new IllegalArgumentException("owner plugin is required");
        if (name == null || name.trim().isEmpty() || name.contains(" ")) throw new IllegalArgumentException("bad command name: " + name);
        this.owner = owner;
        this.name = name.trim().toLowerCase(Locale.ROOT).replaceFirst("^/", "");
    }

    /** Short help text shown by {@code /help}. */
    public CommandBuilder description(String text) { description = text == null ? "" : text; return this; }

    /** Arguments syntax, e.g. {@code "<player> [amount]"}. */
    public CommandBuilder usage(String text) { usage = text == null ? "" : text; return this; }

    /** Permission node needed to run (and see) the command. Default: {@code openvoxel.command.<name>}. */
    public CommandBuilder permission(String node) { permission = node; return this; }

    /** Everybody gets the permission unless a permission plugin says otherwise (like {@code default: true}). */
    public CommandBuilder grantByDefault() { grantByDefault = true; return this; }

    public CommandBuilder aliases(String... names) { for (String a : names) aliases.add(a.toLowerCase(Locale.ROOT)); return this; }

    /** The console cannot run it (the executor can then use the player's entity, location...). */
    public CommandBuilder playerOnly() { playerOnly = true; return this; }

    /** Fewer arguments print the usage instead of calling the executor. */
    public CommandBuilder minArgs(int count) { minArgs = Math.max(0, count); return this; }

    /** Tab completion of argument {@code index} (0 = first argument after the command). */
    public CommandBuilder arg(int index, Completer c) { positions.put(index, c); return this; }

    /** Full control over Tab completion (replaces {@link #arg}). */
    public CommandBuilder completer(Completer c) { completer = c; return this; }

    public CommandBuilder executor(CommandManager.CommandExecutor e) { executor = e; return this; }

    /** Registers the command and its aliases. Commands are removed automatically when the plugin is disabled. */
    public void register() {
        if (executor == null) throw new IllegalStateException("/" + name + " has no executor");
        String node = permission != null ? permission : Permissions.nodeFor(name);
        if (grantByDefault) Permissions.addDefault(node);
        Completer c = completer != null ? completer : positions.isEmpty() ? null : CommandRegistry.byPosition(new HashMap<>(positions));
        String shown = usage.isEmpty() ? description : description.isEmpty() ? usage : usage + " - " + description;
        CommandManager.CommandExecutor checked = (sender, args) -> {
            if (!Permissions.has(sender, node)) { sender.sendMessage("&cYou don't have permission to use /" + name + " &8(" + node + ")"); return; }
            if (playerOnly && Permissions.isConsole(sender)) { sender.sendMessage("Only players can use /" + name + "."); return; }
            if (args.length < minArgs) { sender.sendMessage("&cUsage: /" + name + (usage.isEmpty() ? "" : " " + usage)); return; }
            executor.execute(sender, args);
        };
        List<String> labels = new ArrayList<>(Arrays.asList(name));
        labels.addAll(aliases);
        for (String label : labels) {
            Permissions.registerCommand(label, node);
            VoxelServer.getCommandManager().register(label, label.equals(name) ? shown : "alias of /" + name, checked, owner);
            CommandRegistry.setCompleter(label, c);
        }
    }

    /** Sends the usage line to a player (for executors that validate arguments themselves). */
    public static void usage(Player p, String command, String usage) { p.sendMessage("&cUsage: /" + command + " " + usage); }
}
