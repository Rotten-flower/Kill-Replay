package dev.flower.killreplay;

import dev.flower.killreplay.client.Playback;
import dev.flower.killreplay.network.DamageHistory;
import dev.flower.killreplay.network.Fatality;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.fml.event.lifecycle.InterModProcessEvent;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.common.Mod;

@Mod(KillReplay.ID)
public final class KillReplay {
    public static final String ID = "killreplay";
    private final DamageHistory damageHistory = new DamageHistory();
    private BiPredicate<ServerPlayer, DamageSource> follow;

    private record ScenePacket(Fatality scene) implements CustomPacketPayload {
        static final Type<ScenePacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "scene"));
        @Override public Type<ScenePacket> type() { return TYPE; }
    }

    private void packets(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToClient(ScenePacket.TYPE, StreamCodec.of((buffer, packet) -> packet.scene().write(buffer),
                buffer -> new ScenePacket(Fatality.read(buffer))), (packet, context) -> Playback.receive(packet.scene()));
    }

    public KillReplay(IEventBus bus, ModContainer loading) {
        loading.registerConfig(ModConfig.Type.CLIENT, Settings.SPEC);
        loading.registerConfig(ModConfig.Type.SERVER, Settings.SERVER_SPEC);
        if (ModList.get().isLoaded("deathcam")) {
            if (FMLEnvironment.dist.isClient()) {
                bus.addListener((InterModEnqueueEvent event) ->
                        InterModComms.sendTo("deathcam", "replayEnabled", () -> (BooleanSupplier) Settings.ENABLED::get));
            }
            bus.addListener(this::acceptFollow);
        }
        bus.addListener(this::packets);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) damageHistory.record(player, event.getSource(), event.getNewDamage());
        });
    }

    private void acceptFollow(InterModProcessEvent event) {
        event.getIMCStream("follow"::equals).filter(message -> message.getSenderModId().equals("deathcam"))
                .forEach(message -> follow = message.<BiPredicate<ServerPlayer, DamageSource>>getMessageSupplier().get());
    }

    private void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.connection == null
                || player.level().getLevelData().isHardcore()
                || player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)) return;
        var damage = damageHistory.take(player);
        boolean allowed = Settings.ALLOW_REPLAY.get();
        if (allowed && follow != null && follow.test(player, event.getSource())) return;
        PacketDistributor.sendToPlayer(player, new ScenePacket(Fatality.capture(player, event.getSource(), allowed, damage)));
    }
}
