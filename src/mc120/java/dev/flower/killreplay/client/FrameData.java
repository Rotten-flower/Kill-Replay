package dev.flower.killreplay.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.flower.killreplay.mixin.DataAccess;
import java.util.Collection;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class FrameData {
    static Collection<SynchedEntityData.DataItem<?>> items(DataAccess access) {
        return access.killreplay$items().values();
    }

    static CompoundTag capture(BlockEntity block) { return block.getUpdateTag(); }

    static void load(BlockEntity block, CompoundTag data, ClientLevel level) { block.load(data); }

    static void vertex(VertexConsumer buffer, Matrix4f matrix, Vector3f point, float u, float v, ParticleFrame particle) {
        buffer.vertex(matrix, point.x, point.y, point.z)
                .color(particle.red(), particle.green(), particle.blue(), particle.alpha())
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(particle.light()).normal(0, 0, 1).endVertex();
    }
}
