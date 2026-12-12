package dev.flower.killreplay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;

final class Messages {
    static void write(FriendlyByteBuf buffer, Component text) {
        buffer.writeComponent(text);
    }

    static Component read(FriendlyByteBuf buffer) {
        return buffer.readComponent();
    }
}
