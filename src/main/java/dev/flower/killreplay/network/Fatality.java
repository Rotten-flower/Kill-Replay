package dev.flower.killreplay.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.Vec3;

public record Fatality(int victim, int target, int direct, Vec3 position, Vec3 origin, String type,
                       Component cause, Component source, boolean allowReplay, List<DamageMark> damage) {
    public static Fatality capture(ServerPlayer player, DamageSource damage, boolean allowReplay, List<DamageMark> marks) {
        Entity direct = damage.getDirectEntity();
        Entity target = damage.getEntity();
        if (target == null || target == player) target = direct;
        if (direct instanceof PrimedTnt || direct instanceof FallingBlockEntity) target = direct;
        else {
            try {
                target = attacker(target, player);
            } catch (RuntimeException | LinkageError error) {
                com.mojang.logging.LogUtils.getLogger().debug("Cannot resolve replay attacker", error);
            }
        }
        Vec3 origin = damage.getSourcePosition();
        if (origin == null || origin.distanceToSqr(player.position()) > 256) origin = player.position();
        Component source = target == null || target == player ? Component.empty() : target.getDisplayName();
        return new Fatality(player.getId(), allowReplay ? id(target) : -1, allowReplay ? id(direct) : -1,
                player.position(), allowReplay ? origin : player.position(), damage.getMsgId(),
                player.getCombatTracker().getDeathMessage(), source, allowReplay, marks);
    }

    private static Entity attacker(Entity entity, ServerPlayer victim) {
        // Keep the direct impact entity in the packet even when tracking its driver or owner.
        for (int depth = 0; depth < 4 && entity != null; depth++) {
            Entity next = entity.getControllingPassenger();
            if (next == null && entity instanceof TraceableEntity traceable) next = traceable.getOwner();
            if (next == null && entity instanceof OwnableEntity owned) next = owned.getOwner();
            if (next == null || next == victim || next == entity) break;
            entity = next;
        }
        return entity;
    }

    private static int id(Entity entity) {
        return entity == null ? -1 : entity.getId();
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeInt(victim).writeInt(target).writeInt(direct);
        buffer.writeDouble(position.x).writeDouble(position.y).writeDouble(position.z);
        buffer.writeDouble(origin.x).writeDouble(origin.y).writeDouble(origin.z);
        buffer.writeUtf(type);
        Messages.write(buffer, cause);
        Messages.write(buffer, source);
        buffer.writeBoolean(allowReplay);
        buffer.writeByte(damage.size());
        for (DamageMark mark : damage) mark.write(buffer);
    }

    public static Fatality read(FriendlyByteBuf buffer) {
        int victim = buffer.readInt();
        int target = buffer.readInt();
        int direct = buffer.readInt();
        Vec3 position = point(buffer);
        Vec3 origin = point(buffer);
        String type = buffer.readUtf();
        Component cause = Messages.read(buffer);
        Component source = Messages.read(buffer);
        boolean allowReplay = buffer.readBoolean();
        int count = buffer.readUnsignedByte();
        if (count > 3) throw new IllegalArgumentException("Too many damage marks");
        List<DamageMark> marks = new ArrayList<>(count);
        for (int index = 0; index < count; index++) marks.add(DamageMark.read(buffer));
        return new Fatality(victim, target, direct, position, origin, type, cause, source, allowReplay, List.copyOf(marks));
    }

    private static Vec3 point(FriendlyByteBuf buffer) {
        return new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble());
    }
}
