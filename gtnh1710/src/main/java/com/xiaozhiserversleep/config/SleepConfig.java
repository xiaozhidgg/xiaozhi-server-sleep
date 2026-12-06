package com.xiaozhiserversleep.config;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/** Forge 1.7.10 配置（config/xiaozhiserversleep.cfg）。 */
public final class SleepConfig {

    private static final String CATEGORY = "sleep";

    private static Configuration config;

    private static int sleepPercentage = 50;
    private static SkipMode skipMode = SkipMode.INSTANT;
    private static int accelerateSpeed = 5;
    private static boolean requireDeepSleep = true;
    private static boolean announcePercentage = true;

    private SleepConfig() {}

    public static void load(File file) {
        config = new Configuration(file);
        config.load();
        sync();
        if (config.hasChanged()) {
            config.save();
        }
    }

    /** 从 Configuration 读回内存值（命令改完后也用它刷新）。 */
    public static void sync() {
        if (config == null) {
            return;
        }
        config.addCustomCategoryComment(
                CATEGORY,
                "睡觉跳过夜晚设置 / Sleep skip settings. Percentage must be a multiple of 10.");
        sleepPercentage = config.getInt(
                "sleepPercentage",
                CATEGORY,
                50,
                10,
                100,
                "需要多少百分比的玩家睡觉才能跳过夜晚（10 的倍数，10~100）。默认 50。\n"
                        + "Percentage of non-creative players that must be asleep. Multiples of 10 only.");
        sleepPercentage = normalizePercentage(sleepPercentage);
        skipMode = SkipMode.byName(config.getString(
                "skipMode",
                CATEGORY,
                "INSTANT",
                "跳过方式 / How the night is skipped: INSTANT（直接跳到黎明）或 ACCELERATE（时间加速到黎明）。"));
        if (skipMode == null) {
            skipMode = SkipMode.INSTANT;
        }
        accelerateSpeed = config.getInt(
                "accelerateSpeed",
                CATEGORY,
                5,
                1,
                100000,
                "ACCELERATE 模式下每个服务器 tick 推进的时间刻数。越小越平滑，越大越快。默认 5。\n"
                        + "World time ticks added per server tick in ACCELERATE mode.");
        requireDeepSleep = config.getBoolean(
                "requireDeepSleep",
                CATEGORY,
                true,
                "是否只统计真正睡着（闭眼约 5 秒）的玩家。true = 与原版一致。\n"
                        + "Only count players who are fully asleep (sleep timer >= 100 ticks).");
        announcePercentage = config.getBoolean(
                "announcePercentage",
                CATEGORY,
                true,
                "是否在聊天栏提示“需要多少玩家睡觉”。\n"
                        + "Announce the required sleeping player count in chat.");
    }

    public static void save() {
        if (config == null) {
            return;
        }
        config.get(CATEGORY, "sleepPercentage", 50).set(sleepPercentage);
        config.get(CATEGORY, "skipMode", "INSTANT").set(skipMode.name());
        config.get(CATEGORY, "accelerateSpeed", 5).set(accelerateSpeed);
        config.get(CATEGORY, "requireDeepSleep", true).set(requireDeepSleep);
        config.get(CATEGORY, "announcePercentage", true).set(announcePercentage);
        config.save();
    }

    public static int normalizePercentage(int value) {
        int clamped = Math.max(10, Math.min(100, value));
        return (clamped / 10) * 10;
    }

    public static int getSleepPercentage() {
        return sleepPercentage;
    }

    public static void setSleepPercentage(int value) {
        sleepPercentage = normalizePercentage(value);
        save();
    }

    public static SkipMode getSkipMode() {
        return skipMode;
    }

    public static void setSkipMode(SkipMode mode) {
        skipMode = mode;
        save();
    }

    public static int getAccelerateSpeed() {
        return accelerateSpeed;
    }

    public static void setAccelerateSpeed(int value) {
        accelerateSpeed = Math.max(1, value);
        save();
    }

    public static boolean isRequireDeepSleep() {
        return requireDeepSleep;
    }

    public static boolean isAnnouncePercentage() {
        return announcePercentage;
    }
}
