package dev.flower.killreplay.client;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.regex.Pattern;
import net.minecraft.util.Mth;

/** Extra numeric animation channels used by vehicle and machine renderers. */
record VisualFields(Field[] fields, double[] values) {
    private static final Pattern CHANNEL = Pattern.compile(
            "wheel|suspension|steer|axle|roll|bank|pitch|rotat|angle|propeller|rotor|turret|progress|animation|lid|extension|compression|rpm",
            Pattern.CASE_INSENSITIVE);
    private static final ClassValue<Field[]> CHANNELS = new ClassValue<>() {
        @Override protected Field[] computeValue(Class<?> type) {
            var result = new ArrayList<Field>();
            for (Class<?> c = type; c != null && !c.getName().startsWith("net.minecraft."); c = c.getSuperclass()) {
                for (Field field : c.getDeclaredFields()) {
                    if (Modifier.isStatic(field.getModifiers()) || Modifier.isFinal(field.getModifiers())) continue;
                    if (field.getType() != float.class && field.getType() != double.class) continue;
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
            for (int i = 0; i < fields.length; i++) values[i] = fields[i].getDouble(source);
            return new VisualFields(fields, values);
        } catch (IllegalAccessException | RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    void apply(Object copy, VisualFields next, float partial) {
        try {
            for (int i = 0; i < fields.length; i++) {
                Field field = fields[i];
                if (!field.getDeclaringClass().isInstance(copy)) continue;
                double value = values[i];
                if (next != null && fields == next.fields) value = Mth.lerp(partial, value, next.values[i]);
                if (field.getType() == float.class) field.setFloat(copy, (float) value);
                else field.setDouble(copy, value);
            }
        } catch (IllegalAccessException ignored) {
            // The base pose remains usable without optional channels.
        }
    }
}
