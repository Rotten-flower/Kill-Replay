package dev.flower.killreplay.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import dev.flower.killreplay.client.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ScreenMixin {
    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void killreplay$screen(Screen screen, CallbackInfo info) {
        Screen next = Playback.opening(screen);
        if (next == screen) return;
        Minecraft client = (Minecraft) (Object) this;
        info.cancel();
        if (next != client.screen) client.setScreen(next);
    }
}
