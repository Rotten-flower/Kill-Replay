package dev.flower.killreplay.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import dev.flower.killreplay.client.hud.OperationHints.Client;
import dev.flower.killreplay.client.Playback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void killreplay$hud(GuiGraphics graphics, float partial, CallbackInfo info) {
        Client.beginFrame();
        if (Playback.current() == null) return;
        Playback.grade(partial);
        Playback.hints();
        Client.drawRows(graphics);
        info.cancel();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void killreplay$editor(GuiGraphics graphics, float partial, CallbackInfo info) {
        Client.draw(graphics);
    }
}
