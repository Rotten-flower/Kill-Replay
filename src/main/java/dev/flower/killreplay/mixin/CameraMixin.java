package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.Framing;
import dev.flower.killreplay.client.Playback;
import dev.flower.killreplay.client.Scene;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void frame(BlockGetter level, Entity entity, boolean detached, boolean reverse, float partial, CallbackInfo info) {
        Scene scene = Playback.current();
        if (scene == null) return;
        Framing.View view = scene.camera(partial);
        setPosition(view.position());
        setRotation(view.yaw(), view.pitch());
    }
}
