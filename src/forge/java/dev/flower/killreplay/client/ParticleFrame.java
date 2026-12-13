package dev.flower.killreplay.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.flower.killreplay.mixin.ParticleAccess;
import dev.flower.killreplay.mixin.ParticleLayers;
import dev.flower.killreplay.mixin.QuadAccess;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.HugeExplosionParticle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

record ParticleFrame(Vec3 from, Vec3 to, float size, float roll, float red, float green, float blue,
                     float alpha, int light, float u0, float u1, float v0, float v1, boolean terrain) {
    private static final List<ParticleRenderType> LAYERS = List.of(ParticleRenderType.PARTICLE_SHEET_LIT,
            ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT, ParticleRenderType.PARTICLE_SHEET_OPAQUE,
            ParticleRenderType.TERRAIN_SHEET);

    static List<ParticleFrame> capture(Vec3 origin) {
        var layers = ((ParticleLayers) Minecraft.getInstance().particleEngine).killreplay$layers();
        List<ParticleFrame> frames = new ArrayList<>();
        for (var layer : LAYERS) {
            var queue = layers.get(layer);
            if (queue == null) continue;
            int scanned = 0;
            for (var particle : queue) {
                if (++scanned > 384) break;
                if (!(particle instanceof SingleQuadParticle quad)) continue;
                try {
                    Vec3 point = particle.getPos();
                    if (point.distanceToSqr(origin) > 32 * 32) continue;
                    if (frames.size() >= 144 && !(particle instanceof HugeExplosionParticle)) continue;
                    ParticleAccess data = (ParticleAccess) particle;
                    QuadAccess uv = (QuadAccess) quad;
                    Vec3 old = new Vec3(data.killreplay$x(), data.killreplay$y(), data.killreplay$z());
                    frames.add(new ParticleFrame(old, point, quad.getQuadSize(1), data.killreplay$roll(),
                            data.killreplay$red(), data.killreplay$green(), data.killreplay$blue(), data.killreplay$alpha(),
                            data.killreplay$light(1), uv.killreplay$u0(), uv.killreplay$u1(), uv.killreplay$v0(),
                            uv.killreplay$v1(), layer == ParticleRenderType.TERRAIN_SHEET));
                    if (frames.size() >= 160) return frames;
                } catch (RuntimeException | LinkageError ignored) {
                    // Custom particle sheets may not expose a regular sprite.
                }
            }
        }
        return frames;
    }

    void draw(WorldFrame frame, float partial) {
        Minecraft client = Minecraft.getInstance();
        Vec3 center = from.lerp(to, partial).subtract(frame.camera());
        var rotation = new Quaternionf(client.gameRenderer.getMainCamera().rotation()).rotateZ(roll);
        var atlas = terrain ? TextureAtlas.LOCATION_BLOCKS : TextureAtlas.LOCATION_PARTICLES;
        var buffer = client.renderBuffers().bufferSource().getBuffer(RenderType.entityTranslucent(atlas));
        vertex(frame, buffer, center, rotation, -size, -size, u1, v1);
        vertex(frame, buffer, center, rotation, -size, size, u1, v0);
        vertex(frame, buffer, center, rotation, size, size, u0, v0);
        vertex(frame, buffer, center, rotation, size, -size, u0, v1);
    }

    private void vertex(WorldFrame frame, VertexConsumer buffer, Vec3 center, Quaternionf rotation,
                        float x, float y, float u, float v) {
        Vector3f point = new Vector3f(x, y, 0).rotate(rotation).add((float) center.x, (float) center.y, (float) center.z);
        buffer.vertex(frame.pose().last().pose(), point.x, point.y, point.z).color(red, green, blue, alpha)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(0, 0, 1).endVertex();
    }
}
