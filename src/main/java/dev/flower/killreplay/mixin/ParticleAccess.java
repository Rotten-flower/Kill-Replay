package dev.flower.killreplay.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Particle.class)
public interface ParticleAccess {
    @Accessor("x") double killreplay$currentX();
    @Accessor("y") double killreplay$currentY();
    @Accessor("z") double killreplay$currentZ();
    @Accessor("xo") double killreplay$x();
    @Accessor("yo") double killreplay$y();
    @Accessor("zo") double killreplay$z();
    @Accessor("rCol") float killreplay$red();
    @Accessor("gCol") float killreplay$green();
    @Accessor("bCol") float killreplay$blue();
    @Accessor("alpha") float killreplay$alpha();
    @Accessor("roll") float killreplay$roll();
    @Invoker("getLightColor") int killreplay$light(float partial);
}
