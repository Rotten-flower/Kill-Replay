package dev.flower.killreplay.mixin;

import net.minecraft.network.syncher.SynchedEntityData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SynchedEntityData.class)
public interface DataAccess {
    @Accessor("itemsById") SynchedEntityData.DataItem<?>[] killreplay$items();

}
