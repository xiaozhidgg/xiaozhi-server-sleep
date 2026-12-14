package com.xiaozhiserversleep.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.event.config.ModConfigEvent;

public final class SleepConfig {

    public static final ForgeConfigSpec SPEC;

    /** Sleep ratio percentage (10-100, multiples of 10). Default 50. */
    public static final ForgeConfigSpec.IntValue SLEEP_PERCENTAGE;

    /** How to skip: INSTANT (jump to morning) or ACCELERATE (speed time to morning). */
    public static final ForgeConfigSpec.ConfigValue<SkipMode> SKIP_MODE;

    /** Time ticks added per world tick in ACCELERATE mode. Default 5. */
    public static final ForgeConfigSpec.IntValue ACCELERATE_SPEED;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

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
                        "Lower = smoother but slower; higher = faster. Default: 5.")
                .defineInRange("accelerateSpeed", 5, 1, 100000);

        builder.pop();

        SPEC = builder.build();
    }

    private SleepConfig() {}

    // Forge 47 auto-saves each top-level set. Batch a burst of commands so its
    // file watcher never reloads a partially updated [sleep] section mid-burst.
    private static CommentedConfig config;
    private static CommentedConfig pending;

    public static void onLoad(ModConfigEvent.Loading event) {
        if (event.getConfig().getSpec() == SPEC) {
            config = event.getConfig().getConfigData();
        }
    }

    public static void onUnload(ModConfigEvent.Unloading event) {
        if (event.getConfig().getSpec() == SPEC) {
            pending = null;
            config = null;
        }
    }

    private static CommentedConfig edit() {
        if (pending == null) {
            CommentedConfig current = config.get("sleep");
            pending = CommentedConfig.copy(current);
        }
        return pending;
    }

    public static void flush() {
        if (pending == null) return;
        config.set("sleep", pending);
        SPEC.afterReload(); // Invalidate Forge's cached ConfigValues immediately.
        pending = null;
    }

    public static int getSleepPercentage() {
        return pending == null ? SLEEP_PERCENTAGE.get() : pending.getInt("sleepPercentage");
    }

    public static SkipMode getSkipMode() {
        return pending == null ? SKIP_MODE.get() : pending.getEnum("skipMode", SkipMode.class);
    }

    public static int getAccelerateSpeed() {
        return pending == null ? ACCELERATE_SPEED.get() : pending.getInt("accelerateSpeed");
    }

    public static void setPercentage(int value) {
        if (getSleepPercentage() != value) edit().set("sleepPercentage", value);
    }

    public static void setMode(SkipMode mode) {
        if (getSkipMode() != mode) edit().set("skipMode", mode);
    }

    public static void setSpeed(int value) {
        if (getAccelerateSpeed() != value) edit().set("accelerateSpeed", value);
    }
}
