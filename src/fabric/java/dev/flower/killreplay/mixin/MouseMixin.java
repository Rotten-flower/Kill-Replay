package dev.flower.killreplay.mixin;

import net.minecraft.client.MouseHandler;
import dev.flower.killreplay.client.hud.OperationHints.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
abstract class MouseMixin {
    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void killreplay$button(long window, int button, int action, int modifiers, CallbackInfo info) {
        if (Client.mouse(button, action)) info.cancel();
    }
}
