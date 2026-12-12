package dev.flower.killreplay.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

final class Messages {
    static void write(FriendlyByteBuf buffer, Component text) {
        ComponentSerialization.STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, text);
    }

    static Component read(FriendlyByteBuf buffer) {
        return ComponentSerialization.STREAM_CODEC.decode((RegistryFriendlyByteBuf) buffer);
    }
}
