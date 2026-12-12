package dev.flower.killreplay.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import dev.flower.killreplay.client.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
abstract class LabelMixin {
    @Inject(method = "renderNameTag", at = @At("HEAD"), cancellable = true)
    private void killreplay$name(CallbackInfo info) {
        if (Playback.current() != null) info.cancel();
    }
}
