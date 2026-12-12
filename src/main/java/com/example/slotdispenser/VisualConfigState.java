package com.example.slotdispenser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class VisualConfigState {
    private static volatile boolean enabled = true;
    private static volatile Item winningItem = Items.DIAMOND;

    // Dimension -> Set of selected Dispenser BlockPos (client-only)
    private static final Map<ResourceKey<Level>, Set<BlockPos>> SELECTED_DISPENSERS =
            new ConcurrentHashMap<>();

    // Track entity IDs of spawned ItemEntities that came from a selected dispenser
    private static final Set<Integer> OVERRIDDEN_ENTITY_IDS =
            ConcurrentHashMap.newKeySet();

    private VisualConfigState() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean toggleEnabled() {
        enabled = !enabled;
        return enabled;
    }

    public static Item getWinningItem() {
        return winningItem;
    }

    public static ItemStack getWinningItemStack() {
        return new ItemStack(winningItem);
    }

    public static void setWinningItem(Item item) {
        if (item != null && item != Items.AIR) {
            winningItem = item;
        }
    }

    public static boolean setWinningItemFromId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return false;
        }
        String normalized = rawId.trim().toLowerCase();
        if (!normalized.contains(":")) {
            normalized = "minecraft:" + normalized;
        }
        Identifier id = Identifier.tryParse(normalized);
        if (id == null) {
            return false;
        }
        Optional<Item> found = BuiltInRegistries.ITEM.getOptional(id);
        if (found.isPresent() && found.get() != Items.AIR) {
            winningItem = found.get();
            return true;
        }
        return false;
    }

    public static boolean toggleDispenser(ResourceKey<Level> dimension, BlockPos pos) {
        BlockPos immutable = pos.immutable();
        Set<BlockPos> set = SELECTED_DISPENSERS.computeIfAbsent(dimension, d -> ConcurrentHashMap.newKeySet());
        if (set.contains(immutable)) {
            set.remove(immutable);
            return false;
        } else {
            set.add(immutable);
            return true;
        }
    }

    public static boolean isDispenserSelected(ResourceKey<Level> dimension, BlockPos pos) {
        Set<BlockPos> set = SELECTED_DISPENSERS.get(dimension);
        return set != null && set.contains(pos.immutable());
    }

    public static int getSelectedCount(ResourceKey<Level> dimension) {
        Set<BlockPos> set = SELECTED_DISPENSERS.get(dimension);
        return set == null ? 0 : set.size();
    }

    public static void clearSelected(ResourceKey<Level> dimension) {
        Set<BlockPos> set = SELECTED_DISPENSERS.get(dimension);
        if (set != null) {
            set.clear();
        }
    }

    public static void checkAndTrackDispensedEntity(Level level, ItemEntity itemEntity) {
        if (!enabled || level == null || !level.isClientSide()) {
            return;
        }
        Set<BlockPos> selected = SELECTED_DISPENSERS.get(level.dimension());
        if (selected == null || selected.isEmpty()) {
            return;
        }

        Vec3 entityPos = itemEntity.position();
        for (BlockPos dispenserPos : selected) {
            BlockState state = level.getBlockState(dispenserPos);
            if (!(state.getBlock() instanceof DispenserBlock)) {
                continue;
            }
            Direction facing = state.getValue(DispenserBlock.FACING);
            // Vanilla dispensers eject items ~0.7 blocks in front of the nozzle center
            Vec3 nozzleCenter = Vec3.atCenterOf(dispenserPos).relative(facing, 0.7);
            if (entityPos.distanceToSqr(nozzleCenter) <= 0.65 * 0.65) {
                OVERRIDDEN_ENTITY_IDS.add(itemEntity.getId());
                // Also update the client-side entity's stack so tooltips/pickups match visually
                ItemStack current = itemEntity.getItem();
                itemEntity.setItem(new ItemStack(winningItem, Math.max(1, current.getCount())));
                return;
            }
        }
    }

    public static boolean isOverriddenEntity(int entityId) {
        return enabled && OVERRIDDEN_ENTITY_IDS.contains(entityId);
    }

    public static void untrackEntity(int entityId) {
        OVERRIDDEN_ENTITY_IDS.remove(entityId);
    }

    public static void clearTrackedEntities() {
        OVERRIDDEN_ENTITY_IDS.clear();
    }
}
