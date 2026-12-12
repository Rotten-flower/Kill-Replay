package dev.flower.killreplay.mixin;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LivingEntity.class)
public interface AnimationAccess {
    @Invoker("setLivingEntityFlag") void killreplay$flag(int mask, boolean value);
    @Accessor("useItem") void killreplay$item(ItemStack stack);
    @Accessor("useItemRemaining") void killreplay$remaining(int ticks);
}
