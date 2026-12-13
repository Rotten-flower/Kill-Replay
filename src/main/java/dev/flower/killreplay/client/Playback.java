package dev.flower.killreplay.client;

import dev.flower.killreplay.KillReplay;
import dev.flower.killreplay.Settings;
import dev.flower.killreplay.client.hud.OperationHints;
import dev.flower.killreplay.network.Fatality;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;

public final class Playback {
    private static final ReplayGrade GRADE = new ReplayGrade();
    private static Fatality pending;
    private static LocalPlayer recipient;

    public static void receive(Fatality message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && message.victim() == player.getId() && Settings.ENABLED.get()) {
            pending = message;
            recipient = player;
        }
    }

    public static void logout() {
        History.clear();
        SceneEffects.clear();
        pending = null;
        recipient = null;
    }

    public static void record() {
        Scene scene = current();
        if (scene != null) scene.captureAftermath();
        else History.tick(Minecraft.getInstance());
    }

    public static void damage(int victim, int cause, int direct) {
        History.damage(victim, cause, direct);
    }

    public static boolean mute(net.minecraft.client.resources.sounds.SoundInstance sound) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread() || client.player == null || !SoundCue.eligible(sound)) return false;
        Scene scene = current();
        if (scene != null && scene.suppressLiveAudio()) return true;
        if (Settings.SOUND.get()) History.sound(client, sound);
        return false;
    }

    public static Screen opening(Screen screen) {
        if (!(screen instanceof DeathScreen) || screen instanceof Scene) return screen;
        if (pending != null && recipient == Minecraft.getInstance().player) {
            Scene next = new Scene(recipient, pending);
            pending = null;
            recipient = null;
            return next;
        }
        Scene active = current();
        return active != null && !active.sent ? active : screen;
    }

    public static Scene current() {
        Minecraft client = Minecraft.getInstance();
        return client.screen instanceof Scene scene && client.player == scene.player ? scene : null;
    }

    public static boolean hide(Entity entity) {
        Scene scene = current();
        return scene != null && scene.hidden(entity);
    }

    public static void blockChanged(ClientLevel level, BlockPos pos, BlockState before, BlockState after) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread() || client.level != level || client.player == null || before == after) return;
        Scene scene = current();
        if (scene == null) History.block(client.player, pos, before, after);
        else scene.blockChanged(pos, before, after);
    }

    public static double fov(double original) {
        Scene scene = current();
        return scene == null ? original : scene.fov(Minecraft.getInstance().options.fov().get());
    }

    public static void grade(float partial) {
        Scene scene = current();
        if (scene != null && scene.replaying() && Settings.GRADE.get() && !ShaderAccess.active()) {
            GRADE.render(Minecraft.getInstance(), partial);
        }
    }

    public static final ResourceManagerReloadListener RELOAD = GRADE::reset;

    public static void hints() {
        Scene scene = current();
        if (scene == null || scene.sent || !Settings.HINTS.get()) return;
        OperationHints.submit(KillReplay.ID + ":skip", 10, 0, List.of("key.keyboard.space"),
                Component.translatable(KillReplay.ID + ".skip"), true, 0xFFFFFFFF);
        if (scene.switchable()) {
            OperationHints.submit(KillReplay.ID + ":mode", 10, 1, scene.label(), true, 0xFFFFFFFF,
                    Minecraft.getInstance().options.keyTogglePerspective);
        }
        if (scene.damageAvailable() && !Settings.RECAP.get()) {
            OperationHints.submit(KillReplay.ID + ":damage", 10, 2, List.of("key.keyboard.left.shift"),
                    Component.translatable(KillReplay.ID + ".hold"), true, 0xFFFFFFFF);
        }
    }

    public static void draw(WorldFrame frame) {
        Scene scene = current();
        if (scene != null && !ShaderAccess.shadow()) scene.draw(frame);
    }
}
