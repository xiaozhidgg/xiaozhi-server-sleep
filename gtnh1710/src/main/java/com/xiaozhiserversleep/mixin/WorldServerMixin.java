package com.xiaozhiserversleep.mixin;

import net.minecraft.world.WorldServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.xiaozhiserversleep.handler.ServerSleepManager;

/**
 * 不改写原版的跳过流程，只替换它的判定：
 * 把 {@code WorldServer.tick()} 里的 {@code areAllPlayersAsleep()} 换成本 mod 的比例判定。
 */
@Mixin(WorldServer.class)
public abstract class WorldServerMixin {

    @Redirect(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/WorldServer;areAllPlayersAsleep()Z"))
    private boolean serversleep$areAllPlayersAsleep(WorldServer self) {
        // 只有主世界（dimensionId == 0）的时间/天气会被原版这块逻辑改动
        if (self.provider.dimensionId != 0) {
            return self.areAllPlayersAsleep();
        }
        return ServerSleepManager.shouldSkip(self);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void serversleep$onTick(CallbackInfo ci) {
        WorldServer self = (WorldServer) (Object) this;
        if (self.provider.dimensionId == 0) {
            ServerSleepManager.tick(self);
        }
    }
}
