/**
 * The ModLoader server API for plugins: start with {@link com.happyuky7.openvoxelmoding.server.api.ModLoader}.
 *
 * <p>Commands with permissions and Tab completion ({@link com.happyuky7.openvoxelmoding.server.api.CommandBuilder}),
 * native items declared once ({@link com.happyuky7.openvoxelmoding.server.api.ModItems}) and their crafting
 * recipes ({@link com.happyuky7.openvoxelmoding.server.api.CraftingRecipes}), scheduled tasks
 * ({@link com.happyuky7.openvoxelmoding.server.api.Tasks}), extra YAML files ({@link com.happyuky7.openvoxelmoding.server.api.Configs})
 * and the events {@link com.happyuky7.openvoxelmoding.server.api.ModdedClientJoinEvent} and
 * {@link com.happyuky7.openvoxelmoding.server.api.PlayerMeleeEvent}. Add {@code depend: [ModLoader]} (or
 * {@code softdepend}) to your {@code plugin.yml} and compile against the ModLoader server jar.
 */
package com.happyuky7.openvoxelmoding.server.api;
