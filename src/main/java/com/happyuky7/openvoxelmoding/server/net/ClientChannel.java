package com.happyuky7.openvoxelmoding.server.net;

import com.happyuky7.openvoxelmoding.server.permissions.Permissions;
import net.openvoxel.server.api.Player;
import net.openvoxel.server.api.VoxelServer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Control channel with ModLoader clients (the protocol, its versions and the protocol-2 messages are documented
 * in the package documentation). The game has no custom packets, so the server sends chat lines
 * starting with {@link #PREFIX} that the client hides and handles. A client announces itself with
 * {@code /mlhello <version>}, asks for completions with {@code /mlcomplete <argIndex> <tokens...>} and sends
 * {@code /mluse} on right click in the air (uses the held item: eating), {@code /mlinteract <x> <y> <z>} on right
 * click on a block (chest, crafting table, bed), {@code /mlcraft <recipeId> [times]} to craft and
 * {@code /mlpick <material> <count> [cursor|auto|<slot>]} / {@code /mlpick clear} to take items from the creative
 * inventory (creative players only).
 *
 * <p>Server → client lines (unknown ones are ignored by older clients):
 * <ul>
 *   <li>{@code hello <serverVersion>}</li>
 *   <li>{@code cmds <name>,<name>,...} commands the player may run</li>
 *   <li>{@code gm <creative|survival>}</li>
 *   <li>{@code tab <header>\t<footer>\t<shown names,...>\t<raw names,...>} (header/footer lines split by {@code \u0002})</li>
 *   <li>{@code comp <argIndex> <tokens...>\t<s1>\u0002<s2>...} answer to {@code /mlcomplete} (request echoed)</li>
 *   <li>{@code title <title>\t<subtitle>\t<fadeIn>\t<stay>\t<fadeOut>} times in ticks (20 = 1 s)</li>
 *   <li>{@code actionbar <text>} text above the hotbar (empty = clear)</li>
 *   <li>{@code sidebar <title>\t<line1>\u0002<line2>...} scoreboard on the right (no argument = hide)</li>
 *   <li>{@code recipes clear}, then {@code recipes <entry>\u0002<entry>...} (append; several lines): entry =
 *       {@code <id>\t<result>\t<count>\t<grid 2|3>\t<material>*<n>,<material>*<n>...}</li>
 *   <li>{@code openui crafting3 <x> <y> <z>} open the crafting screen with the table's recipes</li>
 *   <li>protocol 2: {@code proto <n> <features>}, {@code armor ...}, {@code known ...}</li>
 * </ul>
 */
public final class ClientChannel {
    public static final String PREFIX = "\u0001ML:";
    /** Separator of lines/entries inside one control message. */
    public static final char SEP = '\u0002';
    private final Map<String, String> modded = new ConcurrentHashMap<>();   // player name -> client version

    /** Sends one control line to a player's ModLoader client. */
    public void send(Player p, String line) { p.sendMessage(PREFIX + line); }

    public boolean isModded(Player p) { return modded.containsKey(p.getName()); }
    /** ModLoader client version of the player, or "" for a vanilla client. */
    public String version(Player p) { return modded.getOrDefault(p.getName(), ""); }
    public void markModded(Player p, String version) { modded.put(p.getName(), version == null ? "?" : version); }
    public void forget(Player p) { modded.remove(p.getName()); }

    /** Commands this player may run, for the client's Tab completion. */
    public List<String> usableCommands(Player p) {
        List<String> out = new ArrayList<>();
        for (String d : VoxelServer.getCommandManager().describeAll()) {
            String name = d.substring(1).split(" ", 2)[0];
            if (isHidden(name)) continue;
            if (Permissions.has(p, Permissions.nodeFor(name))) out.add(name);
        }
        Collections.sort(out);
        return out;
    }

    /** Internal channel commands, never listed or gated. */
    public static boolean isHidden(String command) { return command.equals("mlhello") || command.equals("mlcomplete") || command.equals("mluse")
            || command.equals("mlcraft") || command.equals("mlinteract") || command.equals("mlplace") || command.equals("mlmobloot")
            || command.equals("mlpick") || command.equals("mlarmor") || command.equals("mlinv") || command.equals("mlknown"); }

    /** Re-sends the usable command list (after op/deop or a permission change). */
    public void refreshCommands(Player p) { if (isModded(p)) send(p, "cmds " + String.join(",", usableCommands(p))); }

    public void completions(Player p, String request, Collection<String> suggestions) {
        send(p, "comp " + clean(request) + "\t" + join(suggestions));
    }

    public void title(Player p, String title, String subtitle, int fadeIn, int stay, int fadeOut) {
        send(p, "title " + clean(title) + "\t" + clean(subtitle) + "\t" + fadeIn + "\t" + stay + "\t" + fadeOut);
    }

    public void actionBar(Player p, String text) { send(p, "actionbar " + clean(text)); }

    public void sidebar(Player p, String title, List<String> lines) {
        if (title == null) { send(p, "sidebar"); return; }
        send(p, "sidebar " + clean(title) + "\t" + join(lines));
    }

    private static String join(Collection<String> items) {
        StringBuilder sb = new StringBuilder();
        for (String s : items) { if (sb.length() > 0) sb.append(SEP); sb.append(clean(s)); }
        return sb.toString();
    }

    /** Text safe inside one field: no tabs, newlines or separators. */
    public static String clean(String s) {
        return s == null ? "" : s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').replace(SEP, ' ');
    }
}
