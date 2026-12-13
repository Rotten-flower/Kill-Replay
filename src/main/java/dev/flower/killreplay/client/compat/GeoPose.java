package dev.flower.killreplay.client.compat;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

public record GeoPose(Bone[] bones, float[] values) {
    public interface Bone {
        float getRotX(); float getRotY(); float getRotZ();
        float getPosX(); float getPosY(); float getPosZ();
        float getScaleX(); float getScaleY(); float getScaleZ();
        boolean isHidden(); boolean isHidingChildren();
        void setHidden(boolean hidden); void setChildrenHidden(boolean hidden);
        void setRotX(float x); void setRotY(float y); void setRotZ(float z);
        void setPosX(float x); void setPosY(float y); void setPosZ(float z);
        void setScaleX(float x); void setScaleY(float y); void setScaleZ(float z);
    }

    private static final Map<Integer, GeoPose> pending = new HashMap<>();
    private static Set<Integer> tracked = Set.of();
    private static Method processor;
    private static Method registered;
    private static int budget;
    private static boolean failed;
    private static Entity actor;
    private static GeoPose pose, next, restore;
    private static float partial;

    public static void track(Set<Integer> ids) {
        pending.clear();
        tracked = ids;
        budget = 1024;
    }

    public static void clear() { track(Set.of()); }
    public static GeoPose take(Entity entity) { return pending.remove(entity.getId()); }

    public static void animated(Object model, Object subject) {
        if (failed || !(subject instanceof Entity entity)) return;
        int id = entity.getId();
        if (actor != null ? actor != entity : !tracked.contains(id) || pending.containsKey(id) || budget <= 0) return;
        try {
            if (processor == null) {
                processor = Class.forName("software.bernie.geckolib.model.GeoModel").getMethod("getAnimationProcessor");
                registered = processor.getReturnType().getMethod("getRegisteredBones");
            }
            Collection<?> rig = (Collection<?>) registered.invoke(processor.invoke(model));
            if (rig.isEmpty() || !(rig.iterator().next() instanceof Bone)) return;
            if (actor == null) {
                if (rig.size() > budget) return;
                budget -= rig.size();
                pending.put(id, capture(rig.toArray(Bone[]::new)));
            } else if (rig.size() == pose.bones.length && rig.contains(pose.bones[0])) {
                if (restore == null) restore = capture(pose.bones);
                pose.apply(next, partial);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            failed = true;
            com.mojang.logging.LogUtils.getLogger().warn("GeckoLib replay poses unavailable", error);
        }
    }

    private static GeoPose capture(Bone[] bones) {
        float[] values = new float[bones.length * 11];
        int i = 0;
        for (Bone bone : bones) {
            values[i++] = bone.getRotX(); values[i++] = bone.getRotY(); values[i++] = bone.getRotZ();
            values[i++] = bone.getPosX(); values[i++] = bone.getPosY(); values[i++] = bone.getPosZ();
            values[i++] = bone.getScaleX(); values[i++] = bone.getScaleY(); values[i++] = bone.getScaleZ();
            values[i++] = bone.isHidden() ? 1 : 0;
            values[i++] = bone.isHidingChildren() ? 1 : 0;
        }
        return new GeoPose(bones, values);
    }

    private void apply(GeoPose after, float amount) {
        boolean blend = after != null && java.util.Arrays.equals(bones, after.bones);
        float[] channels = new float[9];
        int i = 0;
        for (Bone bone : bones) {
            for (int axis = 0; axis < channels.length; axis++, i++) {
                channels[axis] = blend ? Mth.lerp(amount, values[i], after.values[i]) : values[i];
            }
            bone.setRotX(channels[0]); bone.setRotY(channels[1]); bone.setRotZ(channels[2]);
            bone.setPosX(channels[3]); bone.setPosY(channels[4]); bone.setPosZ(channels[5]);
            bone.setScaleX(channels[6]); bone.setScaleY(channels[7]); bone.setScaleZ(channels[8]);
            bone.setHidden(values[i++] != 0);
            bone.setChildrenHidden(values[i++] != 0);
        }
    }

    public void draw(Entity entity, GeoPose after, float amount, Runnable draw) {
        actor = entity;
        pose = this;
        next = after;
        partial = amount;
        try {
            draw.run();
        } finally {
            GeoPose original = restore;
            actor = null;
            pose = next = restore = null;
            if (original != null) original.apply(null, 0);
        }
    }
}
