package dev.flower.killreplay.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.flower.killreplay.mixin.DataAccess;
import java.util.Arrays;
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
        return Arrays.asList(access.killreplay$items());
    }

    static CompoundTag capture(BlockEntity block) { return block.getUpdateTag(block.getLevel().registryAccess()); }

    static void load(BlockEntity block, CompoundTag data, ClientLevel level) {
        block.loadWithComponents(data, level.registryAccess());
    }

    static void vertex(VertexConsumer buffer, Matrix4f matrix, Vector3f point, float u, float v, ParticleFrame particle) {
        buffer.addVertex(matrix, point.x, point.y, point.z)
                .setColor(particle.red(), particle.green(), particle.blue(), particle.alpha())
                .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(particle.light()).setNormal(0, 0, 1);
    }
}
