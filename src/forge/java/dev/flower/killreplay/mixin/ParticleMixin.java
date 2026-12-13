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
    // Forge's extra overload also receives the culling frustum.
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/renderer/LightTexture;Lnet/minecraft/client/Camera;FLnet/minecraft/client/renderer/culling/Frustum;)V",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void killreplay$hideLive(CallbackInfo info) {
        Scene scene = Playback.current();
        if (scene != null && scene.hasRecordedEffects()) info.cancel();
    }
}
