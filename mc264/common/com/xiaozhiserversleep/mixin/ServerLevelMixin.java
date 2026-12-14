package com.xiaozhiserversleep.mixin;

import com.xiaozhiserversleep.config.SleepConfig;
import com.xiaozhiserversleep.handler.ServerSleepManager;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Unique private ServerSleepManager serversleep$manager;

    @Unique
    private int serversleep$ratio(int vanilla) {
        return ((ServerLevel)(Object)this).dimension() == Level.OVERWORLD
            ? SleepConfig.getSleepPercentage() : vanilla;
    }

    @ModifyArg(method = {"tick(Ljava/util/function/BooleanSupplier;)V", "announceSleepStatus()V"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z"),
        index = 0, require = 2)
    private int serversleep$sleepingRatio(int original) {
        return serversleep$ratio(original);
    }

    @ModifyArg(method = "announceSleepStatus()V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;sleepersNeeded(I)I"), index = 0)
    private int serversleep$displayRatio(int original) {
        return serversleep$ratio(original);
    }

    @Redirect(method = "tick(Ljava/util/function/BooleanSupplier;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z"))
    private boolean serversleep$deep(SleepStatus status, int original, List<ServerPlayer> players) {
        ServerLevel level = (ServerLevel)(Object)this;
        if (level.dimension() != Level.OVERWORLD) return status.areEnoughDeepSleeping(original, players);
        int required = status.sleepersNeeded(SleepConfig.getSleepPercentage());
        if (!ServerSleepManager.enoughDeepSleepers(players, required)) return false;
        if (serversleep$manager == null) serversleep$manager = new ServerSleepManager();
        return serversleep$manager.allowVanillaFinish(level);
    }
}
