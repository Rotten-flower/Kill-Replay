package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.compat.GeoPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "software.bernie.geckolib.cache.object.GeoBone", remap = false)
abstract class BoneMixin implements GeoPose.Bone {}
