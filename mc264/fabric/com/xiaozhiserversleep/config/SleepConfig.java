package com.xiaozhiserversleep.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

/** Fabric server settings. An invalid number must not discard unrelated settings. */
public final class SleepConfig {
    private static final System.Logger LOG = System.getLogger("xiaozhiserversleep");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir()
            .resolve("xiaozhiserversleep-server.properties");
    private static final Properties values = new Properties();
    private static boolean dirty;
    private static int sleepPercentage = 50;
    private static SkipMode skipMode = SkipMode.INSTANT;
    private static int accelerateSpeed = 5;

    private SleepConfig() {}

    public static void load() {
        if (Files.notExists(FILE)) {
            values.setProperty("sleepPercentage", "50");
            values.setProperty("skipMode", "INSTANT");
            values.setProperty("accelerateSpeed", "5");
            save();
            return;
        }
        try (InputStream in = Files.newInputStream(FILE)) {
            values.load(in);
        } catch (IOException | IllegalArgumentException ex) {
            LOG.log(System.Logger.Level.WARNING, "Cannot read " + FILE + "; keeping defaults", ex);
            return;
        }
        sleepPercentage = readInt("sleepPercentage", 50, 10, 100);
        SkipMode mode = SkipMode.byName(values.getProperty("skipMode", "INSTANT").trim());
        skipMode = mode == null ? SkipMode.INSTANT : mode;
        accelerateSpeed = readInt("accelerateSpeed", 5, 1, 100000);
    }

    private static int readInt(String key, int fallback, int min, int max) {
        String raw = values.getProperty(key);
        if (raw == null) return fallback;
        try {
            return Math.clamp(Integer.parseInt(raw.trim()), min, max);
        } catch (NumberFormatException ex) {
            LOG.log(System.Logger.Level.WARNING, "Invalid " + key + "; using " + fallback);
            return fallback;
        }
    }

    private static void update(String key, String value) {
        if (!dirty && value.equals(values.getProperty(key))) return;
        values.setProperty(key, value);
        save();
    }

    public static void save() {
        Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(tmp)) {
                values.store(out, "XiaoZhi ServerSleep server config");
            }
            try {
                Files.move(tmp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            dirty = false;
        } catch (IOException ex) {
            dirty = true;
            LOG.log(System.Logger.Level.ERROR, "Cannot save " + FILE, ex);
        }
    }

    public static int getSleepPercentage() { return sleepPercentage; }
    public static SkipMode getSkipMode() { return skipMode; }
    public static int getAccelerateSpeed() { return accelerateSpeed; }

    public static void setPercentage(int value) {
        sleepPercentage = Math.clamp(value, 10, 100);
        update("sleepPercentage", Integer.toString(sleepPercentage));
    }

    public static void setMode(SkipMode mode) {
        skipMode = mode;
        update("skipMode", mode.name());
    }

    public static void setSpeed(int value) {
        accelerateSpeed = Math.clamp(value, 1, 100000);
        update("accelerateSpeed", Integer.toString(accelerateSpeed));
    }
}
