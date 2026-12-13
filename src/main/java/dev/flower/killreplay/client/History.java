package dev.flower.killreplay.client;

import dev.flower.killreplay.Settings;
import dev.flower.killreplay.client.compat.GeoPose;
import dev.flower.killreplay.network.Fatality;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.block.state.BlockState;

final class History {
    record Frame(Map<Integer, Sample> actors, List<SoundCue> audio, Effects effects) {}
    private record Candidate(Entity entity, int priority, double distance) {}
    private static final int LIMIT = 40;
    private static final ArrayDeque<Frame> FRAMES = new ArrayDeque<>();
    private static final Map<Integer, Integer> ATTACKERS = new HashMap<>();
    private static final Set<Class<?>> FAILED = new HashSet<>();
    private static final List<SoundCue> PENDING_SOUNDS = new ArrayList<>();
    private static final ArrayDeque<BlockHistory.Change> BLOCKS = new ArrayDeque<>();
    private static int frame;
    private static int poses;
    private static LocalPlayer owner;

    static void clear() {
        FRAMES.clear();
        ATTACKERS.clear();
        FAILED.clear();
        GeoPose.clear();
        PENDING_SOUNDS.clear();
        BLOCKS.clear();
        frame = 0;
        owner = null;
    }

    static void tick(Minecraft client, Function<LocalPlayer, Effects> effects) {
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
        ATTACKERS.values().removeIf(until -> until < frame);
        Map<Integer, Sample> snapshot = new LinkedHashMap<>();
        poses = 8;
        recordGroup(snapshot, player);
        List<Candidate> nearby = new ArrayList<>();
        for (Entity entity : client.level.getEntities(player, player.getBoundingBox().inflate(48))) {
            if (snapshot.containsKey(entity.getId()) || FAILED.contains(entity.getClass())) continue;
            try {
                if (entity.isSpectator() || entity.isInvisibleTo(player) && !entity.isVehicle()) continue;
                nearby.add(new Candidate(entity, priority(entity), player.distanceToSqr(entity)));
            } catch (RuntimeException | LinkageError error) {
                failed(entity, error);
            }
        }
        nearby.sort(Comparator.comparingInt(Candidate::priority).thenComparingDouble(Candidate::distance));
        for (Candidate candidate : nearby) {
            if (snapshot.size() >= LIMIT) break;
            recordGroup(snapshot, candidate.entity());
        }
        FRAMES.add(new Frame(snapshot, List.copyOf(PENDING_SOUNDS), effects.apply(player)));
        GeoPose.track(snapshot.keySet());
        frame++;
        PENDING_SOUNDS.clear();
        while (FRAMES.size() > Settings.SECONDS.get() * 20) {
            FRAMES.removeFirst();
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

    static void damage(int victim, int cause, int direct) {
        if (owner == null || owner.getId() != victim) return;
        if (cause >= 0) ATTACKERS.put(cause, frame + 80);
        if (direct >= 0) ATTACKERS.put(direct, frame + 80);
    }

    private static int priority(Entity entity) {
        if (ATTACKERS.containsKey(entity.getId()) || entity == owner.getLastHurtByMob()) return 0;
        if (entity.isVehicle() || entity.isPassenger() || entity instanceof Player || entity instanceof Projectile
                || entity instanceof TraceableEntity && entity.getDeltaMovement().lengthSqr() > 0.01
                || entity instanceof Mob mob && (mob.isAggressive() || mob.hurtTime > 0)) return 1;
        if (entity instanceof ItemEntity || entity instanceof ExperienceOrb || entity instanceof HangingEntity
                || entity instanceof ArmorStand) return 3;
        return 2;
    }

    private static void recordGroup(Map<Integer, Sample> snapshot, Entity entity) {
        if (snapshot.containsKey(entity.getId())) return;
        try {
            if (!entity.isPassenger() && !entity.isVehicle()) {
                record(snapshot, entity);
                return;
            }
            // Reserve the rider's entire seat chain before spending slots on other passengers.
            Entity root = entity;
            int seats = 1;
            while (root.getVehicle() != null && seats < LIMIT) {
                root = root.getVehicle();
                seats++;
            }
            if (snapshot.size() + seats > LIMIT && entity != owner) return;
            Entity link = entity;
            for (int index = 0; index < seats && link != null; index++) {
                record(snapshot, link);
                link = link.getVehicle();
            }
            for (Entity rider : root.getIndirectPassengers()) {
                if (snapshot.size() >= LIMIT) break;
                if (!rider.isSpectator() && (rider.isVehicle() || !rider.isInvisibleTo(owner))) record(snapshot, rider);
            }
        } catch (RuntimeException | LinkageError error) {
            record(snapshot, entity);
            com.mojang.logging.LogUtils.getLogger().debug("Could not capture riders for {}", entity.getType(), error);
        }
    }

    private static void record(Map<Integer, Sample> snapshot, Entity entity) {
        int id = entity.getId();
        if (snapshot.size() >= LIMIT || snapshot.containsKey(id) || FAILED.contains(entity.getClass())) return;
        Sample last = FRAMES.isEmpty() ? null : FRAMES.getLast().actors.get(id);
        try {
            snapshot.put(id, Sample.capture(entity, last, entity instanceof AbstractClientPlayer && poses-- > 0));
        } catch (RuntimeException | LinkageError error) {
            failed(entity, error);
        }
    }

    private static void failed(Entity entity, Throwable error) {
        if (FAILED.add(entity.getClass())) com.mojang.logging.LogUtils.getLogger().warn("Cannot record {}", entity.getType(), error);
    }

    static Timeline take(LocalPlayer player, Fatality death) {
        if (!death.allowReplay() || owner != player || FRAMES.size() < 8) {
            clear();
            return null;
        }
        List<Frame> frames = new ArrayList<>(FRAMES);
        BlockHistory blocks = new BlockHistory(List.copyOf(BLOCKS), frame - FRAMES.size() + 1);
        clear();
        return Timeline.create(frames, blocks, death);
    }
}
