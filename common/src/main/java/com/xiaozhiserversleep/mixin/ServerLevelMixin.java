package com.xiaozhiserversleep.mixin;

import com.xiaozhiserversleep.config.SleepConfig;
import com.xiaozhiserversleep.handler.ServerSleepManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Unique private ServerSleepManager serversleep$manager;

    @Unique
    private int serversleep$ratio(int original) {
        return ((ServerLevel) (Object) this).dimension() == Level.OVERWORLD
                ? SleepConfig.getSleepPercentage() : original;
    }

    /** 复用原版缓存的在床人数。未达标时由原版短路，不遍历玩家。 */
    @ModifyArg(method = {"tick(Ljava/util/function/BooleanSupplier;)V", "announceSleepStatus()V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"),
            index = 0, require = 2)
    private int serversleep$enoughSleeping(int original) {
        return serversleep$ratio(original);
    }

    /** X/Y 中的 Y 与实际跳夜阈值一致。提示只读，不启动加速。 */
    @ModifyArg(method = "announceSleepStatus()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;sleepersNeeded(I)I"),
            index = 0)
    private int serversleep$announce(int original) {
        return serversleep$ratio(original);
    }

    @Redirect(method = "tick(Ljava/util/function/BooleanSupplier;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"))
    private boolean serversleep$enoughDeepSleeping(SleepStatus status, int original, List<ServerPlayer> players) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (level.dimension() != Level.OVERWORLD) {
            return status.areEnoughDeepSleeping(original, players);
        }
        if (serversleep$manager == null) {
            serversleep$manager = new ServerSleepManager();
        }
        int required = status.sleepersNeeded(SleepConfig.getSleepPercentage());
        return serversleep$manager.allowVanillaFinish(level, players, required);
    }

    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void serversleep$onTick(BooleanSupplier hasTime, CallbackInfo ci) {
        if (serversleep$manager != null) {
            serversleep$manager.tick((ServerLevel) (Object) this);
        }
    }
}
