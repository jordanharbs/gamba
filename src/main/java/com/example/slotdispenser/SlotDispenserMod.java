package com.example.slotdispenser;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;

public class SlotDispenserMod implements ModInitializer {
    public static final String MOD_ID = "slotdispenser";

    public record ToggleModPayload(boolean requestedState) implements CustomPacketPayload {
        public static final Type<ToggleModPayload> TYPE =
                new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "toggle_mod"));

        public static final StreamCodec<FriendlyByteBuf, ToggleModPayload> CODEC =
                StreamCodec.of(
                        (buf, payload) -> buf.writeBoolean(payload.requestedState()),
                        buf -> new ToggleModPayload(buf.readBoolean())
                );

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(ToggleModPayload.TYPE, ToggleModPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(ToggleModPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                DispenserSelectionManager.setModEnabled(payload.requestedState());
                String status = DispenserSelectionManager.isModEnabled() ? "ENABLED" : "DISABLED";
                player.displayClientMessage(
                        Component.literal("[SlotDispenser] Mode: " + status),
                        true
                );
            });
        });

        // Sneak + Right-Click a Dispenser to select/deselect it
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!player.isShiftKeyDown()) {
                return InteractionResult.PASS;
            }

            BlockPos pos = hitResult.getBlockPos();
            BlockState state = world.getBlockState(pos);
            if (!(state.getBlock() instanceof DispenserBlock)) {
                return InteractionResult.PASS;
            }

            if (!world.isClientSide()) {
                boolean selected = DispenserSelectionManager.toggleDispenser(
                        player.getUUID(),
                        world.dimension(),
                        pos
                );
                player.displayClientMessage(
                        Component.literal(selected
                                ? "[SlotDispenser] Selected dispenser at " + pos.toShortString()
                                : "[SlotDispenser] Deselected dispenser at " + pos.toShortString()),
                        true
                );
            }

            return InteractionResult.SUCCESS;
        });
    }
}
