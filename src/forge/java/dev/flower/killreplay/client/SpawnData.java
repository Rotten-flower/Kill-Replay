package dev.flower.killreplay.client;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;

final class SpawnData {
    static void initialize(Entity source, Entity copy) {
        if (!(source instanceof IEntityAdditionalSpawnData from) || !(copy instanceof IEntityAdditionalSpawnData to)) return;
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer(256, 65536));
        try {
            from.writeSpawnData(buffer);
            to.readSpawnData(buffer);
        } finally {
            buffer.release();
        }
    }
}
