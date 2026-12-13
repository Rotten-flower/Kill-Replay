package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.compat.GeoPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "software.bernie.geckolib.model.GeoModel", remap = false)
abstract class GeoMixin {
    @Inject(method = {"handleAnimations(Lsoftware/bernie/geckolib/core/animatable/GeoAnimatable;JLsoftware/bernie/geckolib/core/animation/AnimationState;)V",
            "handleAnimations(Lsoftware/bernie/geckolib/animatable/GeoAnimatable;JLsoftware/bernie/geckolib/animation/AnimationState;)V"},
            at = @At("RETURN"), require = 0)
    private void killreplay$pose(@Coerce Object entity, long id, @Coerce Object state, CallbackInfo info) {
        GeoPose.animated(this, entity);
    }
}
