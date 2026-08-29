package com.xiaozhiserversleep.mixin;

import com.xiaozhiserversleep.handler.ServerSleepManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.SleepStatus;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    /**
     * Disable the vanilla auto-skip-and-wake block so that ServerSleepManager
     * fully controls when/how the night is skipped. (Returning false short-circuits
     * the {@code sleepStatus.areEnoughSleeping(...)} condition in {@code tick}.)
     */
    @Redirect(
            method = "tick(Ljava/util/function/BooleanSupplier;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/SleepStatus;areEnoughSleeping(I)Z")
    )
    private boolean serversleep$disableVanillaSkip(SleepStatus sleepStatus, int percentage) {
        return false;
    }

    /** Run our sleep-skip logic once per overworld tick, after vanilla's tick. */
    @Inject(method = "tick(Ljava/util/function/BooleanSupplier;)V", at = @At("TAIL"))
    private void serversleep$onTick(BooleanSupplier hasTime, CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (self.dimension() == Level.OVERWORLD) {
            ServerSleepManager.tick(self);
        }
    }
}
