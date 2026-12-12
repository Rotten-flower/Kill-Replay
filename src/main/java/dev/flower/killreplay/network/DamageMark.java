package dev.flower.killreplay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

public record DamageMark(Component source, float damage) {
    void write(FriendlyByteBuf buffer) {
        Messages.write(buffer, source);
        buffer.writeFloat(damage);
    }

    static DamageMark read(FriendlyByteBuf buffer) {
        return new DamageMark(Messages.read(buffer), buffer.readFloat());
    }
}
