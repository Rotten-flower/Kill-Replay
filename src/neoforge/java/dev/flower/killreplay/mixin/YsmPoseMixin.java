package dev.flower.killreplay.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.flower.killreplay.client.compat.YsmAppearance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.elfmcys.yesstevemodel.OO0OOoo0ooooOoO0O0o00Ooo", remap = false)
abstract class YsmPoseMixin {
    @Inject(method = "oOo0OO0O0o000OO0O000oo0o(Lcom/elfmcys/yesstevemodel/O0OOoooOOoOo0O00O0oOoo0O;Lnet/minecraft/resources/ResourceLocation;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/elfmcys/yesstevemodel/O0OOoooOOoOo0O00O0oOoo0O;O00OOOo00Oo0OO0000oOo0oo()Lcom/elfmcys/yesstevemodel/o0ooO0ooO00oo0o00Oo00000;"),
            require = 0)
    private void killreplay$historicalPose(@Coerce Object state, ResourceLocation texture, float yaw, float partial,
                                           PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        YsmAppearance.applyRecorded(state);
    }
}
