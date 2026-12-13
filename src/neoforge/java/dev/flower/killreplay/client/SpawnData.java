package dev.flower.killreplay.client;

import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

final class SpawnData {
    static void initialize(Entity source, Entity copy) {
        if (!(source instanceof IEntityWithComplexSpawn from) || !(copy instanceof IEntityWithComplexSpawn to)) return;
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(256, 65536), source.level().registryAccess());
        try {
            from.writeSpawnData(buffer);
            to.readSpawnData(buffer);
        } finally {
            buffer.release();
        }
    }
}
