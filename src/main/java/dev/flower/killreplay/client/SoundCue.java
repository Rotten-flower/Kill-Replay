package dev.flower.killreplay.client;

import dev.flower.killreplay.mixin.SoundAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

record SoundCue(ResourceLocation sound, SoundSource source, Vec3 position, float volume, float pitch,
                SoundInstance.Attenuation attenuation) {
    static boolean eligible(SoundInstance sound) {
        return sound != null && !(sound instanceof ReplaySound) && !sound.isRelative() && !sound.isLooping()
                && switch (sound.getSource()) {
                    case PLAYERS, HOSTILE, NEUTRAL, BLOCKS -> true;
                    default -> false;
                };
    }

    static SoundCue from(SoundInstance sound) {
        if (!(sound instanceof SoundAccess parameters)) return null;
        return new SoundCue(sound.getLocation(), sound.getSource(), new Vec3(sound.getX(), sound.getY(), sound.getZ()),
                parameters.killreplay$baseVolume(), parameters.killreplay$basePitch(), sound.getAttenuation());
    }

    void play(Minecraft client, float rate) {
        client.getSoundManager().play(new ReplaySound(this, rate));
    }

    private static final class ReplaySound extends SimpleSoundInstance {
        private ReplaySound(SoundCue cue, float rate) {
            super(cue.sound, cue.source, cue.volume, cue.pitch * rate, RandomSource.create(), false, 0,
                    cue.attenuation, cue.position.x, cue.position.y, cue.position.z, false);
        }
    }
}
