package dev.flower.killreplay.client;

import java.lang.reflect.Method;

final class ShaderAccess {
    private static Object api;
    private static Method active;
    private static Method shadow;

    static {
        for (String name : new String[]{"net.irisshaders.iris.api.v0.IrisApi", "net.coderbot.iris.api.v0.IrisApi", "net.optifine.Config"}) {
            try {
                Class<?> type = Class.forName(name);
                if (name.endsWith("Config")) {
                    active = type.getMethod("isShaders");
                } else {
                    api = type.getMethod("getInstance").invoke(null);
                    active = type.getMethod("isShaderPackInUse");
                    shadow = type.getMethod("isRenderingShadowPass");
                }
                break;
            } catch (ReflectiveOperationException | LinkageError ignored) {
                if (active != null) break;
            }
        }
    }

    static boolean active() { return query(active); }
    static boolean shadow() { return query(shadow); }

    private static boolean query(Method method) {
        if (method == null) return false;
        try {
            return Boolean.TRUE.equals(method.invoke(api));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return false;
        }
    }
}
