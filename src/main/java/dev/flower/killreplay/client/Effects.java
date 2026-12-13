package dev.flower.killreplay.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

interface Effects {
    Effects EMPTY = (frame, partial) -> {};
    void render(WorldFrame frame, float partial);
    default void initialize(Entity source, Entity copy) {}
    default boolean includes(BlockPos pos) { return false; }
}
