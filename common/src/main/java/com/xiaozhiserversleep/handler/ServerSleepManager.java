package com.xiaozhiserversleep.handler;

import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;

import java.util.List;

/** 每个主世界独立持有。只在服务器线程使用，不保存世界或玩家引用。 */
public final class ServerSleepManager {
    private static final long DAY = 24000L;
    private boolean accelerating;
    private int pendingStep;

    /** 原版已检查在床人数。达到深睡阈值即可停止遍历。 */
    public boolean allowVanillaFinish(ServerLevel level, List<ServerPlayer> players, int required) {
        for (ServerPlayer player : players) {
            if (!player.isSpectator() && player.isSleepingLongEnough() && --required == 0) {
                return planStep(level);
            }
        }
        return false;
    }

    private boolean planStep(ServerLevel level) {
        if (SleepConfig.getSkipMode() == SkipMode.INSTANT || !daylightEnabled(level)) {
            return true;
        }
        int speed = SleepConfig.getAccelerateSpeed();
        if (atLastStep(level.getDayTime(), speed)) {
            return true; // 原版负责最后一步、唤醒、清雨及其他模组的睡眠事件。
        }
        pendingStep = speed;
        return false;
    }

    /** TAIL 消费本刻计划。原版短路（在床人数不足）时也会自然取消加速。 */
    public void tick(ServerLevel level) {
        int step = pendingStep;
        pendingStep = 0;
        boolean wasAccelerating = accelerating;
        accelerating = step > 0;
        if (!wasAccelerating || !accelerating || !daylightEnabled(level)) {
            return; // 沿用首次达标只启动、下一刻才追加时间的行为。
        }
        // 两个注入点之间可能有自然走时或 /time 指令，不能越过黎明。
        long now = level.getDayTime();
        if (!atLastStep(now, step)) {
            level.setDayTime(now + step);
        }
    }

    private static boolean daylightEnabled(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
    }

    private static boolean atLastStep(long now, int step) {
        long time = Math.floorMod(now, DAY);
        return time == 0 || DAY - time <= step;
    }
}
