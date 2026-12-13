package dev.flower.killreplay.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.flower.killreplay.mixin.ChestAccess;
import dev.flower.killreplay.mixin.LidAccess;
import dev.flower.killreplay.mixin.PistonAccess;
import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;

public record SceneEffects(Map<BlockPos, Machine> machines, List<ParticleFrame> particles) implements Effects {
    private static final Set<BlockEntity> observed = new HashSet<>();
    private static final Set<BlockEntityType<?>> failed = new HashSet<>();
    private static LocalPlayer owner;

    public static boolean observe(BlockEntity block) {
        Scene scene = Playback.current();
        if (scene != null && scene.replaying()) return scene.hidesBlock(block.getBlockPos()) && !failed.contains(block.getType());
        if (owner != null && observed.size() < 32 && block.getLevel() == owner.level()
                && !failed.contains(block.getType()) && block.getBlockPos().distToCenterSqr(owner.position()) < 24 * 24) {
            observed.add(block);
        }
        return false;
    }

    static void clear() {
        observed.clear();
        failed.clear();
        owner = null;
    }

    static Effects capture(LocalPlayer player) {
        if (player != owner) {
            clear();
            owner = player;
        }
        Map<BlockPos, Machine> machines = new HashMap<>();
        int budget = 32768;
        for (BlockEntity block : observed) {
            if (machines.size() == 12 || budget <= 0) break;
            if (block.isRemoved() || block.getLevel() != player.level()) continue;
            try {
                CompoundTag data = block.getUpdateTag();
                int size = data.sizeInBytes();
                if (size > budget || size > 8192) continue;
                VisualFields fields = VisualFields.capture(block);
                float previous = 0;
                float current = 0;
                if (block instanceof ChestBlockEntity chest) {
                    previous = chest.getOpenNess(0);
                    current = chest.getOpenNess(1);
                } else if (block instanceof PistonMovingBlockEntity piston) {
                    previous = piston.getProgress(0);
                    current = piston.getProgress(1);
                } else if (data.isEmpty() && fields == null) continue;
                budget -= size;
                machines.put(block.getBlockPos(), new Machine(block.getType(), block.getBlockState(), data.copy(), fields, previous, current));
            } catch (RuntimeException | LinkageError error) {
                skip(block.getType(), error);
            }
        }
        observed.clear();
        return new SceneEffects(machines, ParticleFrame.capture(player.position()));
    }

    private static void skip(BlockEntityType<?> type, Throwable error) {
        if (failed.add(type)) com.mojang.logging.LogUtils.getLogger().warn("Cannot replay block entity {}", type, error);
    }

    @Override public boolean includes(BlockPos pos) { return machines.containsKey(pos); }

    @Override public void initialize(Entity source, Entity copy) {
        if (!(source instanceof IEntityAdditionalSpawnData from) || !(copy instanceof IEntityAdditionalSpawnData to)) return;
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer(256, 65536));
        try {
            from.writeSpawnData(buffer);
            to.readSpawnData(buffer);
        } catch (RuntimeException | LinkageError error) {
            com.mojang.logging.LogUtils.getLogger().debug("Unavailable spawn data for {}", source.getType(), error);
        } finally {
            buffer.release();
        }
    }

    @Override public void render(WorldFrame frame, float partial) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        for (var entry : machines.entrySet()) {
            BlockPos pos = entry.getKey();
            Machine machine = entry.getValue();
            if (failed.contains(machine.type) || !client.level.hasChunkAt(pos)) continue;
            try {
                machine.draw(client, pos, frame, partial);
            } catch (RuntimeException | LinkageError error) {
                skip(machine.type, error);
            }
        }
        for (ParticleFrame particle : particles) particle.draw(frame, partial);
    }

    static final class Machine {
        final BlockEntityType<?> type;
        final BlockState state;
        final CompoundTag data;
        final VisualFields fields;
        final float previous;
        final float current;
        BlockEntity copy;

        Machine(BlockEntityType<?> type, BlockState state, CompoundTag data, VisualFields fields, float previous, float current) {
            this.type = type;
            this.state = state;
            this.data = data;
            this.fields = fields;
            this.previous = previous;
            this.current = current;
        }

        void draw(Minecraft client, BlockPos pos, WorldFrame frame, float partial) {
            if (copy == null) {
                copy = type.create(pos, state);
                if (copy == null) {
                    failed.add(type);
                    return;
                }
                if (!data.isEmpty()) copy.load(data);
                copy.setLevel(client.level);
                if (fields != null) fields.apply(client.level.getBlockEntity(pos), copy, null, 0);
                if (copy instanceof ChestAccess chest) {
                    LidAccess lid = (LidAccess) chest.killreplay$lid();
                    lid.killreplay$previous(previous);
                    lid.killreplay$open(current);
                }
                if (copy instanceof PistonAccess piston) {
                    piston.killreplay$previous(previous);
                    piston.killreplay$progress(current);
                }
            }
            var renderer = client.getBlockEntityRenderDispatcher().getRenderer(copy);
            if (renderer == null) return;
            PoseStack pose = new PoseStack();
            pose.last().pose().set(frame.pose().last().pose());
            pose.last().normal().set(frame.pose().last().normal());
            Vec3 camera = frame.camera();
            pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            renderer.render(copy, partial, pose, client.renderBuffers().bufferSource(),
                    LevelRenderer.getLightColor(client.level, pos), OverlayTexture.NO_OVERLAY);
        }
    }
}
