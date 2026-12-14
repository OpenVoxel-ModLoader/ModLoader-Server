package com.happyuky7.openvoxelmoding.server.command;

import com.happyuky7.openvoxelmoding.server.api.Completer;
import com.happyuky7.openvoxelmoding.server.api.Completions;
import com.happyuky7.openvoxelmoding.server.net.ClientChannel;
import net.openvoxel.server.plugin.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Completers of commands made with {@link com.happyuky7.openvoxelmoding.server.api.CommandBuilder}, answered through {@code /mlcomplete}. */
public final class CommandRegistry {
    private CommandRegistry() {}

    private static final Map<String, Completer> COMPLETERS = new ConcurrentHashMap<>();

    public static void setCompleter(String command, Completer completer) {
        if (completer == null) COMPLETERS.remove(command.toLowerCase(Locale.ROOT));
        else COMPLETERS.put(command.toLowerCase(Locale.ROOT), completer);
    }

    /**
     * Suggestions for word {@code index} of {@code tokens} (token 0 = command name without '/').
     * When {@code tokens} has no word at {@code index}, the word being completed is empty.
     */
    public static List<String> complete(Player sender, ClientChannel channel, int index, String[] tokens) {
        if (index <= 0 || tokens.length == 0) return Completions.filter(tokens.length > 0 ? stripSlash(tokens[0]) : "", channel.usableCommands(sender));
        Completer c = COMPLETERS.get(stripSlash(tokens[0]).toLowerCase(Locale.ROOT));
        if (c == null) return new ArrayList<>();
        String[] args = new String[index];
        for (int i = 0; i < index; i++) args[i] = i + 1 < tokens.length ? tokens[i + 1] : "";
        try {
            List<String> out = c.complete(sender, args);
            return out == null ? new ArrayList<>() : Completions.filter(args[index - 1], out);
        } catch (Throwable error) {
            System.err.println("[ModLoader] completer for /" + tokens[0] + " failed: " + error);
            return new ArrayList<>();
        }
    }

    /** Completer that picks one per argument position (missing positions: no suggestions). */
    public static Completer byPosition(Map<Integer, Completer> positions) {
        return (sender, args) -> {
            Completer c = positions.get(args.length - 1);
            return c == null ? new ArrayList<>() : c.complete(sender, args);
        };
    }

    private static String stripSlash(String s) { return s.startsWith("/") ? s.substring(1) : s; }

    static List<String> list(String... s) { return new ArrayList<>(Arrays.asList(s)); }
}
