package dev.flower.killreplay.mixin;

import net.minecraft.client.renderer.GameRenderer;
import dev.flower.killreplay.client.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
abstract class FovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void killreplay$fov(CallbackInfoReturnable<Double> result) {
        if (Playback.current() != null) result.setReturnValue(Playback.fov(result.getReturnValueD()));
    }
}
