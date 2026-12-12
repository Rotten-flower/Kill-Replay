package dev.flower.killreplay.client;

import dev.flower.killreplay.client.compat.YsmAppearance;
import dev.flower.killreplay.mixin.AnimationAccess;
import dev.flower.killreplay.mixin.WalkAccess;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

record Sample(Entity source, Vec3 position, Vec3 velocity, float yaw, float pitch, int age, Pose pose,
              int fuse, Motion motion, YsmAppearance.Pose modelPose) {
    private static final EquipmentSlot[] SLOTS = EquipmentSlot.values();

    record Motion(float head, float body, float swing, InteractionHand arm, float stride, float speed,
                  int hurt, int death, boolean aggressive, boolean crouch, InteractionHand use, int remaining,
                  ItemStack[] equipment) {}

    static Sample capture(Entity entity, Sample previous, boolean capturePose) {
        Motion motion = null;
        if (entity instanceof LivingEntity living) {
            ItemStack[] equipment = previous != null && previous.motion != null ? previous.motion.equipment : null;
            motion = new Motion(living.yHeadRot, living.yBodyRot, living.attackAnim, living.swingingArm,
                    living.walkAnimation.position(), living.walkAnimation.speed(), living.hurtTime, living.deathTime,
                    living instanceof Mob mob && mob.isAggressive(), living.isShiftKeyDown(),
                    living.isUsingItem() ? living.getUsedItemHand() : null, living.getUseItemRemainingTicks(),
                    equipment(living, equipment));
        }
        YsmAppearance.Pose model = capturePose && entity instanceof AbstractClientPlayer player
                ? YsmAppearance.capture(player, previous == null ? null : previous.modelPose) : null;
        return new Sample(entity, entity.position(), entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(),
                entity.tickCount, entity.getPose(), entity instanceof PrimedTnt tnt ? tnt.getFuse() : 0, motion, model);
    }

    private static ItemStack[] equipment(LivingEntity living, ItemStack[] previous) {
        ItemStack[] result = previous;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack item = living.getItemBySlot(slot);
            if (previous != null && ItemStack.matches(item, previous[slot.ordinal()])) continue;
            if (result == previous) result = previous == null ? new ItemStack[SLOTS.length] : previous.clone();
            result[slot.ordinal()] = item.copy();
        }
        return result;
    }

    void apply(Entity copy, Sample next, float partial, Vec3 end) {
        copy.setPose(pose);
        copy.setPos(position.distanceToSqr(end) > 400 ? position : position.lerp(end, partial));
        copy.setDeltaMovement(velocity);
        copy.setYRot(Mth.rotLerp(partial, yaw, next.yaw));
        copy.setXRot(Mth.lerp(partial, pitch, next.pitch));
        copy.setOldPosAndRot();
        copy.tickCount = age;
        if (copy instanceof PrimedTnt tnt) tnt.setFuse(fuse);
        if (!(copy instanceof LivingEntity living) || motion == null) return;
        Motion after = next.motion == null ? motion : next.motion;
        living.yHeadRot = living.yHeadRotO = Mth.rotLerp(partial, motion.head, after.head);
        living.yBodyRot = living.yBodyRotO = Mth.rotLerp(partial, motion.body, after.body);
        living.oAttackAnim = motion.swing;
        living.attackAnim = after.swing;
        living.swingingArm = motion.arm;
        living.swinging = motion.swing > 0;
        living.hurtTime = motion.hurt;
        living.deathTime = motion.death;
        living.setShiftKeyDown(motion.crouch);
        if (living instanceof Mob mob) mob.setAggressive(motion.aggressive);
        living.walkAnimation.setSpeed(motion.speed);
        WalkAccess walk = (WalkAccess) living.walkAnimation;
        walk.killreplay$position(after.stride);
        walk.killreplay$previous(motion.speed);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = motion.equipment[slot.ordinal()];
            if (!ItemStack.matches(living.getItemBySlot(slot), stack)) living.setItemSlot(slot, stack.copy());
        }
        AnimationAccess animation = (AnimationAccess) living;
        animation.killreplay$flag(2, motion.use == InteractionHand.OFF_HAND);
        animation.killreplay$flag(1, motion.use != null);
        animation.killreplay$item(motion.use == null ? ItemStack.EMPTY : living.getItemInHand(motion.use));
        animation.killreplay$remaining(motion.remaining);
    }
}
