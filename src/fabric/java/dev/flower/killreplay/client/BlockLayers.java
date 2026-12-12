package dev.flower.killreplay.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

final class BlockLayers {
    static void draw(BlockRenderDispatcher dispatcher, BlockState state, BlockPos pos, BlockAndTintGetter view,
                     PoseStack pose, MultiBufferSource buffers, RandomSource random) {
        var layer = ItemBlockRenderTypes.getChunkRenderType(state);
        dispatcher.renderBatched(state, pos, view, pose, buffers.getBuffer(layer), true, random);
    }
}
