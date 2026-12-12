package dev.flower.killreplay.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.flower.killreplay.client.Playback;
import dev.flower.killreplay.client.Scene;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class RendererMixin {
    @Inject(method = {"bobHurt", "bobView"}, at = @At("HEAD"), cancellable = true)
    private void suppress(CallbackInfo info) {
        if (Playback.current() != null) info.cancel();
    }

    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true)
    private void hands(CallbackInfo info) {
        Scene scene = Playback.current();
        if (scene == null) return;
        info.cancel();
        AbstractClientPlayer attacker = scene.hands();
        if (attacker == null || attacker.isInvisible() || Minecraft.getInstance().options.hideGui) return;
        GameRenderer renderer = (GameRenderer) (Object) this;
        var client = Minecraft.getInstance();
        var buffers = client.renderBuffers().bufferSource();
        Camera camera = renderer.getMainCamera();
        float partial = scene.partialTick();
        PoseStack pose = new PoseStack();
        int light = client.getEntityRenderDispatcher().getPackedLightCoords(attacker, partial);
        float animation = scene.animation(partial);
        renderer.resetProjectionMatrix(renderer.getProjectionMatrix(70));
        renderer.lightTexture().turnOnLightLayer();
        try {
            HandAccess hands = (HandAccess) renderer.itemInHandRenderer;
            for (InteractionHand hand : InteractionHand.values()) {
                if (attacker.isUsingItem() && hand != attacker.getUsedItemHand()) continue;
                float swing = hand == attacker.swingingArm ? attacker.getAttackAnim(animation) : 0;
                hands.killreplay$hand(attacker, animation, camera.getXRot(), hand, swing, attacker.getItemInHand(hand),
                        0, pose, buffers, light);
            }
            buffers.endBatch();
        } finally {
            renderer.lightTexture().turnOffLightLayer();
        }
    }
}
