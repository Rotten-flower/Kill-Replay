package dev.flower.killreplay.client;

import com.google.common.collect.ImmutableList;
import com.mojang.logging.LogUtils;
import dev.flower.killreplay.Settings;
import dev.flower.killreplay.client.compat.YsmAppearance;
import dev.flower.killreplay.mixin.DataAccess;
import dev.flower.killreplay.mixin.FallingAccess;
import dev.flower.killreplay.mixin.RiderAccess;
import dev.flower.killreplay.network.Fatality;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

final class Timeline {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final double HOLD = 0.57;
    private static final double STRETCH = 2.1;
    private final List<History.Frame> frames;
    private final Map<Integer, Entity> actors;
    private final Map<Integer, Sample> applied = new HashMap<>();
    private final Set<Integer> failedData = new HashSet<>();
    private final BlockHistory blocks;
    private final Set<Integer> visible = new HashSet<>();
    private final Fatality death;
    private final double length;
    private final double slowPart;
    private double lastTime = -1;
    private float partial;
    private int audioFrame;
    private boolean playedImpact;
    private Map<Integer, Sample> currentFrame = Map.of();
    private Map<Integer, Sample> nextFrame = Map.of();
    private boolean impact;
    private int frameIndex = -1;
    private final List<Effects> aftermath = new ArrayList<>();
    private int aftermathIndex = -1;

    private Timeline(List<History.Frame> frames, Map<Integer, Entity> actors,
                     BlockHistory blocks, Fatality death) {
        this.frames = frames;
        this.actors = actors;
        this.blocks = blocks;
        this.death = death;
        length = frames.size() / 20.0;
        slowPart = Settings.SLOW.get() ? Math.min(0.32, length * 0.3) : 0;
    }

    static Timeline create(List<History.Frame> frames, BlockHistory blocks, Fatality death) {
        Map<Integer, Entity> actors = new HashMap<>();
        Set<Integer> important = importantActors(frames, death);
        int remaining = Math.max(0, 64 - important.size());
        for (int index = frames.size() - 1; index >= 0; index--) {
            History.Frame frame = frames.get(index);
            for (var entry : frame.actors().entrySet()) {
                Sample sample = entry.getValue();
                int id = entry.getKey();
                if (actors.containsKey(id)) continue;
                if (!important.contains(id)) {
                    if (remaining == 0) continue;
                    remaining--;
                }
                try {
                    actors.put(id, cloneActor(sample.source(), frame.effects()));
                } catch (RuntimeException | LinkageError failure) {
                    actors.put(id, null);
                    warn(sample.source(), failure);
                }
            }
        }
        if (!frames.get(frames.size() - 1).actors().containsKey(death.victim()) || actors.get(death.victim()) == null) return null;
        // Keep failed IDs so the live entity cannot appear over the recorded scene.
        return new Timeline(frames, actors, blocks, death);
    }

    private static Set<Integer> importantActors(List<History.Frame> frames, Fatality death) {
        Map<Integer, Set<Integer>> vehicles = new HashMap<>();
        for (History.Frame frame : frames) {
            for (var entry : frame.actors().entrySet()) {
                for (int passenger : entry.getValue().passengers()) {
                    vehicles.computeIfAbsent(passenger, ignored -> new HashSet<>()).add(entry.getKey());
                }
            }
        }
        var pending = new ArrayDeque<>(List.of(death.victim(), death.target(), death.direct()));
        Set<Integer> important = new HashSet<>();
        while (!pending.isEmpty() && important.size() < 64) {
            int id = pending.removeFirst();
            if (id >= 0 && important.add(id)) pending.addAll(vehicles.getOrDefault(id, Set.of()));
        }
        return important;
    }

    private static void warn(Entity entity, Throwable failure) {
        LOGGER.warn("Skipping replay entity {}", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()), failure);
    }

    private static Entity cloneActor(Entity entity, Effects effects) {
        Minecraft client = Minecraft.getInstance();
        if (entity instanceof Player player) {
            RemotePlayer copy = new RemotePlayer(client.level, player.getGameProfile());
            YsmAppearance.copy(player, copy);
            return copy;
        }
        Entity copy = entity.getType().create(client.level);
        if (copy == null || copy == entity) return null;
        effects.initialize(entity, copy);
        if (!(entity.getEntityData() instanceof DataAccess)) {
            var data = entity.getEntityData().getNonDefaultValues();
            if (data != null) copy.getEntityData().assignValues(data);
        }
        if (entity instanceof FallingBlockEntity falling && copy instanceof FallingBlockEntity replica) {
            ((FallingAccess) replica).killreplay$state(falling.getBlockState());
        }
        return copy;
    }

    double impactAt() { return length + slowPart * (STRETCH - 1); }

    double duration() { return impactAt() + HOLD; }

    double untilImpact(double elapsed) { return Math.max(0, length - time(elapsed)); }

    private double time(double elapsed) {
        double realtime = Math.max(0, elapsed);
        double normal = length - slowPart;
        return slowPart == 0 || realtime <= normal ? realtime : normal + (realtime - normal) / STRETCH;
    }

    void sound(Minecraft client, double elapsed) {
        double time = time(elapsed);
        int through = Math.min((int) (time * 20), frames.size() - 1);
        audioFrame = Math.max(audioFrame, through - 2);
        while (audioFrame <= through) {
            float pitch = slowPart != 0 && audioFrame >= (length - slowPart) * 20 ? 0.83F : 1;
            for (SoundCue cue : frames.get(audioFrame++).audio()) cue.play(client, pitch);
        }
        if (!playedImpact && time >= length) {
            playedImpact = true;
            var sound = net.minecraft.resources.ResourceLocation.tryParse(death.type().startsWith("explosion")
                    ? "entity.generic.explode" : "entity.player.death");
            new SoundCue(sound, net.minecraft.sounds.SoundSource.PLAYERS, death.position(), 0.85F,
                    1, net.minecraft.client.resources.sounds.SoundInstance.Attenuation.LINEAR).play(client, 1);
        }
    }

    void seek(double elapsed) {
        if (lastTime == elapsed) return;
        lastTime = elapsed;
        double afterImpact = Math.max(0, elapsed - impactAt());
        if (elapsed >= impactAt() && !aftermath.isEmpty()) {
            aftermathIndex = Math.min((int) (afterImpact * 20), aftermath.size() - 1);
        }
        double index = Mth.clamp(time(elapsed) * 20, 0, frames.size());
        blocks.seek((int) index);
        int first = Math.min((int) index, frames.size() - 1);
        partial = (float) (index - first);
        currentFrame = frames.get(first).actors();
        impact = index >= frames.size();
        nextFrame = frames.get(Math.min(first + 1, frames.size() - 1)).actors();
        if (first != frameIndex) {
            frameIndex = first;
            restorePassengers();
        }
        visible.clear();
        for (var entry : currentFrame.entrySet()) {
            int id = entry.getKey();
            Entity actor = actors.get(id);
            if (actor == null || impact && id == death.direct() && flight()) continue;
            Sample sample = entry.getValue();
            Sample after = nextFrame.getOrDefault(id, sample);
            Vec3 endpoint = after.position();
            if (first == frames.size() - 1) {
                if (id == death.victim()) endpoint = death.position();
                else if (id == death.direct() && flight()
                        && sample.position().distanceToSqr(death.origin()) < 36) endpoint = death.origin();
            }
            Sample prior = applied.put(id, sample);
            if (!sample.data().isEmpty() && (prior == null || prior.data() != sample.data()) && !failedData.contains(id)) {
                try {
                    actor.getEntityData().assignValues(sample.data());
                } catch (RuntimeException | LinkageError error) {
                    failedData.add(id);
                    LOGGER.warn("Skipping synced replay data for {}", actor.getType(), error);
                }
            }
            try {
                sample.apply(actor, after, partial, endpoint);
            } catch (RuntimeException | LinkageError failure) {
                actors.put(id, null);
                warn(actor, failure);
                continue;
            }
            if (impact && id == death.victim() && actor instanceof LivingEntity living) {
                living.setHealth(0);
                living.tickCount = sample.age() + (int) (afterImpact * 20);
                living.setPose(Pose.STANDING);
                living.hurtTime = Math.max(0, 10 - (int) (afterImpact * 20));
                living.deathTime = Mth.clamp(1 + (int) (afterImpact * 32), 1, 20);
            }
            visible.add(id);
        }
    }

    private void restorePassengers() {
        // Only connect the detached copies. startRiding would fire live mount events.
        for (Entity actor : actors.values()) {
            if (actor instanceof RiderAccess links) {
                links.killreplay$vehicle(null);
                links.killreplay$passengers(ImmutableList.of());
            }
        }
        for (var entry : currentFrame.entrySet()) {
            if (entry.getValue().passengers().isEmpty()) continue;
            Entity vehicle = actors.get(entry.getKey());
            if (!(vehicle instanceof RiderAccess links)) continue;
            var passengers = ImmutableList.<Entity>builder();
            for (int id : entry.getValue().passengers()) {
                Entity rider = actors.get(id);
                if (rider instanceof RiderAccess passenger && currentFrame.containsKey(id) && rider != vehicle) {
                    passenger.killreplay$vehicle(vehicle);
                    passengers.add(rider);
                }
            }
            links.killreplay$passengers(passengers.build());
        }
    }

    Effects effects() {
        if (aftermathIndex >= 0) return aftermath.get(aftermathIndex);
        return frameIndex < 0 ? Effects.EMPTY : frames.get(frameIndex).effects();
    }

    float effectPartial() {
        if (aftermathIndex < 0) return partial;
        return Mth.clamp((float) ((lastTime - impactAt()) * 20 - aftermathIndex), 0, 1);
    }

    void addAftermath(Effects effects) {
        if (aftermath.size() < 12) aftermath.add(effects);
    }

    void drawActor(int id, Entity entity, Runnable render) {
        Sample sample = currentFrame.get(id);
        try {
            if (entity instanceof RemotePlayer player && sample != null && !(impact && id == death.victim())) {
                YsmAppearance.draw(player, sample.modelPose(), nextFrame.getOrDefault(id, sample).modelPose(), partial, render);
            } else if (sample != null && sample.geo() != null) {
                sample.geo().draw(entity, nextFrame.getOrDefault(id, sample).geo(), partial, render);
            } else {
                render.run();
            }
        } catch (RuntimeException | LinkageError failure) {
            actors.put(id, null);
            warn(entity, failure);
        }
    }

    Entity actor(int id) { return visible.contains(id) ? actors.get(id) : null; }

    boolean includes(int id) { return actors.containsKey(id); }

    BlockHistory blocks() { return blocks; }

    int endFrame() { return frames.size(); }

    boolean living(int id) { return actors.get(id) instanceof LivingEntity; }

    Set<Integer> visible() { return visible; }

    float partial() { return partial; }

    boolean flight() {
        Entity direct = actors.get(death.direct());
        if (direct instanceof Projectile) return true;
        return direct instanceof TraceableEntity && !(direct instanceof LivingEntity)
                && !(direct instanceof net.minecraft.world.entity.item.PrimedTnt)
                && !direct.isVehicle() && death.direct() != death.target();
    }
}
