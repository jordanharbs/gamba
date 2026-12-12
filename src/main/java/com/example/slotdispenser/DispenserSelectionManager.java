package com.example.slotdispenser;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class DispenserSelectionManager {
    private static volatile boolean modEnabled = true;

    // Player UUID -> (Dimension -> Set of selected Dispenser BlockPos)
    private static final Map<UUID, Map<ResourceKey<Level>, Set<BlockPos>>> SELECTED_BY_PLAYER =
            new ConcurrentHashMap<>();

    private DispenserSelectionManager() {}

    public static boolean isModEnabled() {
        return modEnabled;
    }

    public static void setModEnabled(boolean enabled) {
        modEnabled = enabled;
    }

    public static boolean toggleModEnabled() {
        modEnabled = !modEnabled;
        return modEnabled;
    }

    public static boolean toggleDispenser(UUID playerId, ResourceKey<Level> dimension, BlockPos pos) {
        BlockPos immutablePos = pos.immutable();
        Set<BlockPos> set = SELECTED_BY_PLAYER
                .computeIfAbsent(playerId, id -> new ConcurrentHashMap<>())
                .computeIfAbsent(dimension, dim -> ConcurrentHashMap.newKeySet());

        if (set.contains(immutablePos)) {
            set.remove(immutablePos);
            return false;
        } else {
            set.add(immutablePos);
            return true;
        }
    }

    public static boolean isSelected(ResourceKey<Level> dimension, BlockPos pos) {
        BlockPos immutablePos = pos.immutable();
        for (Map<ResourceKey<Level>, Set<BlockPos>> dims : SELECTED_BY_PLAYER.values()) {
            Set<BlockPos> set = dims.getOrDefault(dimension, Collections.emptySet());
            if (set.contains(immutablePos)) {
                return true;
            }
        }
        return false;
    }
}
