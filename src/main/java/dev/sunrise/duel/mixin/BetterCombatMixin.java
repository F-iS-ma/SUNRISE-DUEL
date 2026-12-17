package dev.sunrise.duel.mixin;

import dev.sunrise.duel.SunriseDuel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Better Combat 1.9.0 resets invulnerableTime before AttackEntityEvent. Match
// only that handler. Other releases and servers without Better Combat can skip it.
@Pseudo
@Mixin(targets = "net.bettercombat.network.ServerNetwork", remap = false)
abstract class BetterCombatMixin {
    private static final String HANDLER = "lambda$initializeHandlers$5("
            + "Lnet/minecraft/server/level/ServerPlayer;"
            + "Lnet/bettercombat/network/Packets$C2S_AttackRequest;"
            + "Lnet/bettercombat/api/WeaponAttributes;"
            + "Lnet/bettercombat/api/WeaponAttributes$Attack;"
            + "Lnet/bettercombat/api/AttackHand;"
            + "Lnet/minecraft/server/level/ServerLevel;Z"
            + "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;)V";

    @Redirect(method = HANDLER, require = 0, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/entity/LivingEntity;f_19802_:I"))
    private static void sunrise$preserveImmunitySrg(LivingEntity target, int ticks, ServerPlayer attacker) {
        if (!SunriseDuel.blocked(attacker, target)) target.invulnerableTime = ticks;
    }

    @Redirect(method = HANDLER, require = 0, at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lnet/minecraft/world/entity/LivingEntity;invulnerableTime:I"))
    private static void sunrise$preserveImmunity(LivingEntity target, int ticks, ServerPlayer attacker) {
        if (!SunriseDuel.blocked(attacker, target)) target.invulnerableTime = ticks;
    }
}
