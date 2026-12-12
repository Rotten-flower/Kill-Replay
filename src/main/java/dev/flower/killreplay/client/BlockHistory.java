package dev.flower.killreplay.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

final class BlockHistory {
    static final int LIMIT = 4096;
    private final Map<BlockPos, List<Change>> tracks = new HashMap<>();
    private final Map<BlockPos, BlockState> visible = new HashMap<>();
    private final Set<BlockState> unsupported = new HashSet<>();
    private int changes;
    private int sampledFrame = -1;

    record Change(int frame, BlockPos pos, BlockState before, BlockState after) {
        Change at(int index) { return new Change(index, pos, before, after); }
    }

    BlockHistory(List<Change> changes, int start) {
        for (Change change : changes) if (change.frame() > start) add(change.at(change.frame() - start));
    }

    void add(Change change) {
        if (changes >= LIMIT) return;
        List<Change> track = tracks.computeIfAbsent(change.pos(), ignored -> new ArrayList<>());
        track.add(change);
        changes++;
        sampledFrame = -1;
    }

    void seek(int frame) {
        if (sampledFrame == frame) return;
        sampledFrame = frame;
        visible.clear();
        for (var entry : tracks.entrySet()) {
            List<Change> track = entry.getValue();
            if (!track.get(track.size() - 1).after().isAir()) continue;
            for (Change change : track) {
                if (change.frame() <= frame) continue;
                BlockState state = change.before();
                if (state.getRenderShape() == RenderShape.MODEL) visible.put(entry.getKey(), state);
                break;
            }
        }
    }

    void render(Minecraft client, WorldFrame frame) {
        if (visible.isEmpty() || client.level == null) return;
        var dispatcher = client.getBlockRenderer();
        var pose = frame.pose();
        var view = new HistoricalView(client.level, visible);
        var buffers = client.renderBuffers().bufferSource();
        Vec3 camera = frame.camera();
        RandomSource random = RandomSource.create(0);
        for (var entry : visible.entrySet()) {
            BlockPos pos = entry.getKey();
            BlockState state = entry.getValue();
            if (unsupported.contains(state) || !client.level.hasChunkAt(pos) || !client.level.isEmptyBlock(pos)
                    || pos.distToCenterSqr(camera.x, camera.y, camera.z) > 72 * 72) continue;
            pose.pushPose();
            pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            try {
                random.setSeed(state.getSeed(pos));
                BlockLayers.draw(dispatcher, state, pos, view, pose, buffers, random);
            } catch (RuntimeException exception) {
                if (unsupported.add(state)) com.mojang.logging.LogUtils.getLogger().warn("Cannot render historical block {}", state, exception);
            } finally {
                pose.popPose();
            }
        }
        buffers.endBatch();
    }

    private record HistoricalView(ClientLevel level, Map<BlockPos, BlockState> blocks) implements BlockAndTintGetter {
        @Override public float getShade(Direction direction, boolean shade) { return level.getShade(direction, shade); }
        @Override public LevelLightEngine getLightEngine() { return level.getLightEngine(); }
        @Override public int getBlockTint(BlockPos pos, ColorResolver resolver) { return level.getBlockTint(pos, resolver); }
        @Override public int getHeight() { return level.getHeight(); }
        @Override public int getMinBuildHeight() { return level.getMinBuildHeight(); }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return blocks.containsKey(pos) ? null : level.getBlockEntity(pos); }
        @Override public BlockState getBlockState(BlockPos pos) {
            BlockState state = blocks.get(pos);
            return state == null ? level.getBlockState(pos) : state;
        }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }
    }
}
