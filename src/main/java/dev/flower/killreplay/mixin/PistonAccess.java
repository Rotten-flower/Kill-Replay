package dev.flower.killreplay.mixin;

import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PistonMovingBlockEntity.class)
public interface PistonAccess {
    @Accessor("progress") void killreplay$progress(float value);
    @Accessor("progressO") void killreplay$previous(float value);
}
