package com.happyuky7.openvoxelmoding.server.core;

/** Versions of this build (keep in sync with build.gradle.kts and the start scripts). */
public final class BuildInfo {
    private BuildInfo() {}

    /** ModLoader server version. */
    public static final String VERSION = "1.2.0-pre1";
    /** Game build this server targets ({@code EngineVersion.get()} of the game jar). */
    public static final String GAME_VERSION = "0.0.8-Debug";
    /** Name of the core plugin (use it in {@code depend}/{@code softdepend}). */
    public static final String PLUGIN_NAME = "ModLoader";
}
