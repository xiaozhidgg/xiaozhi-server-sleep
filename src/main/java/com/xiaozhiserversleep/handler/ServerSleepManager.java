package com.xiaozhiserversleep.handler;

import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 睡觉跳过逻辑。
 *
 * <p>设计要点：**量够之后的“跳时间 + 唤醒 + 清雨”不再由本类手写，而是交回原版**。
 * {@code ServerLevel.tick} 里那段
 * <pre>
 * if (sleepStatus.areEnoughSleeping(i) &amp;&amp; sleepStatus.areEnoughDeepSleeping(i, players)) {
 *     if (gameRules.getBoolean(RULE_DAYLIGHT)) setDayTime(下一个 24000 倍数);
 *     wakeUpAllPlayers();                       // 内含 sleepStatus.removeAllSleepers()
 *     if (gameRules.getBoolean(RULE_WEATHER_CYCLE) &amp;&amp; isRaining()) resetWeatherCycle();
 * }
 * </pre>
 * 由 {@code ServerLevelMixin} 用两个 @Redirect 把上面两个判定替换成 {@link #vanillaShouldSkip(ServerLevel)}，
 * 于是 {@code INSTANT} 直接复用原版代码（含 {@code EventHooks.onSleepFinished}、唤醒、清雨）。
 *
 * <p>{@code ACCELERATE} 仍由本类每 tick 小步推进 dayTime，但**最后一格也交给原版收尾**，
 * 保证加速结束与瞬间跳过走的是同一套唤醒/清雨逻辑。
 */
public final class ServerSleepManager {

    private static final long DAY = 24000L;
    private static final Map<ServerLevel, AccelState> ACCEL = new ConcurrentHashMap<>();
    /** 同一 tick 内三个 @Redirect 共用一次判定结果（按 gameTime 缓存，doDaylightCycle=false 也安全）。 */
    private static final Map<ServerLevel, Decision> DECISIONS = new ConcurrentHashMap<>();

    private ServerSleepManager() {}

    /** 由 mixin 的 @Redirect 调用：true = 让原版那一整块跳过逻辑照常执行。 */
    public static boolean vanillaShouldSkip(ServerLevel level) {
        long now = level.getGameTime();
        Decision cached = DECISIONS.get(level);
        if (cached != null && cached.gameTime == now) {
            return cached.value;
        }
        boolean value = computeSkip(level);
        DECISIONS.put(level, new Decision(now, value));
        return value;
    }

    private static boolean computeSkip(ServerLevel level) {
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
            // 与原版一致：只有真正“睡着（闭眼，约 100 tick）”的玩家才计数
            if (p.isSleepingLongEnough()) {
                sleeping++;
            }
        }

        if (total <= 0) {
            ACCEL.remove(level);
            return false;
        }
        int required = Math.max(1, (int) Math.ceil(total * percentage / 100.0));
        if (sleeping < required) {
            // 有人下床 -> 取消进行中的加速
            ACCEL.remove(level);
            return false;
        }

        if (mode == SkipMode.INSTANT) {
            ACCEL.remove(level);
            return true;
        }

        // ACCELERATE：还没到最后一格就自己推进；到最后一格才放行原版，由它把 dayTime 顶到黎明并唤醒
        AccelState state = ACCEL.get(level);
        long target = state != null ? state.target : nextMorning(level.getDayTime());
        return level.getDayTime() + speed >= target;
    }

    /** 每 tick 末尾调用（mixin TAIL）：只负责 ACCELERATE 的小步推进。 */
    public static void tick(ServerLevel level) {
        if (SleepConfig.SKIP_MODE.get() != SkipMode.ACCELERATE) {
            ACCEL.remove(level);
            return;
        }
        int percentage = SleepConfig.SLEEP_PERCENTAGE.get();
        int speed = SleepConfig.ACCELERATE_SPEED.get();

        int total = 0;
        int sleeping = 0;
        for (Player p : level.players()) {
            if (p.isSpectator()) {
                continue;
            }
            total++;
            if (p.isSleepingLongEnough()) {
                sleeping++;
            }
        }
        if (total <= 0) {
            ACCEL.remove(level);
            return;
        }
        int required = Math.max(1, (int) Math.ceil(total * percentage / 100.0));

        AccelState state = ACCEL.get(level);
        if (state == null) {
            if (sleeping >= required) {
                ACCEL.put(level, new AccelState(nextMorning(level.getDayTime()), required));
            }
            return;
        }
        if (sleeping < state.required) {
            ACCEL.remove(level);
            return;
        }
        long now = level.getDayTime();
        if (now + speed >= state.target) {
            // 最后一格不自己走：下一 tick 的 @Redirect 返回 true，原版 setDayTime + 唤醒 + 清雨
            return;
        }
        level.setDayTime(now + speed);
    }

    private static long nextMorning(long dayTime) {
        if (dayTime % DAY == 0) {
            return dayTime;
        }
        return ((dayTime / DAY) + 1) * DAY;
    }

    private static final class Decision {
        final long gameTime;
        final boolean value;

        Decision(long gameTime, boolean value) {
            this.gameTime = gameTime;
            this.value = value;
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
