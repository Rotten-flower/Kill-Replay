package dev.flower.killreplay.client;

import dev.flower.killreplay.KillReplay;
import dev.flower.killreplay.client.hud.OperationHints.Client;
import dev.flower.killreplay.network.Fatality;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

public final class ClientEvents implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Client.register(KeyBindingHelper::registerKeyBinding);
        ClientPlayNetworking.registerGlobalReceiver(KillReplay.SCENE, (client, listener, buffer, sender) -> {
            Fatality message = Fatality.read(buffer);
            client.execute(() -> {
                if (client.getConnection() == listener) Playback.receive(message);
            });
        });
        ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(Playback::logout));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Client.tick();
            Playback.record();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (Playback.current() != null) Playback.draw(new WorldFrame(context.matrixStack(), context.camera().getPosition()));
        });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public ResourceLocation getFabricId() { return new ResourceLocation(KillReplay.ID, "grade"); }
            @Override public void onResourceManagerReload(ResourceManager resources) { Playback.RELOAD.onResourceManagerReload(resources); }
        });
    }
}
