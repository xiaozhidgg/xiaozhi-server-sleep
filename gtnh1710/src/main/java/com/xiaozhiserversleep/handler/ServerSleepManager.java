package com.xiaozhiserversleep.handler;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.WorldServer;

import com.xiaozhiserversleep.ServerSleepMod;
import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;

/**
 * 1.7.10 的睡觉跳过逻辑。
 *
 * <p>1.7.10 原版 {@code WorldServer.tick()} 里：
 * <pre>
 * if (this.areAllPlayersAsleep()) {
 *     if (this.getGameRules().getGameRuleBooleanValue("doDaylightCycle")) {
 *         long i = this.worldInfo.getWorldTime() + 24000L;
 *         this.worldInfo.setWorldTime(i - i % 24000L);
 *     }
 *     this.wakeAllPlayers();   // 内部会 resetRainAndThunder()
 * }
 * </pre>
 *
 * <p>本 mod 只替换 {@code areAllPlayersAsleep()} 这一个判定（{@code WorldServerMixin} 的 @Redirect），
 * 让“跳到黎明 + 唤醒 + 清雨”继续由原版执行。
 * {@code ACCELERATE} 模式则由本类每 tick 推进 worldTime，最后一格仍交给原版收尾。
 */
public final class ServerSleepManager {

    private static final long DAY = 24000L;

    /** 正在进行的加速状态：按维度存。1.7.10 服务器是单线程 tick，普通 HashMap 即可。 */
    private static final Map<Integer, AccelState> ACCEL = new HashMap<Integer, AccelState>();
    /** 同一 tick 内只算一次（判定发生在 tick 前段，结果缓存 key 用 totalWorldTime）。 */
    private static final Map<Integer, Decision> DECISIONS = new HashMap<Integer, Decision>();

    /** 一次性探针：证明 mixin 注入真的生效（正常服务器日志里只出现一次）。 */
    private static boolean hookLogged = false;

    private ServerSleepManager() {}

    /** @return true = 让原版那一整块"跳过夜晚"逻辑执行。 */
    public static boolean shouldSkip(WorldServer world) {
        if (!hookLogged) {
            hookLogged = true;
            ServerSleepMod.LOGGER.info("[ServerSleep] sleep hook active: WorldServer.tick 的睡觉判定已接管");
        }
        int dim = world.provider.dimensionId;
        long now = world.getTotalWorldTime();
        Decision cached = DECISIONS.get(Integer.valueOf(dim));
        if (cached != null && cached.gameTime == now) {
            return cached.value;
        }
        boolean value = computeSkip(world);
        DECISIONS.put(Integer.valueOf(dim), new Decision(now, value));
        return value;
    }

    private static boolean computeSkip(WorldServer world) {
        SleepCount count = countSleepers(world);
        if (count.total <= 0 || count.sleeping < count.required) {
            // 有人起床 -> 取消进行中的加速
            ACCEL.remove(Integer.valueOf(world.provider.dimensionId));
            return false;
        }

        if (SleepConfig.getSkipMode() == SkipMode.INSTANT) {
            ACCEL.remove(Integer.valueOf(world.provider.dimensionId));
            return true;
        }

        int speed = SleepConfig.getAccelerateSpeed();
        AccelState state = ACCEL.get(Integer.valueOf(world.provider.dimensionId));
        long target = state != null ? state.target : nextMorning(world.getWorldTime());
        // 最后一格交给原版：@Redirect 返回 true，原版 setWorldTime + wakeAllPlayers + 清雨
        return world.getWorldTime() + speed >= target;
    }

    /** 每个 tick 末尾调用（mixin TAIL）：只做 ACCELERATE 的小步推进。 */
    public static void tick(WorldServer world) {
        int dim = world.provider.dimensionId;
        if (SleepConfig.getSkipMode() != SkipMode.ACCELERATE) {
            ACCEL.remove(Integer.valueOf(dim));
            return;
        }

        SleepCount count = countSleepers(world);
        if (count.total <= 0) {
            ACCEL.remove(Integer.valueOf(dim));
            return;
        }

        Integer key = Integer.valueOf(dim);
        AccelState state = ACCEL.get(key);
        if (state == null) {
            if (count.sleeping >= count.required) {
                ACCEL.put(key, new AccelState(nextMorning(world.getWorldTime()), count.required));
            }
            return;
        }
        if (count.sleeping < state.required) {
            ACCEL.remove(key);
            return;
        }

        int speed = SleepConfig.getAccelerateSpeed();
        long now = world.getWorldTime();
        if (now + speed >= state.target) {
            // 不自己走最后一格，下一 tick 让原版收尾
            return;
        }
        world.getWorldInfo().setWorldTime(now + speed);
    }

    /** 统计当前维度需要多少 / 已经有多少玩家在睡。 */
    public static SleepCount countSleepers(WorldServer world) {
        int percentage = SleepConfig.getSleepPercentage();
        boolean deep = SleepConfig.isRequireDeepSleep();

        int total = 0;
        int sleeping = 0;
        for (Object obj : world.playerEntities) {
            EntityPlayer player = (EntityPlayer) obj;
            if (player == null || player.isDead || player.capabilities.isCreativeMode) {
                continue;
            }
            total++;
            if (deep ? player.isPlayerFullyAsleep() : player.isPlayerSleeping()) {
                sleeping++;
            }
        }
        int required = total <= 0 ? 0 : Math.max(1, (int) Math.ceil(total * percentage / 100.0D));
        return new SleepCount(total, sleeping, required);
    }

    private static long nextMorning(long worldTime) {
        if (worldTime % DAY == 0L) {
            return worldTime;
        }
        return ((worldTime / DAY) + 1L) * DAY;
    }

    public static final class SleepCount {

        public final int total;
        public final int sleeping;
        public final int required;

        SleepCount(int total, int sleeping, int required) {
            this.total = total;
            this.sleeping = sleeping;
            this.required = required;
        }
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
