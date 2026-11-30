package com.xiaozhiserversleep.mixin;

import com.xiaozhiserversleep.handler.ServerSleepManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * 不再“短路”原版跳过，而是**把原版的判定替换成本 mod 的判定**：
 * 量够了就让原版 {@code tick} 里那段 setDayTime / wakeUpAllPlayers / resetWeatherCycle 原样执行。
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    @Unique
    private boolean serversleep$vanillaSkipAllowed() {
        ServerLevel self = (ServerLevel) (Object) this;
        return self.dimension() == Level.OVERWORLD && ServerSleepManager.vanillaShouldSkip(self);
    }

    /** 第一个条件：原版“床上睡着人数够不够” -> 换成 mod 的比例判定。 */
    @Redirect(
            method = "tick(Ljava/util/function/BooleanSupplier;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z")
    )
    private boolean serversleep$enoughSleeping(SleepStatus sleepStatus, int percentage) {
        return serversleep$vanillaSkipAllowed();
    }

    /** 第二个条件：原版“深睡人数够不够” -> 同样交给 mod 判定（否则游戏规则比例会二次拦截）。 */
    @Redirect(
            method = "tick(Ljava/util/function/BooleanSupplier;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughDeepSleeping(ILjava/util/List;)Z")
    )
    private boolean serversleep$enoughDeepSleeping(SleepStatus sleepStatus, int percentage, List<ServerPlayer> players) {
        return serversleep$vanillaSkipAllowed();
    }

    /** 屏幕上的 “skipping night” / “X/Y 玩家正在睡觉” 也按 mod 阈值显示，避免与原版规则打架。 */
    @Redirect(
            method = "announceSleepStatus()V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z")
    )
    private boolean serversleep$announce(SleepStatus sleepStatus, int percentage) {
        return serversleep$vanillaSkipAllowed();
    }

    /** ACCELERATE 的小步推进；INSTANT 已完全由原版完成，这里不做任何跳时间/唤醒。 */
    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void serversleep$onTick(BooleanSupplier hasTime, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (self.dimension() == Level.OVERWORLD) {
            ServerSleepManager.tick(self);
        }
    }
}
