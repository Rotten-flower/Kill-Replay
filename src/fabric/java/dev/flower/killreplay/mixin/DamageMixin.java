package dev.flower.killreplay.mixin;

import net.minecraft.world.damagesource.CombatTracker;
import dev.flower.killreplay.KillReplay;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CombatTracker.class)
abstract class DamageMixin {
    @Shadow @Final private LivingEntity mob;

    @Inject(method = "recordDamage", at = @At("HEAD"))
    private void killreplay$damage(DamageSource source, float amount, CallbackInfo info) {
        if (mob instanceof ServerPlayer player) KillReplay.HISTORY.record(player, source, amount);
    }
}
