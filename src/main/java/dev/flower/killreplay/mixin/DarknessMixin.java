package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.Playback;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LightTexture.class)
abstract class DarknessMixin {
    @Inject(method = "getDarknessGamma", at = @At("HEAD"), cancellable = true)
    private void clearDarkness(float partial, CallbackInfoReturnable<Float> result) {
        if (Playback.current() != null) result.setReturnValue(0F);
    }
}
