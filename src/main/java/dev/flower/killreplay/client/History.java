package dev.flower.killreplay.client;

import dev.flower.killreplay.Settings;
import dev.flower.killreplay.network.Fatality;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;

final class History {
    private static final ArrayDeque<Map<Integer, Sample>> FRAMES = new ArrayDeque<>();
    private static final ArrayDeque<List<SoundCue>> AUDIO = new ArrayDeque<>();
    private static final List<SoundCue> PENDING_SOUNDS = new ArrayList<>();
    private static final ArrayDeque<BlockHistory.Change> BLOCKS = new ArrayDeque<>();
    private static int frame;
    private static LocalPlayer owner;

    static void clear() {
        FRAMES.clear();
        AUDIO.clear();
        PENDING_SOUNDS.clear();
        BLOCKS.clear();
        frame = 0;
        owner = null;
    }

    static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || !Settings.ENABLED.get() || !Settings.ALLOW_REPLAY.get()) {
            if (owner != null) clear();
            return;
        }
        if (player != owner) {
            clear();
            owner = player;
        }
        if (client.level == null || client.isPaused() || !player.isAlive()
                || player.isSpectator() || client.screen instanceof Scene || client.level.getLevelData().isHardcore()) return;
        List<Entity> nearby = client.level.getEntities(player, player.getBoundingBox().inflate(48),
                entity -> (entity instanceof LivingEntity || entity instanceof Projectile
                        || entity instanceof PrimedTnt || entity instanceof FallingBlockEntity)
                        && !entity.isInvisibleTo(player) && !entity.isSpectator());
        if (nearby.size() > 32) nearby.sort(Comparator.comparingDouble(entity -> player.distanceToSqr(entity)));
        Map<Integer, Sample> snapshot = new HashMap<>();
        record(snapshot, player, true);
        int poseBudget = 7;
        for (int index = 0; index < Math.min(32, nearby.size()); index++) {
            Entity entity = nearby.get(index);
            record(snapshot, entity, entity instanceof AbstractClientPlayer && poseBudget-- > 0);
        }
        FRAMES.add(snapshot);
        frame++;
        AUDIO.add(List.copyOf(PENDING_SOUNDS));
        PENDING_SOUNDS.clear();
        while (FRAMES.size() > Settings.SECONDS.get() * 20) {
            FRAMES.removeFirst();
            AUDIO.removeFirst();
        }
        while (!BLOCKS.isEmpty() && BLOCKS.getFirst().frame() <= frame - FRAMES.size() + 1) BLOCKS.removeFirst();
    }

    static void block(LocalPlayer player, BlockPos pos, BlockState before, BlockState after) {
        if (player != owner || FRAMES.isEmpty() || before == after || pos.distToCenterSqr(player.getX(), player.getY(), player.getZ()) > 48 * 48) return;
        if (BLOCKS.size() >= BlockHistory.LIMIT) BLOCKS.removeFirst();
        BLOCKS.addLast(new BlockHistory.Change(frame + 1, pos.immutable(), before, after));
    }

    static void sound(Minecraft client, SoundInstance sound) {
        if (client.player == null || client.player != owner || !client.player.isAlive() || client.isPaused()
                || PENDING_SOUNDS.size() >= 8) return;
        SoundCue cue = SoundCue.from(sound);
        if (cue != null && cue.position().distanceToSqr(owner.position()) <= 32 * 32) PENDING_SOUNDS.add(cue);
    }

    private static void record(Map<Integer, Sample> frame, Entity entity, boolean capturePose) {
        Sample last = FRAMES.isEmpty() ? null : FRAMES.getLast().get(entity.getId());
        frame.put(entity.getId(), Sample.capture(entity, last, capturePose));
    }

    static Timeline take(LocalPlayer player, Fatality death) {
        if (!death.allowReplay() || owner != player || FRAMES.size() < 8) {
            clear();
            return null;
        }
        List<Map<Integer, Sample>> frames = new ArrayList<>(FRAMES);
        List<List<SoundCue>> audio = new ArrayList<>(AUDIO);
        BlockHistory blocks = new BlockHistory(List.copyOf(BLOCKS), frame - FRAMES.size() + 1);
        clear();
        return Timeline.create(frames, audio, blocks, death);
    }
}
