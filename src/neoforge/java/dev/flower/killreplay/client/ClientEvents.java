package dev.flower.killreplay.client;

import dev.flower.killreplay.client.hud.OperationHints.Client;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = "killreplay", value = Dist.CLIENT)
public final class ClientEvents {
    @EventBusSubscriber(modid = "killreplay", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent event) {
            Client.register(event::register);
        }

        @SubscribeEvent
        public static void reload(RegisterClientReloadListenersEvent event) {
            event.registerReloadListener(Playback.RELOAD);
        }
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        Playback.logout();
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Client.tick();
        Playback.record();
    }

    @SubscribeEvent
    public static void opening(ScreenEvent.Opening event) {
        var next = Playback.opening(event.getNewScreen());
        if (next == event.getNewScreen()) return;
        if (next == Minecraft.getInstance().screen) event.setCanceled(true);
        else event.setNewScreen(next);
    }

    @SubscribeEvent
    public static void keyboard(InputEvent.Key event) {
        Client.keyboard(event.getKey(), event.getScanCode(), event.getAction());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void mouse(InputEvent.MouseButton.Pre event) {
        if (Client.mouse(event.getButton(), event.getAction())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void overlay(RenderGuiLayerEvent.Pre event) {
        if (Playback.current() != null && event.getName().getNamespace().equals("minecraft")) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void effects(RenderBlockScreenEffectEvent event) {
        if (Playback.current() != null) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        event.setFOV(Playback.fov(event.getFOV()));
    }

    @SubscribeEvent
    public static void labels(RenderNameTagEvent event) {
        if (Playback.current() != null) event.setCanRender(TriState.FALSE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void audio(net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) {
        if (Playback.mute(event.getSound())) event.setSound(null);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void begin(RenderGuiEvent.Pre event) {
        Client.beginFrame();
        Playback.grade(event.getPartialTick().getGameTimeDeltaPartialTick(false));
    }

    @SubscribeEvent
    public static void hints(RenderGuiEvent.Post event) {
        Playback.hints();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void finish(RenderGuiEvent.Post event) {
        Client.draw(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && Playback.current() != null) {
            Playback.draw(new WorldFrame(event.getPoseStack(), event.getCamera().getPosition()));
        }
    }
}
