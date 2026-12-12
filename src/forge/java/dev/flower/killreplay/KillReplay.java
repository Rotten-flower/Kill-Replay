package dev.flower.killreplay;

import dev.flower.killreplay.client.Playback;
import dev.flower.killreplay.network.DamageHistory;
import dev.flower.killreplay.network.Fatality;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.fml.InterModComms;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.fml.event.lifecycle.InterModProcessEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod(KillReplay.ID)
public final class KillReplay {
    public static final String ID = "killreplay";
    private final DamageHistory damageHistory = new DamageHistory();
    private BiPredicate<ServerPlayer, DamageSource> follow;
    private final SimpleChannel channel = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ID, "scene"), () -> "2", "2"::equals, "2"::equals);

    public KillReplay(FMLJavaModLoadingContext loading) {
        loading.registerConfig(ModConfig.Type.CLIENT, Settings.SPEC);
        loading.registerConfig(ModConfig.Type.SERVER, Settings.SERVER_SPEC);
        if (ModList.get().isLoaded("deathcam")) {
            if (FMLEnvironment.dist.isClient()) {
                loading.getModEventBus().addListener((InterModEnqueueEvent event) ->
                        InterModComms.sendTo("deathcam", "replayEnabled", () -> (BooleanSupplier) Settings.ENABLED::get));
            }
            loading.getModEventBus().addListener(this::acceptFollow);
        }
        channel.messageBuilder(Fatality.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(Fatality::write).decoder(Fatality::read)
                .consumerMainThread((message, context) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> Playback.receive(message))).add();
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, this::onDeath);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) damageHistory.record(player, event.getSource(), event.getAmount());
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
        channel.send(PacketDistributor.PLAYER.with(() -> player),
                Fatality.capture(player, event.getSource(), allowed, damage));
    }
}
