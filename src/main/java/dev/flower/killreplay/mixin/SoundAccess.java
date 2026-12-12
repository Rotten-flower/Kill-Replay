package dev.flower.killreplay.mixin;

import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractSoundInstance.class)
public interface SoundAccess {
    @Accessor("volume") float killreplay$baseVolume();
    @Accessor("pitch") float killreplay$basePitch();
}
