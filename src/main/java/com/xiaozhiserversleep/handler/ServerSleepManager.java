package com.xiaozhiserversleep.handler;

import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles the sleep-skip logic: computes the required sleeping ratio and either
 * jumps straight to morning (INSTANT) or accelerates time to morning (ACCELERATE).
 */
public final class ServerSleepManager {

    private static final long DAY = 24000L;
    private static final Map<ServerLevel, AccelState> ACCEL = new ConcurrentHashMap<>();

    private ServerSleepManager() {}

    /** Called every overworld tick (from the ServerLevel mixin). */
    public static void tick(ServerLevel level) {
        int percentage = SleepConfig.SLEEP_PERCENTAGE.get();
        SkipMode mode = SleepConfig.SKIP_MODE.get();
        int speed = SleepConfig.ACCELERATE_SPEED.get();

        int total = 0;
        int sleeping = 0;
        for (Player p : level.players()) {
            if (p.isSpectator()) {
                continue;
            }
            total++;
            // Match vanilla: only count players who have "fallen asleep" (in bed long
            // enough, ~100 ticks / closed eyes), not someone who just lied down.
            if (p.isSleepingLongEnough()) {
                sleeping++;
            }
        }

        AccelState state = ACCEL.get(level);
        if (state != null) {
            if (sleeping < state.required) {
                // someone left bed before we reached morning -> cancel acceleration
                ACCEL.remove(level);
                return;
            }
            long now = level.getDayTime();
            long remaining = state.target - now;
            if (remaining <= 0) {
                level.setDayTime(state.target);
                ACCEL.remove(level);
                wakeAll(level);
                return;
            }
            // 恒定小步进：每 tick 只推进 speed 个时间刻度（越小越平滑、越慢）。
            // 客户端昼夜渲染跟随服务端每个 tick 的「整数 dayTime」，步进过大会有台阶感。
            long next = Math.min(state.target, now + speed);
            level.setDayTime(next);
            if (next >= state.target) {
                ACCEL.remove(level);
                wakeAll(level);
            }
            return;
        }

        if (total <= 0) {
            return;
        }
        int required = Math.max(1, (int) Math.ceil(total * percentage / 100.0));
        if (sleeping < required) {
            return;
        }

        long target = nextMorning(level.getDayTime());
        if (mode == SkipMode.INSTANT) {
            level.setDayTime(target);
            wakeAll(level);
        } else {
            ACCEL.put(level, new AccelState(target, required));
        }
    }

    private static long nextMorning(long dayTime) {
        if (dayTime % DAY == 0) {
            return dayTime;
        }
        return ((dayTime / DAY) + 1) * DAY;
    }

    private static void wakeAll(ServerLevel level) {
        for (Player p : level.players()) {
            if (p instanceof ServerPlayer sp && sp.isSleeping()) {
                sp.stopSleepInBed(false, false);
            }
        }
    }

    private static final class AccelState {
        final long target;
        final int required;

        AccelState(long target, int required) {
            this.target = target;
            this.required = required;
        }
    }
}
