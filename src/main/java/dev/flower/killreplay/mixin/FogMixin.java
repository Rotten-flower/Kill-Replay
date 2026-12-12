package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.Playback;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
abstract class FogMixin {
    @Inject(method = "getPriorityFogFunction", at = @At("HEAD"), cancellable = true)
    private static void clearDarkness(Entity entity, float partial, CallbackInfoReturnable<?> result) {
        if (Playback.current() != null && entity instanceof LivingEntity living && living.hasEffect(MobEffects.DARKNESS)
                && !living.hasEffect(MobEffects.BLINDNESS)) result.setReturnValue(null);
    }
}
