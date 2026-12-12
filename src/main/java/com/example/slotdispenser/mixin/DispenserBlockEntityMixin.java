package com.example.slotdispenser.mixin;

import com.example.slotdispenser.DispenserSelectionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DispenserBlockEntity.class)
public abstract class DispenserBlockEntityMixin extends BlockEntity {

    protected DispenserBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    @Inject(method = "getRandomSlot", at = @At("HEAD"), cancellable = true)
    private void slotdispenser$pickHighestSlot(RandomSource random, CallbackInfoReturnable<Integer> cir) {
        if (!DispenserSelectionManager.isModEnabled()) {
            return;
        }
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        if (!DispenserSelectionManager.isSelected(this.level.dimension(), this.worldPosition)) {
            return;
        }

        DispenserBlockEntity self = (DispenserBlockEntity) (Object) this;
        // Check from highest slot index (8) down to lowest (0)
        for (int slot = self.getContainerSize() - 1; slot >= 0; slot--) {
            if (!self.getItem(slot).isEmpty()) {
                cir.setReturnValue(slot);
                return;
            }
        }
    }
}
