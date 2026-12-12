package dev.flower.killreplay.mixin;

import net.minecraft.world.entity.WalkAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WalkAnimationState.class)
public interface WalkAccess {
    @Accessor("position") void killreplay$position(float value);
    @Accessor("speedOld") void killreplay$previous(float value);
}
