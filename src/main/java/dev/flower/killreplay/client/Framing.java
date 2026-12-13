package dev.flower.killreplay.client;

import dev.flower.killreplay.network.Fatality;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class Framing {
    public record View(Vec3 position, float yaw, float pitch) {}

    private final Fatality death;
    private final Minecraft client = Minecraft.getInstance();
    private double startAngle = Double.NaN;
    private double projectileSide;
    private double drag;
    private double elevation;
    private Vec3 previous;
    private double lastTime;

    Framing(Fatality death) {
        this.death = death;
    }

    View opening(View eyes, double time) {
        Vec3 focus = death.position().add(0, 0.55, 0);
        Vec3 facing = Vec3.directionFromRotation(0, eyes.yaw());
        Vec3 side = facing.cross(new Vec3(0, 1, 0));
        Vec3 behind = facing.scale(-2.2).add(0, 0.95, 0);
        Vec3 right = clip(focus, focus.add(behind).add(side.scale(1.55)));
        Vec3 left = clip(focus, focus.add(behind).subtract(side.scale(1.55)));
        Vec3 destination = right.distanceToSqr(focus) > left.distanceToSqr(focus) + 0.1 ? right : left;
        double amount = ease((time - 0.15) / 0.59);
        Vec3 point = clip(eyes.position(), eyes.position().lerp(destination, amount));
        View shot = look(point, focus);
        return new View(point, Mth.rotLerp((float) amount, eyes.yaw(), shot.yaw()),
                Mth.lerp((float) amount, eyes.pitch(), shot.pitch()));
    }

    View arrive(View opening, View next, double time) {
        float amount = (float) ease((time - 0.74) / 0.42);
        Vec3 point = opening.position().lerp(next.position(), amount);
        return new View(clip(next.position(), point), Mth.rotLerp(amount, opening.yaw(), next.yaw()),
                Mth.lerp(amount, opening.pitch(), next.pitch()));
    }

    static double ease(double value) {
        double progress = Mth.clamp(value, 0, 1);
        return progress * progress * (3 - 2 * progress);
    }

    void rotate(double horizontal, double vertical) {
        drag -= horizontal * 0.012;
        elevation = Mth.clamp(elevation + vertical * 0.02, -1.3, 4);
    }

    void reset() {
        previous = null;
        startAngle = Double.NaN;
        projectileSide = 0;
        drag = elevation = 0;
    }

    View frame(String mode, Entity actor, Vec3 victim, float partial, double time) {
        return frame(mode, actor, victim, partial, time, 0);
    }

    View projectileShot(Entity actor, Entity projectile, Vec3 victim, float partial, double time, double impact, double reveal) {
        Vec3 launch = actor == null ? victim : actor.getEyePosition(partial);
        Vec3 point = projectile == null ? victim : projectile.position();
        double travel = reveal;
        if (actor != null && projectile != null) {
            Vec3 line = victim.subtract(launch);
            double distance = line.lengthSqr();
            if (distance > 4) travel = Math.max(reveal * 0.35, ease(point.subtract(launch).dot(line) / distance));
        }
        if (projectile == null) travel = 1;
        Vec3 focus = launch.lerp(point, travel).lerp(victim, 0.35 * travel * travel);
        Vec3 direction = victim.subtract(launch).multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < 0.01 && projectile != null) direction = projectile.getDeltaMovement().multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() < 0.01) direction = new Vec3(0, 0, 1);
        Vec3 side = direction.cross(new Vec3(0, 1, 0));
        if (projectileSide == 0) {
            Vec3 right = clip(focus, focus.add(side.scale(4)).add(0, 1.3, 0));
            Vec3 left = clip(focus, focus.subtract(side.scale(4)).add(0, 1.3, 0));
            projectileSide = right.distanceToSqr(focus) >= left.distanceToSqr(focus) ? 1 : -1;
        }
        double settle = ease((time - impact) / 0.45);
        Vec3 offset = side.scale(3.8 * projectileSide).subtract(direction.scale(2.2 - 1.4 * travel))
                .yRot((float) drag).add(0, 1.25 + settle * 0.25 + elevation, 0);
        return follow(focus, focus, focus.add(offset), time);
    }

    View frame(String mode, Entity actor, Vec3 victim, float partial, double time, double reveal) {
        return frame(mode, actor, victim, partial, time, reveal, null);
    }

    private static double clearance(Entity entity) {
        if (entity == null) return 0;
        Entity root = entity.getRootVehicle();
        var box = root.getBoundingBox();
        double width = Math.max(box.getXsize(), box.getZsize());
        return Mth.clamp(Math.max(width - 1.5, box.getYsize() - 2.2) * 0.8, 0, 16);
    }

    View frame(String mode, Entity actor, Vec3 victim, float partial, double time, double reveal, Entity player) {
        if (actor != null && mode.equals("eyes")) {
            return new View(actor.getEyePosition(partial), yaw(actor, partial), actor.getViewXRot(partial));
        }
        if (actor != null && mode.equals("shoulder")) {
            Vec3 eyes = actor.getEyePosition(partial);
            Vec3 forward = Vec3.directionFromRotation(actor.getViewXRot(partial), yaw(actor, partial));
            Vec3 side = forward.cross(new Vec3(0, 1, 0)).normalize();
            double extra = clearance(actor);
            Vec3 desired = eyes.subtract(forward.scale(3.1 + extra)).add(side.scale(0.8)).add(0, 0.65 + extra * 0.35, 0);
            return look(clip(eyes, desired), eyes.add(forward.scale(5)));
        }
        boolean follow = actor != null && !mode.equals("victim");
        double extra = Math.max(clearance(player), follow ? clearance(actor) : 0);
        if (follow && actor.isPassenger()) actor = actor.getRootVehicle();
        Vec3 focus = follow ? actor.getPosition(partial).add(0, actor.getBbHeight() * 0.57, 0) : victim;
        if (!follow && death.type().startsWith("explosion")) focus = focus.lerp(death.origin(), 0.45);
        if (!follow && death.type().equals("outOfWorld")) {
            focus = new Vec3(focus.x, Math.max(focus.y, client.level.getMinBuildHeight() + 1), focus.z);
            victim = focus.add(0, -5, 0);
        }
        if (!follow && (death.type().equals("lava") || death.type().equals("drown"))) {
            for (int step = 0; step < 10 && !client.level.getFluidState(BlockPos.containing(focus)).isEmpty(); step++) {
                focus = focus.add(0, 1, 0);
            }
        }
        Vec3 separation = victim.subtract(focus);
        double distance = separation.length();
        Vec3 aim = focus.add(separation.scale(Math.min(0.44, (2.1 + reveal * 5) / Math.max(distance, 0.01))));
        double radius = 3.5 + Math.min(3.5, distance * 0.48) + Math.min(0.6, time * 0.16);
        boolean high = !follow && (death.type().equals("fall") || death.type().equals("outOfWorld"));
        double height = (high ? 5.4 : 1.55) + elevation + extra * 0.45;
        radius += extra;
        radius += Math.min(3, distance * 0.18) * reveal;
        if (Double.isNaN(startAngle)) {
            double best = -Double.MAX_VALUE;
            double axis = Math.atan2(separation.z, separation.x);
            for (int index = 0; index < 12; index++) {
                double angle = axis + Math.PI * index / 6;
                Vec3 option = clip(focus, offset(aim, angle, radius, height));
                double score = Math.min(radius, option.distanceTo(focus)) - Math.abs(Math.cos(angle - axis)) * 2;
                if (blocked(option, victim)) score -= 3;
                if (score > best) {
                    startAngle = angle;
                    best = score;
                }
            }
        }
        Vec3 desired = offset(aim, startAngle + time * 0.18 + drag, radius, height);
        return follow(focus, aim, desired, time);
    }

    private View follow(Vec3 focus, Vec3 aim, Vec3 desired, double time) {
        if (previous != null && previous.distanceToSqr(desired) < 100) {
            desired = previous.lerp(desired, 1 - Math.exp(-9 * Math.max(0, time - lastTime)));
        }
        lastTime = time;
        previous = clip(focus, desired);
        return look(previous, aim);
    }

    private static Vec3 offset(Vec3 center, double angle, double radius, double height) {
        return center.add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
    }

    private static float yaw(Entity actor, float partial) {
        return actor instanceof Mob mob ? Mth.rotLerp(partial, mob.yHeadRotO, mob.yHeadRot) : actor.getViewYRot(partial);
    }

    static View look(Vec3 point, Vec3 target) {
        Vec3 delta = target.subtract(point);
        return new View(point, (float) Math.toDegrees(Math.atan2(-delta.x, delta.z)),
                (float) -Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())));
    }

    private HitResult ray(Vec3 from, Vec3 to) {
        return client.level.clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, client.player));
    }

    private boolean blocked(Vec3 from, Vec3 to) {
        return ray(from, to).getType() != HitResult.Type.MISS;
    }

    Vec3 clip(Vec3 from, Vec3 to) {
        HitResult hit = ray(from, to);
        if (hit.getType() == HitResult.Type.MISS) return to;
        return from.add(to.subtract(from).normalize().scale(Math.max(0, from.distanceTo(hit.getLocation()) - 0.3)));
    }
}
