package com.example.slotdispenser.mixin;

import com.example.slotdispenser.VisualConfigState;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void slotdispenser$overrideRenderedItem(
            ItemEntity entity,
            ItemEntityRenderState renderState,
            float partialTick,
            CallbackInfo ci
    ) {
        if (VisualConfigState.isOverriddenEntity(entity.getId())) {
            renderState.itemStack = VisualConfigState.getWinningItemStack();
        }
    }
}
