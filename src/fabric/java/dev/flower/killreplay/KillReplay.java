package dev.flower.killreplay;

import dev.flower.killreplay.network.Fatality;
import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.fml.config.ModConfig;
import dev.flower.killreplay.network.DamageHistory;
import java.util.function.BiPredicate;

public final class KillReplay implements ModInitializer {
    public static final String ID = "killreplay";
    public static final ResourceLocation SCENE = new ResourceLocation(ID, "scene");
    public static final DamageHistory HISTORY = new DamageHistory();
    private static BiPredicate<ServerPlayer, DamageSource> follow;

    public static boolean enabled() {
        return Settings.ENABLED.get();
    }

    @Override
    public void onInitialize() {
        ForgeConfigRegistry.INSTANCE.register(ID, ModConfig.Type.CLIENT, Settings.SPEC);
        ForgeConfigRegistry.INSTANCE.register(ID, ModConfig.Type.SERVER, Settings.SERVER_SPEC);
        follow = findFollower();
    }

    @SuppressWarnings("unchecked")
    private static BiPredicate<ServerPlayer, DamageSource> findFollower() {
        return FabricLoader.getInstance().getEntrypoints("deathcam:follow", BiPredicate.class)
                .stream().findFirst().orElse(null);
    }

    public static void onDeath(ServerPlayer player, DamageSource source) {
        if (player.connection == null || player.level().getLevelData().isHardcore()
                || player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN)) return;
        var damage = HISTORY.take(player);
        boolean allowed = Settings.ALLOW_REPLAY.get();
        if (allowed && follow != null && follow.test(player, source)) return;
        if (!ServerPlayNetworking.canSend(player, SCENE)) return;
        var buffer = PacketByteBufs.create();
        Fatality.capture(player, source, allowed, damage).write(buffer);
        ServerPlayNetworking.send(player, SCENE, buffer);
    }
}
