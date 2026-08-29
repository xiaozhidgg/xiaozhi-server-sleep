package com.xiaozhiserversleep.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Simple server config (Fabric has no ModConfigSpec). Stored in the server's
 * config/ folder as xiaozhiserversleep-server.properties.
 */
public final class SleepConfig {

    private static final String FILE_NAME = "xiaozhiserversleep-server.properties";

    private static int sleepPercentage = 50;
    private static SkipMode skipMode = SkipMode.INSTANT;
    private static int accelerateSpeed = 5;

    private SleepConfig() {}

    public static void load() {
        try {
            Path p = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
            if (Files.exists(p)) {
                Properties props = new Properties();
                try (InputStream in = Files.newInputStream(p)) {
                    props.load(in);
                }
                sleepPercentage = clampPercentage(Integer.parseInt(props.getProperty("sleepPercentage", "50")));
                SkipMode m = SkipMode.byName(props.getProperty("skipMode", "INSTANT"));
                skipMode = (m == null) ? SkipMode.INSTANT : m;
                accelerateSpeed = Math.max(1, Integer.parseInt(props.getProperty("accelerateSpeed", "5")));
            }
        } catch (IOException | NumberFormatException ignored) {
            // keep defaults
        }
        save();
    }

    public static void save() {
        try {
            Path dir = FabricLoader.getInstance().getConfigDir();
            Files.createDirectories(dir);
            Properties props = new Properties();
            props.setProperty("sleepPercentage", String.valueOf(sleepPercentage));
            props.setProperty("skipMode", skipMode.name());
            props.setProperty("accelerateSpeed", String.valueOf(accelerateSpeed));
            try (OutputStream out = Files.newOutputStream(dir.resolve(FILE_NAME))) {
                props.store(out, "XiaoZhi ServerSleep server config");
            }
        } catch (IOException ignored) { }
    }

    private static int clampPercentage(int value) {
        return Math.max(10, Math.min(100, value));
    }

    public static int getSleepPercentage() { return sleepPercentage; }
    public static SkipMode getSkipMode() { return skipMode; }
    public static int getAccelerateSpeed() { return accelerateSpeed; }

    public static void setPercentage(int value) { sleepPercentage = clampPercentage(value); save(); }
    public static void setMode(SkipMode mode) { skipMode = mode; save(); }
    public static void setSpeed(int value) { accelerateSpeed = Math.max(1, value); save(); }
}
