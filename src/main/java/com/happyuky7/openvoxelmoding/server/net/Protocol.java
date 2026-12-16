package com.happyuky7.openvoxelmoding.server.net;

import net.openvoxel.server.api.Player;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Version and feature negotiation of the ModLoader protocol (see the package documentation for the messages).
 *
 * <p>The client announces {@code /mlhello <clientVersion> proto=<n> feat=<a>,<b>,...}; the server answers
 * {@code hello <serverVersion>} and {@code proto <n> <feature>,<feature>,...} with the negotiated version
 * (the lower of both) and the features both sides support. Clients before 1.3.0 send no {@code proto=}: they get
 * protocol 1 (the 1.2 messages) and no new features. Features are only used once both sides listed them.
 */
public final class Protocol {
    private Protocol() {}

    /**
     * Current protocol version. Bump it whenever a message is added or changed.
     * <ul>
     *   <li>1 - ModLoader 1.2: hello, cmds, gm, tab, comp, title, actionbar, sidebar, recipes, openui, /mlcraft ...</li>
     *   <li>2 - ModLoader 1.3: proto handshake, /mlinv drag|collect, /mlpick, /mlarmor + armor, /mlknown + known</li>
     * </ul>
     */
    public static final int VERSION = 2;

    /** Features this server implements. */
    public static final Set<String> FEATURES = Collections.unmodifiableSet(new LinkedHashSet<>(Arrays.asList(
            "inv.drag", "inv.collect", "inv.pick", "armor", "craft.v2")));

    private static final Map<String, Integer> VERSIONS = new ConcurrentHashMap<>();
    private static final Map<String, Set<String>> NEGOTIATED = new ConcurrentHashMap<>();

    /**
     * Handles the hello arguments after the client version ({@code proto=<n>}, {@code feat=<list>}).
     * @return the reply line {@code proto <n> <features>}
     */
    public static String negotiate(Player p, String[] args) {
        int client = 1;
        Set<String> clientFeatures = new LinkedHashSet<>();
        for (String a : args) {
            if (a.startsWith("proto=")) try { client = Integer.parseInt(a.substring(6)); } catch (NumberFormatException ignored) { }
            else if (a.startsWith("feat=")) for (String f : a.substring(5).split(",")) if (!f.isEmpty()) clientFeatures.add(f);
        }
        int version = Math.max(1, Math.min(VERSION, client));
        Set<String> common = new LinkedHashSet<>();
        if (version >= 2) for (String f : FEATURES) if (clientFeatures.contains(f)) common.add(f);
        VERSIONS.put(p.getName(), version);
        NEGOTIATED.put(p.getName(), Collections.unmodifiableSet(common));
        System.out.println("[ModLoader] protocol with " + p.getName() + ": v" + version + " (client v" + client + ", server v" + VERSION
                + "), features " + (common.isEmpty() ? "none" : String.join(",", common)));
        return "proto " + version + " " + String.join(",", common);
    }

    /** Negotiated version, 0 for a client without ModLoader. */
    public static int version(Player p) { return VERSIONS.getOrDefault(p.getName(), 0); }

    /** True when both sides agreed on {@code feature}. */
    public static boolean has(Player p, String feature) {
        Set<String> f = NEGOTIATED.get(p.getName());
        return f != null && f.contains(feature);
    }

    public static void forget(Player p) { VERSIONS.remove(p.getName()); NEGOTIATED.remove(p.getName()); }
}
