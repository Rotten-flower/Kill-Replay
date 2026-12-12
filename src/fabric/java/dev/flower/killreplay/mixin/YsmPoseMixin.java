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
@Mixin(targets = "com.elfmcys.yesstevemodel.oOOoOOO0OooOO0ooOo0OoO0o", remap = false)
abstract class YsmPoseMixin {
    @Inject(method = "OoOo0OooO0OOO0Oo00000o00(Lcom/elfmcys/yesstevemodel/ooO0ooooOo0000O00000Oo0O;Lnet/minecraft/class_2960;FFLnet/minecraft/class_4587;Lnet/minecraft/class_4597;I)V",
            at = @At(value = "INVOKE", target = "Lcom/elfmcys/yesstevemodel/ooO0ooooOo0000O00000Oo0O;oO0Oooo00oO0o000Oo0oo0O0()Lcom/elfmcys/yesstevemodel/o00oo00o000oo00o00OOooOO;"),
            require = 0)
    private void killreplay$historicalPose(@Coerce Object state, ResourceLocation texture, float yaw, float partial,
                                           PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo info) {
        YsmAppearance.applyRecorded(state);
    }
}
