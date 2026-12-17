package dev.sunrise.duel.mixin;

import dev.sunrise.duel.SunriseDuel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerPlayer.class, remap = false)
abstract class DeathMixin {
    // Only the final return, never Forge's early return for a cancelled LivingDeathEvent.
    @Inject(method = {"die(Lnet/minecraft/world/damagesource/DamageSource;)V",
            "m_6667_(Lnet/minecraft/world/damagesource/DamageSource;)V"}, at = @At("TAIL"))
    private void sunrise$confirmedDeath(DamageSource source, CallbackInfo ci) {
        SunriseDuel.confirmedDeath((ServerPlayer) (Object) this);
    }
}
