package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.Playback;
import dev.flower.killreplay.client.Scene;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundEngine.class)
abstract class SoundMix {
    @Inject(method = "calculateVolume(FLnet/minecraft/sounds/SoundSource;)F", at = @At("RETURN"), cancellable = true)
    private void lowerAmbience(float volume, SoundSource source, CallbackInfoReturnable<Float> info) {
        if (source != SoundSource.AMBIENT && source != SoundSource.WEATHER && source != SoundSource.NEUTRAL) return;
        Scene scene = Playback.current();
        if (scene != null) info.setReturnValue(info.getReturnValueF() * scene.ambientVolume());
    }
}
