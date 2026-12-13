package dev.flower.killreplay.client;

import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;

final class SpawnData {
    static void initialize(Entity source, Entity copy) {
        if (source.getAddEntityPacket() instanceof ClientboundAddEntityPacket packet) {
            int id = copy.getId();
            var uuid = copy.getUUID();
            try {
                copy.recreateFromPacket(packet);
            } finally {
                copy.setId(id);
                copy.setUUID(uuid);
            }
        }
    }
}
