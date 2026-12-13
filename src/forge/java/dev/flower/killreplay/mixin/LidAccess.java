package dev.flower.killreplay.mixin;

import net.minecraft.world.level.block.entity.ChestLidController;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChestLidController.class)
public interface LidAccess {
    @Accessor("openness") void killreplay$open(float value);
    @Accessor("oOpenness") void killreplay$previous(float value);
}
