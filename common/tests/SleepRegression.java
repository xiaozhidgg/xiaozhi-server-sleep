import com.xiaozhiserversleep.config.SkipMode;
import com.xiaozhiserversleep.config.SleepConfig;
import com.xiaozhiserversleep.handler.ServerSleepManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

/** Standalone JVM tests. Fixtures live outside all six production source sets. */
public final class SleepRegression {
    private static final ServerPlayer DEEP = new ServerPlayer(false, true);
    private static final ServerPlayer AWAKE = new ServerPlayer(false, false);
    private static final ServerPlayer SPECTATOR = new ServerPlayer(true, true);
    private static final List<ServerPlayer> PLAYERS = List.of(SPECTATOR, DEEP, AWAKE);

    public static void main(String[] args) {
        if (!SleepRegression.class.desiredAssertionStatus()) throw new AssertionError("run with -ea");
        int cases = 0;
        for (int ratio = 10; ratio <= 100; ratio += 10) {
            for (int total = 0; total <= 20; total++) {
                for (int deep = 0; deep <= total; deep++) {
                    checkThreshold(ratio, total, deep);
                    cases++;
                }
            }
        }
        checkAcceleration();
        System.out.println("PASS: " + cases + " thresholds, early exit, cancellation, isolation and dawn");
    }

    private static void checkThreshold(int ratio, int total, int deep) {
        var manager = new ServerSleepManager();
        var level = new ServerLevel();
        var players = new ArrayList<ServerPlayer>();
        players.add(SPECTATOR);
        for (int i = 0; i < total; i++) players.add(i < deep ? DEEP : AWAKE);
        // SleepStatus.sleepersNeeded contract. Include spectators even when total == 0.
        int required = Math.max(1, (total * ratio + 99) / 100);
        boolean enough = total > 0 && deep * 100 >= ratio * total;
        ServerPlayer.checks = 0;
        assert manager.allowVanillaFinish(level, players, required) == enough;
        manager.tick(level);
        assert ServerPlayer.checks == (enough ? required : total);
        assert level.getDayTime() == 14000;
    }

    private static void checkAcceleration() {
        SleepConfig.mode = SkipMode.ACCELERATE;
        var manager = new ServerSleepManager();
        var level = new ServerLevel();
        ServerPlayer.checks = 0;
        assert !manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        assert level.getDayTime() == 14000;
        assert !manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        assert level.getDayTime() == 14005 && ServerPlayer.checks == 2;
        var other = new ServerSleepManager();
        var second = new ServerLevel();
        assert !other.allowVanillaFinish(second, PLAYERS, 1);
        other.tick(second);
        assert second.getDayTime() == 14000;

        // Live threshold change and a tick short-circuited by the vanilla bed count.
        assert !manager.allowVanillaFinish(level, PLAYERS, 2);
        manager.tick(level);
        assert !manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        manager.tick(level);
        assert !manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        assert level.getDayTime() == 14005;
        SleepConfig.speed = 9;
        assert !manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        assert level.getDayTime() == 14014;

        level.setDayTime(47990);
        assert !manager.allowVanillaFinish(level, PLAYERS, 1);
        level.setDayTime(47991); // natural tick before TAIL
        manager.tick(level);
        assert level.getDayTime() == 47991;
        assert manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        assert level.getDayTime() == 47991;
        level.setDayTime(48000);
        assert manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        level.setDayTime(14000);
        level.getGameRules().daylight = false;
        assert manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        assert level.getDayTime() == 14000;
        level.getGameRules().daylight = true;
        SleepConfig.speed = 100000;
        assert manager.allowVanillaFinish(level, PLAYERS, 1);
        manager.tick(level);
        assert level.getDayTime() == 14000;
    }
}
