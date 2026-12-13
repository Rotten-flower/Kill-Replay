package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.Playback;
import dev.flower.killreplay.client.Scene;
import net.minecraft.client.particle.ParticleEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ParticleEngine.class)
abstract class ParticleMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void killreplay$hideLive(CallbackInfo info) {
        Scene scene = Playback.current();
        if (scene != null && scene.hasRecordedEffects()) info.cancel();
    }
}
