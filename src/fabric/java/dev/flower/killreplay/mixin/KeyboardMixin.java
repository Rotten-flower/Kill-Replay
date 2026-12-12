package dev.flower.killreplay.mixin;

import net.minecraft.client.KeyboardHandler;
import dev.flower.killreplay.client.hud.OperationHints.Client;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardHandler.class)
abstract class KeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void killreplay$key(long window, int key, int scan, int action, int modifiers, CallbackInfo info) {
        Client.keyboard(key, scan, action);
    }
}
