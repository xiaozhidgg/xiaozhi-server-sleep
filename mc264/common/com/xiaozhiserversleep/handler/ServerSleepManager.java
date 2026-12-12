package com.xiaozhiserversleep.handler;

import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import net.minecraft.world.level.gamerules.GameRules;

/** One instance per level. Only called after both sleep thresholds pass. */
public final class ServerSleepManager {
    private ClockTimeMarker wake;

    public boolean allowVanillaFinish(ServerLevel level) {
        if (SleepConfig.getSkipMode() == SkipMode.INSTANT || !level.getGameRules().get(GameRules.ADVANCE_TIME)) {
            return true;
        }
        var clock = level.dimensionType().defaultClock().orElse(null);
        if (clock == null) return true;
        // Use the same data-driven wake-up marker as 26.4, not a hardcoded 24000-tick day.
        if (wake == null) {
            for (var timeline : level.registryAccess().lookupOrThrow(Registries.TIMELINE)) {
                if (!timeline.clock().equals(clock)) continue;
                timeline.registerTimeMarkers((key, marker) -> {
                    if (key.equals(ClockTimeMarkers.WAKE_UP_FROM_SLEEP)) wake = marker;
                });
            }
            if (wake == null) return true;
        }
        var clocks = level.clockManager();
        var state = clocks.getInstance(clock);
        long now = state.totalTicks();
        if (wake.occursAt(now)) return true;
        long remaining = wake.resolveTimeToMoveTo(now) - now;
        int step = SleepConfig.getAccelerateSpeed();
        // Leave the last step to vanilla. Account for natural advancement before next tick.
        long natural = state.isPaused() ? 0L : (long)Math.ceil(Math.max(0.0f, state.rate()));
        if (remaining <= step + natural) return true;
        clocks.addTicks(clock, step);
        return false;
    }
}
