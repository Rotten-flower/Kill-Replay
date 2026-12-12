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
@Mixin(targets = "com.elfmcys.yesstevemodel.OOoo0o0oO000ooO0Oo00OoOo", remap = false)
abstract class YsmPoseMixin {
    @Inject(method = "Oo0Oo0o00O00Oo0OOoOOoooo(Lcom/elfmcys/yesstevemodel/o0O0oOooOo0OoOo0oOo00O00;Lnet/minecraft/resources/ResourceLocation;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/elfmcys/yesstevemodel/o0O0oOooOo0OoOo0oOo00O00;OOOoOO000000o0o0oOooo0o0()Lcom/elfmcys/yesstevemodel/OOOO0O0O000O000000oOOO0o;"),
            require = 0)
    private void killreplay$historicalPose(@Coerce Object state, ResourceLocation texture, float yaw, float partial,
                                           PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        YsmAppearance.applyRecorded(state);
    }
}
