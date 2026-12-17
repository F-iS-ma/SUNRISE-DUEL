package dev.sunrise.duel.mixin;

import dev.sunrise.duel.SunriseDuel;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = LivingEntity.class, remap = false)
abstract class EffectMixin {
    private static final String SIGNATURE = "(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z";

    @Inject(method = {"addEffect" + SIGNATURE, "m_147207_" + SIGNATURE}, at = @At("HEAD"), cancellable = true)
    private void sunrise$filterEffect(MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> ci) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL
                && SunriseDuel.blocked(source, (LivingEntity) (Object) this)) ci.setReturnValue(false);
    }
}
