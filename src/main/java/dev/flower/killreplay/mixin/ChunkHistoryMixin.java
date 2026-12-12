package dev.flower.killreplay.mixin;

import dev.flower.killreplay.client.Playback;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelChunk.class)
abstract class ChunkHistoryMixin {
    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void change(BlockPos pos, BlockState requested, boolean moving, CallbackInfoReturnable<BlockState> info) {
        LevelChunk chunk = (LevelChunk) (Object) this;
        if (info.getReturnValue() != null && chunk.getLevel() instanceof ClientLevel level) {
            Playback.blockChanged(level, pos, info.getReturnValue(), chunk.getBlockState(pos));
        }
    }
}
