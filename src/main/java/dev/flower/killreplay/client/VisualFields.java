package dev.flower.killreplay.client;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.regex.Pattern;
import net.minecraft.util.Mth;

/** Extra numeric animation channels used by vehicle and machine renderers. */
record VisualFields(Field[] fields, double[] values, Object[] arrays) {
    private static final Pattern CHANNEL = Pattern.compile(
            "wheel|tire|tyre|suspension|steer|axle|roll|bank|pitch|rotat|angle|propeller|rotor|turret|progress|animation|lid|extension|compression|rpm",
            Pattern.CASE_INSENSITIVE);
    private static final ClassValue<Field[]> CHANNELS = new ClassValue<>() {
        @Override protected Field[] computeValue(Class<?> type) {
            var result = new ArrayList<Field>();
            for (Class<?> c = type; c != null && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers())) continue;
                    Class<?> channelType = field.getType();
                    if (channelType.isArray()) channelType = channelType.getComponentType();
                    else if (Modifier.isFinal(field.getModifiers())) continue;
                    if (channelType != float.class && channelType != double.class) continue;
                    if (CHANNEL.matcher(field.getName()).find() && field.trySetAccessible()) result.add(field);
                    if (result.size() == 32) return result.toArray(Field[]::new);
                }
            }
            return result.toArray(Field[]::new);
        }
    };

    static VisualFields capture(Object source) {
        try {
            Field[] fields = CHANNELS.get(source.getClass());
            if (fields.length == 0) return null;
            double[] values = new double[fields.length];
            Object[] arrays = null;
            int remaining = 128;
            for (int i = 0; i < fields.length; i++) {
                Field field = fields[i];
                if (!field.getType().isArray()) {
                    values[i] = field.getDouble(source);
                    continue;
                }
                Object array = field.get(source);
                if (array == null || Array.getLength(array) > remaining) continue;
                remaining -= Array.getLength(array);
                if (arrays == null) arrays = new Object[fields.length];
                arrays[i] = array instanceof float[] floats ? floats.clone() : ((double[]) array).clone();
            }
            return new VisualFields(fields, values, arrays);
        } catch (IllegalAccessException | RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    void apply(Object source, Object copy, VisualFields next, float partial) {
        boolean interpolate = next != null && fields == next.fields;
        try {
            for (int i = 0; i < fields.length; i++) {
                Field field = fields[i];
                if (!field.getDeclaringClass().isInstance(copy)) continue;
                if (field.getType().isArray()) {
                    if (arrays == null || arrays[i] == null) continue;
                    Object target = field.get(copy);
                    if (target == null || source != null && target == field.get(source)) continue;
                    Object after = interpolate && next.arrays != null ? next.arrays[i] : null;
                    applyArray(target, arrays[i], after, partial);
                    continue;
                }
                double value = values[i];
                if (interpolate) value = Mth.lerp(partial, value, next.values[i]);
                if (field.getType() == float.class) field.setFloat(copy, (float) value);
                else field.setDouble(copy, value);
            }
        } catch (IllegalAccessException ignored) {
            // The base pose remains usable without optional channels.
        }
    }

    private static void applyArray(Object target, Object values, Object next, float partial) {
        int length = Math.min(Array.getLength(target), Array.getLength(values));
        if (next == null || Array.getLength(next) < length) {
            System.arraycopy(values, 0, target, 0, length);
            return;
        }
        for (int index = 0; index < length; index++) {
            double value = Mth.lerp(partial, Array.getDouble(values, index), Array.getDouble(next, index));
            if (target instanceof float[] floats) floats[index] = (float) value;
            else ((double[]) target)[index] = value;
        }
    }
}
