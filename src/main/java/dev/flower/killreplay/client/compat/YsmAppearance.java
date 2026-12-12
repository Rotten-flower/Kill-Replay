package dev.flower.killreplay.client.compat;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Appearance and evaluated body pose bridge for YSM 2.6.5. */
public final class YsmAppearance {
    private static final String PREFIX = "com.elfmcys.yesstevemodel.";
    private static final int MAX_BONES = 512;
    private static Binding binding;
    private static boolean resolved;
    private static boolean warned;
    private static RemotePlayer playbackPlayer;
    private static Pose playbackPose;
    private static Pose playbackNext;
    private static float playbackPartial;

    private YsmAppearance() {}

    private static Binding binding() {
        if (!resolved) {
            resolved = true;
            if (YsmAccess.supported()) {
                try {
                    binding = Binding.resolve();
                } catch (ReflectiveOperationException | LinkageError exception) {
                    LogUtils.getLogger().warn("YSM appearance is unavailable for replay players", exception);
                }
            }
        }
        return binding;
    }

    public static void copy(Player source, RemotePlayer target) {
        Binding adapter = binding();
        if (adapter == null) return;
        try {
            adapter.copy(source, target);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            warn(exception);
        }
    }

    public static Pose capture(AbstractClientPlayer player, Pose previous) {
        Binding adapter = binding();
        if (adapter == null) return null;
        try {
            return adapter.capture(player, previous);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            warn(exception);
            return null;
        }
    }

    public static void draw(RemotePlayer player, Pose pose, Pose next, float partial, Runnable renderer) {
        Binding adapter = binding;
        if (pose == null || adapter == null) {
            renderer.run();
            return;
        }
        try {
            adapter.select(player, pose);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            warn(exception);
        }
        playbackPlayer = player;
        playbackPose = pose;
        playbackNext = pose.matches(next) ? next : pose;
        playbackPartial = partial;
        try {
            renderer.run();
        } finally {
            playbackPlayer = null;
            playbackPose = playbackNext = null;
        }
    }

    public static void applyRecorded(Object state) {
        Binding adapter = binding;
        if (playbackPlayer == null || adapter == null) return;
        try {
            if (adapter.actor.invoke(state) != playbackPlayer) return;
            Object body = adapter.body.invoke(state);
            if (body == null || adapter.rig.invoke(body) != playbackPose.rig) return;
            float[] channels = (float[]) adapter.channels.invoke(body);
            float[] flags = (float[]) adapter.flags.invoke(body);
            if (channels.length != playbackPose.channels.length || flags.length != playbackPose.flags.length) return;
            for (int index = 0; index < channels.length; index++) {
                channels[index] = Mth.lerp(playbackPartial, playbackPose.channels[index], playbackNext.channels[index]);
            }
            System.arraycopy(playbackPose.flags, 0, flags, 0, flags.length);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError exception) {
            warn(exception);
        }
    }

    private static void warn(Throwable exception) {
        if (warned) return;
        warned = true;
        LogUtils.getLogger().warn("Could not copy YSM appearance or pose to a replay player", exception);
    }

    public static final class Pose {
        private final String model;
        private final String texture;
        private final Object rig;
        private final float[] channels;
        private final float[] flags;

        private Pose(String model, String texture, Object rig, float[] channels, float[] flags) {
            this.model = model;
            this.texture = texture;
            this.rig = rig;
            this.channels = channels.clone();
            this.flags = flags.clone();
        }

        private boolean matches(Pose other) {
            return other != null && rig == other.rig && channels.length == other.channels.length
                    && flags.length == other.flags.length;
        }
    }

    private record Binding(YsmAccess appearance, Method available, Method active, Method disabled, Method disable, Method model,
                           Method texture, Method select, Method actor, Method refresh, Method evaluate, Method body,
                           Method selectedRig, Method rig, Method channels, Method flags, Method definition, Method lookup) {
        static Binding resolve() throws ReflectiveOperationException {
            Class<?> data = Class.forName(PREFIX + YsmAccess.DATA);
            Class<?> bodyType = Class.forName(PREFIX + YsmAccess.SKELETON);
            return new Binding(YsmAccess.resolve(),
                    Class.forName(PREFIX + "YesSteveModel").getMethod("isAvailable"),
                    data.getMethod(YsmAccess.ACTIVE), data.getMethod(YsmAccess.DISABLED),
                    data.getMethod(YsmAccess.DISABLE, boolean.class), data.getMethod(YsmAccess.MODEL),
                    data.getMethod(YsmAccess.TEXTURE),
                    data.getMethod(YsmAccess.SELECT, String.class, String.class),
                    data.getMethod(YsmAccess.ACTOR), data.getMethod(YsmAccess.REFRESH),
                    data.getMethod(YsmAccess.EVALUATE, float.class, boolean.class), data.getMethod(YsmAccess.BODY),
                    data.getMethod(YsmAccess.SELECTED_RIG), bodyType.getMethod(YsmAccess.RIG),
                    bodyType.getMethod(YsmAccess.CHANNELS), bodyType.getMethod(YsmAccess.FLAGS),
                    data.getMethod(YsmAccess.DEFINITION),
                    Class.forName(PREFIX + YsmAccess.LOOKUP).getMethod(YsmAccess.SELECT, String.class));
        }

        Pose capture(AbstractClientPlayer player, Pose previous) throws ReflectiveOperationException {
            if (!Boolean.TRUE.equals(available.invoke(null))) return null;
            Object data = appearance.get(player);
            if (data == null || !Boolean.TRUE.equals(active.invoke(data))) return null;
            refresh.invoke(data);
            if (evaluate.invoke(data, 0F, false) == null) return null;
            Object skeleton = body.invoke(data);
            if (skeleton == null) return null;
            Object mesh = rig.invoke(skeleton);
            String name = (String) model.invoke(data);
            Object asset = ((Optional<?>) lookup.invoke(null, name)).orElse(null);
            if (asset == null || asset != definition.invoke(data) || mesh != selectedRig.invoke(data)) return null;
            float[] values = (float[]) channels.invoke(skeleton);
            float[] metadata = (float[]) flags.invoke(skeleton);
            if (values.length == 0 || values.length > MAX_BONES * 12 || metadata.length > MAX_BONES * 4) return null;
            String variant = (String) texture.invoke(data);
            if (previous != null && previous.rig == mesh && previous.model.equals(name) && previous.texture.equals(variant)
                    && Arrays.equals(previous.channels, values)
                    && Arrays.equals(previous.flags, metadata)) return previous;
            return new Pose(name, variant, mesh, values, metadata);
        }

        void select(RemotePlayer player, Pose pose) throws ReflectiveOperationException {
            Object replica = appearance.get(player);
            if (replica == null) return;
            Object skeleton = body.invoke(replica);
            if (!pose.model.equals(model.invoke(replica)) || skeleton == null || pose.rig != rig.invoke(skeleton)
                    || !pose.texture.equals(texture.invoke(replica))) {
                select.invoke(replica, pose.model, pose.texture);
            }
            if (Boolean.TRUE.equals(disabled.invoke(replica))) disable.invoke(replica, false);
        }

        void copy(Player source, RemotePlayer target) throws ReflectiveOperationException {
            if (!Boolean.TRUE.equals(available.invoke(null))) return;
            Object original = appearance.get(source);
            if (original == null) return;
            Object replica = appearance.get(target);
            if (replica == null) return;
            if (Boolean.TRUE.equals(disabled.invoke(original))) {
                disable.invoke(replica, true);
                return;
            }
            if (!Boolean.TRUE.equals(active.invoke(original))) return;
            Object modelId = model.invoke(original);
            if (!(modelId instanceof String name) || name.isBlank()) return;
            select.invoke(replica, name, texture.invoke(original));
        }
    }
}
