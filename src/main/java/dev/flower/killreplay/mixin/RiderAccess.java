package dev.flower.killreplay.mixin;

import com.google.common.collect.ImmutableList;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface RiderAccess {
    @Accessor("vehicle") void killreplay$vehicle(Entity vehicle);
    @Accessor("passengers") void killreplay$passengers(ImmutableList<Entity> passengers);
}
