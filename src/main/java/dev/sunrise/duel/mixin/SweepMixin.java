package dev.sunrise.duel.mixin;

import dev.sunrise.duel.SunriseDuel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = Player.class, remap = false)
abstract class SweepMixin {
    // Sweep calls knockback before hurt. LivingKnockBackEvent has no attacker.
    @Group(name = "sunriseKnockback", min = 1)
    @Redirect(method = "attack", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
    private void sunrise$knockback(LivingEntity target, double strength, double x, double z) {
        if (!SunriseDuel.blocked((Player) (Object) this, target)) target.knockback(strength, x, z);
    }

    @Group(name = "sunriseKnockback", min = 1)
    @Redirect(method = "m_5706_", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;m_147240_(DDD)V"))
    private void sunrise$knockbackSrg(LivingEntity target, double strength, double x, double z) {
        if (!SunriseDuel.blocked((Player) (Object) this, target)) target.knockback(strength, x, z);
    }
}
