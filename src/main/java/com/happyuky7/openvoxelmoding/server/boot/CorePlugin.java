package com.happyuky7.openvoxelmoding.server.boot;

import com.happyuky7.openvoxelmoding.server.core.BuildInfo;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;

/**
 * Registers the ModLoader core as a normal plugin while its classes stay on the server classpath.
 *
 * <p>The core jar is on the classpath (so every plugin can use the ModLoader API: plugin class loaders
 * delegate to the server class loader). It therefore must not contain a root {@code plugin.yml}, or every
 * plugin's descriptor lookup would find it first. Instead the boot writes {@code plugins/ModLoader-core.jar}
 * holding only the descriptor ({@code META-INF/modloader/plugin.yml} of this jar); the game loads it like
 * any plugin, its main class resolves to the classpath copy, and {@code depend: [ModLoader]} works.
 */
final class CorePlugin {
    private CorePlugin() {}

    static final String STUB = "ModLoader-core.jar";

    static void install(File pluginsDir) throws Exception {
        Files.createDirectories(pluginsDir.toPath());
        retireOldCoreJars(pluginsDir);
        byte[] descriptor;
        try (InputStream in = CorePlugin.class.getResourceAsStream("/META-INF/modloader/plugin.yml")) {
            if (in == null) throw new IllegalStateException("META-INF/modloader/plugin.yml missing from the ModLoader jar");
            descriptor = new String(readAll(in), StandardCharsets.UTF_8).replace("${version}", BuildInfo.VERSION).getBytes(StandardCharsets.UTF_8);
        }
        File stub = new File(pluginsDir, STUB);
        if (stub.isFile() && java.util.Arrays.equals(descriptor, readDescriptor(stub))) return;
        File tmp = new File(pluginsDir, STUB + ".tmp");
        try (OutputStream out = Files.newOutputStream(tmp.toPath()); JarOutputStream jar = new JarOutputStream(out)) {
            jar.putNextEntry(new JarEntry("plugin.yml"));
            jar.write(descriptor);
            jar.closeEntry();
        }
        Files.move(tmp.toPath(), stub.toPath(), StandardCopyOption.REPLACE_EXISTING);
        System.out.println("[ModLoader] wrote plugins/" + STUB + " (core plugin descriptor)");
    }

    /** Older releases copied the whole core jar into plugins/: it would load a second "ModLoader". */
    private static void retireOldCoreJars(File pluginsDir) {
        File[] old = pluginsDir.listFiles((d, n) -> n.startsWith("ModLoader-v") && n.endsWith("-server.jar"));
        if (old == null) return;
        for (File f : old) {
            File to = new File(f.getPath() + ".disabled");
            if (to.exists()) to.delete();
            if (f.renameTo(to)) System.out.println("[ModLoader] disabled old core jar plugins/" + f.getName() + " (the core now runs from the classpath)");
        }
    }

    private static byte[] readDescriptor(File stub) {
        try (JarFile jar = new JarFile(stub)) {
            JarEntry e = jar.getJarEntry("plugin.yml");
            if (e == null) return null;
            try (InputStream in = jar.getInputStream(e)) { return readAll(in); }
        } catch (Exception error) { return null; }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
        return out.toByteArray();
    }
}
