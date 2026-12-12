package dev.flower.killreplay.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.flower.killreplay.client.Playback;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class SceneMixin {
    @Inject(method = "renderEntity", at = @At("HEAD"), cancellable = true)
    private void filter(Entity entity, double left, double bottom, double depth, float partial,
                        PoseStack pose, MultiBufferSource buffers, CallbackInfo info) {
        if (Playback.hide(entity)) info.cancel();
    }
}
