package dev.flower.killreplay.network;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;

public final class DamageHistory {
    private final Map<ServerPlayer, ArrayDeque<Entry>> hits = new WeakHashMap<>();

    private record Entry(int tick, DamageMark mark) {}

    public void record(ServerPlayer player, DamageSource damage, float amount) {
        if (!(amount > 0)) return;
        ArrayDeque<Entry> entries = hits.computeIfAbsent(player, ignored -> new ArrayDeque<>());
        Entity attacker = damage.getEntity();
        Component source = attacker == null
                ? Component.translatableWithFallback("killreplay.damage." + damage.getMsgId(), "%s",
                        damage.getLocalizedDeathMessage(player)) : attacker.getDisplayName();
        entries.addLast(new Entry(player.tickCount, new DamageMark(source, amount)));
        while (entries.size() > 3) entries.removeFirst();
    }

    public List<DamageMark> take(ServerPlayer player) {
        ArrayDeque<Entry> entries = hits.remove(player);
        if (entries == null) return List.of();
        List<DamageMark> marks = new ArrayList<>(3);
        var iterator = entries.descendingIterator();
        while (iterator.hasNext()) {
            Entry entry = iterator.next();
            if (player.tickCount - entry.tick() > 160) break;
            marks.add(entry.mark());
        }
        return List.copyOf(marks);
    }
}
