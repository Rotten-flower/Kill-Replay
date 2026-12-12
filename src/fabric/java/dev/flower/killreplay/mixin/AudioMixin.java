package dev.flower.killreplay.mixin;

import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.resources.sounds.SoundInstance;
import dev.flower.killreplay.client.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SoundEngine.class)
abstract class AudioMixin {
    @Inject(method = "play", at = @At("HEAD"), cancellable = true)
    private void killreplay$audio(SoundInstance sound, CallbackInfo info) {
        if (Playback.mute(sound)) info.cancel();
    }
}
