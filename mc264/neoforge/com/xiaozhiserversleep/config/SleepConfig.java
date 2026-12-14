package com.xiaozhiserversleep.config;


import net.neoforged.neoforge.common.ModConfigSpec;

public final class SleepConfig {

    public static final ModConfigSpec SPEC;

    /** Sleep ratio percentage (10-100, multiples of 10). Default 50. */
    public static final ModConfigSpec.IntValue SLEEP_PERCENTAGE;

    /** How to skip: INSTANT (jump to morning) or ACCELERATE (speed time to morning). */
    public static final ModConfigSpec.ConfigValue<SkipMode> SKIP_MODE;

    /** Time ticks added per world tick in ACCELERATE mode. Default 5. */
    public static final ModConfigSpec.IntValue ACCELERATE_SPEED;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("sleep");

        SLEEP_PERCENTAGE = builder
                .comment("Percentage of overworld non-spectator players that must be asleep to skip the night.",
                        "Allowed values are multiples of 10, from 10 to 100. Default: 50.")
                .defineInRange("sleepPercentage", 50, 10, 100);

        SKIP_MODE = builder
                .comment("How the night is skipped once enough players are asleep.",
                        "INSTANT: jump straight to morning (vanilla-like).",
                        "ACCELERATE: speed time up until it reaches morning.")
                .defineEnum("skipMode", SkipMode.INSTANT);

        ACCELERATE_SPEED = builder
                .comment("Time ticks added to the overworld clock each server tick in ACCELERATE mode.",
                        "Lower = smoother (the day/night light transitions are less steppy) but slower.",
                        "Higher = faster but the light appears to step. Default: 5.")
                .defineInRange("accelerateSpeed", 5, 1, 100000);

        builder.pop();

        SPEC = builder.build();
    }

    private SleepConfig() {}

    public static int getSleepPercentage() { return SLEEP_PERCENTAGE.get(); }
    public static SkipMode getSkipMode() { return SKIP_MODE.get(); }
    public static int getAccelerateSpeed() { return ACCELERATE_SPEED.get(); }
    public static void save() { SPEC.save(); }

    public static void setPercentage(int value) {
        if (getSleepPercentage() == value) return;
        SLEEP_PERCENTAGE.set(value);
        save();
    }

    /** Set and persist the skip mode. */
    public static void setMode(SkipMode mode) {
        if (getSkipMode() == mode) return;
        SKIP_MODE.set(mode);
        save();
    }

    /** Set and persist the accelerate speed. */
    public static void setSpeed(int value) {
        if (getAccelerateSpeed() == value) return;
        ACCELERATE_SPEED.set(value);
        save();
    }
}
