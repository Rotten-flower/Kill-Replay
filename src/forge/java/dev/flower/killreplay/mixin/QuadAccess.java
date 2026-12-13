package dev.flower.killreplay.mixin;

import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(SingleQuadParticle.class)
public interface QuadAccess {
    @Invoker("getU0") float killreplay$u0();
    @Invoker("getU1") float killreplay$u1();
    @Invoker("getV0") float killreplay$v0();
    @Invoker("getV1") float killreplay$v1();
}
