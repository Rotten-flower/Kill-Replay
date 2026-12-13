package dev.flower.killreplay.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.flower.killreplay.client.SceneEffects;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockRenderMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void killreplay$record(BlockEntity block, float partial, PoseStack stack, MultiBufferSource buffers, CallbackInfo info) {
        if (SceneEffects.observe(block)) info.cancel();
    }
}
