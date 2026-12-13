package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.Playback;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
abstract class HitMixin {
    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void killreplay$hit(ClientboundDamageEventPacket hit, CallbackInfo info) {
        Playback.damage(hit.entityId(), hit.sourceCauseId(), hit.sourceDirectId());
    }
}
