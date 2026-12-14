package com.happyuky7.openvoxelmoding.server.api;

import com.happyuky7.openvoxelmoding.server.command.ItemCommands;
import net.openvoxel.engine.item.ItemStack;
import net.openvoxel.engine.item.Material;
import net.openvoxel.server.ServerItems;
import net.openvoxel.server.api.item.ItemDef;
import net.openvoxel.server.api.Player;
import net.openvoxel.server.api.Plugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Declares items once as <b>native game items</b> ({@link Material}s): the server syncs the registry and
 * the textures to every client, the item works in the real inventory, drops, chests and {@code /give}.
 * Gameplay is added by the ModLoader core from the item's tags (see {@link Builder}).
 *
 * <pre>{@code
 * ModItems items = ModItems.of(this);                       // this = your Plugin (owner of the textures)
 * items.item("ruby").texture("textures/ruby.png").maxStack(64).tags("gem").register();
 * items.item("ruby_sword").texture("textures/ruby_sword.png").weapon(8).durability(900).register();
 * items.item("ruby_pickaxe").texture("textures/ruby_pickaxe.png").tool("pickaxe", "ruby", 9).durability(900).register();
 * items.item("cheese").texture("textures/cheese.png").food(5).register();
 * }</pre>
 *
 * Textures are 16x16 PNG files inside your plugin jar (path relative to the jar root); the game serves them
 * to clients as {@code plugins/<PluginName>/<path>}. Register in {@code onEnable} (before players join).
 * With a null owner the material is registered without plugin assets (for code running next to an
 * integrated server, where the client provides the texture itself).
 */
public final class ModItems {
    private final Plugin owner;
    private final List<Material> registered = new ArrayList<>();

    private ModItems(Plugin owner) { this.owner = owner; }

    public static ModItems of(Plugin owner) { return new ModItems(owner); }

    /** Starts an item. Names: lowercase {@code a-z 0-9 _ . -}; must be unique on the server. */
    public Builder item(String name) { return new Builder(name); }

    /** Materials registered through this instance. */
    public List<Material> registered() { return Collections.unmodifiableList(registered); }

    /** Tags understood by the ModLoader core and client (read them with {@link #tagValue}). */
    public static final String TAG_FOOD = "food", TAG_DAMAGE = "damage", TAG_SPEED = "speed", TAG_ARMOR = "armor",
            TAG_SLOT = "slot", TAG_DURABILITY = "durability", TAG_KIND = "kind", TAG_TIER = "tier",
            TAG_BLOCK = "block", TAG_BASE = "base";

    /** Integer value of a {@code key:value} tag, or {@code def}. */
    public static int tagValue(Material m, String key, int def) {
        String v = tagString(m, key);
        if (v == null) return def;
        try { return Integer.parseInt(v); } catch (NumberFormatException e) { return def; }
    }

    /** Text value of a {@code key:value} tag, or null. */
    /**
     * Gives {@code count} items like {@code /give}: a new kind of item lands in a free hotbar slot,
     * stacks merge, the rest goes to the inventory and what does not fit is dropped.
     */
    public static void give(Player player, Material material, int count) {
        if (player == null || material == null) return;
        int stack = Math.max(1, material.maxStack());
        for (int left = Math.max(0, count); left > 0; left -= stack)
            ItemCommands.give(player, new ItemStack(material, Math.min(stack, left)));
    }

    public static String tagString(Material m, String key) {
        if (m == null) return null;
        String prefix = key + ":";
        for (String t : m.tags()) if (t.startsWith(prefix)) return t.substring(prefix.length());
        return null;
    }

    public final class Builder {
        private final String name;
        private String texture, model, behaviorTarget;
        private int maxStack = 64, id;
        private Material.Behavior behavior = Material.Behavior.NONE;
        private final Set<String> tags = new LinkedHashSet<>();

        private Builder(String name) {
            if (name == null || !name.matches("[a-z0-9_.\\-]+")) throw new IllegalArgumentException("bad item name: " + name);
            this.name = name;
        }

        /** 16x16 PNG inside the plugin jar, e.g. {@code textures/ruby.png}. */
        public Builder texture(String pathInJar) { texture = pathInJar; return this; }

        /** Optional block-style model inside the plugin jar. */
        public Builder model(String pathInJar) { model = pathInJar; return this; }

        /** 1..64 (default 64; tools, weapons and armor get 1 automatically). */
        public Builder maxStack(int n) { maxStack = Math.max(1, Math.min(64, n)); return this; }

        /** Fixed numeric id below 10000 (default: next free id). Only needed to keep ids stable between versions. */
        public Builder id(int fixedId) { id = fixedId; return this; }

        public Builder tags(String... t) { for (String s : t) if (s != null && !s.isEmpty()) tags.add(s.toLowerCase(Locale.ROOT)); return this; }

        /** Eaten with right click: restores {@code points} health (half hearts) and is consumed. */
        public Builder food(int points) { tags("food", TAG_KIND + ":food", TAG_FOOD + ":" + points); return this; }

        /** Melee weapon: a swing hits the player in front of you for {@code damage} health. Stack size 1. */
        public Builder weapon(int damage) { tags("weapon", TAG_DAMAGE + ":" + damage); maxStack = 1; return this; }

        /** Tool ({@code pickaxe}, {@code shovel}, {@code axe}...) with a mining speed for the client. Stack size 1. */
        public Builder tool(String kind, String tier, int speed) { tags("tool", TAG_KIND + ":" + kind, TAG_TIER + ":" + tier, TAG_SPEED + ":" + speed); maxStack = 1; return this; }

        /** Armor piece for {@code head}, {@code chest}, {@code legs} or {@code feet}. Stack size 1. */
        public Builder armor(String slot, int points) { tags("armor", TAG_SLOT + ":" + slot, TAG_ARMOR + ":" + points); maxStack = 1; return this; }

        /** Uses before it breaks (block breaks for tools, hits for weapons). Stored per stack in NBT. */
        public Builder durability(int uses) { tags(TAG_DURABILITY + ":" + Math.max(1, uses)); maxStack = 1; return this; }

        /**
         * Places a ModLoader block on right click. The game only places its own block items, so the ModLoader
         * client sends {@code /mlplace} and the server puts {@code baseBlock} carrying the code of {@code blockId}
         * (same encoding as the client's {@code BlockRegistry}); breaking it drops this item back.
         * @param blockId namespaced block id, e.g. {@code modloader:chest}
         * @param baseBlock engine block it is stored as, e.g. {@code oak_log}
         */
        public Builder placesBlock(String blockId, String baseBlock) { tags(TAG_BLOCK + ":" + blockId, TAG_BASE + ":" + baseBlock); maxStack = 64; return this; }

        /**
         * Native behavior with its target. Note: the server only places blocks from block items
         * ({@code block:<name>}, created automatically for every block type, ModLoader native blocks included);
         * a custom item with PLACE_BLOCK is not placed by the game.
         */
        public Builder behavior(Material.Behavior b, String target) { behavior = b; behaviorTarget = target; return this; }

        /** Registers the material (or returns the existing one with that name). */
        public Material register() {
            Material existing = Material.byName(name);
            if (existing != null) return existing;
            ItemDef def = ServerItems.item(name);
            if (owner != null) def.ownedBy(owner);
            if (texture != null) def.texture(texture);
            if (model != null) def.model(model);
            if (id > 0) def.id(id);
            def.maxStack(maxStack).tags(tags.toArray(new String[0]));
            if (behavior != Material.Behavior.NONE) { if (behaviorTarget != null) def.behavior(behavior, behaviorTarget); else def.behavior(behavior); }
            Material m = def.register();
            registered.add(m);
            return m;
        }
    }
}
