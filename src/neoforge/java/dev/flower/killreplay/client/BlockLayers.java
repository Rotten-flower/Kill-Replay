package dev.flower.killreplay.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

final class BlockLayers {
    static void draw(BlockRenderDispatcher dispatcher, BlockState state, BlockPos pos, BlockAndTintGetter view,
                     PoseStack pose, MultiBufferSource buffers, RandomSource random) {
        for (var layer : dispatcher.getBlockModel(state).getRenderTypes(state, random, ModelData.EMPTY)) {
            dispatcher.renderBatched(state, pos, view, pose, buffers.getBuffer(layer), true, random, ModelData.EMPTY, layer);
        }
    }
}
