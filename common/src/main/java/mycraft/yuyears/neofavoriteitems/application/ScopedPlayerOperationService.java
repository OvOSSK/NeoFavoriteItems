package mycraft.yuyears.neofavoriteitems.application;

import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import net.minecraft.world.entity.player.Inventory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

final class ScopedPlayerOperationService {
    private static final ThreadLocal<Map<UUID, Integer>> inventoryGuardBypassPlayers = ThreadLocal.withInitial(HashMap::new);
    private static final ThreadLocal<Map<UUID, Integer>> deathDropPreservationPlayers = ThreadLocal.withInitial(HashMap::new);
    private static final ThreadLocal<MenuInteraction> menuInteraction = new ThreadLocal<>();

    private ScopedPlayerOperationService() {}

    static void runMenuInteraction(MenuInteraction interaction, Runnable action) {
        MenuInteraction previous = menuInteraction.get();
        menuInteraction.set(interaction);
        try {
            action.run();
        } finally {
            if (previous == null) {
                menuInteraction.remove();
            } else {
                menuInteraction.set(previous);
            }
        }
    }

    static InteractionType menuInteractionType(Inventory inventory, int index, InteractionType fallback) {
        MenuInteraction interaction = menuInteraction.get();
        if (interaction != null && interaction.inventory() == inventory
            && (interaction.allSlots() || interaction.clickedIndex() == index || interaction.swapIndex() == index)) {
            return interaction.type();
        }
        return fallback;
    }

    static boolean allowsKeyBypass(Inventory inventory) {
        MenuInteraction interaction = menuInteraction.get();
        return interaction == null || interaction.inventory() != inventory || interaction.allowsKeyBypass();
    }

    record MenuInteraction(
        Inventory inventory, InteractionType type, boolean allSlots, int clickedIndex, int swapIndex, boolean allowsKeyBypass
    ) {}

    static void beginInventoryGuardBypass(UUID playerId) {
        begin(inventoryGuardBypassPlayers, playerId);
    }

    static void endInventoryGuardBypass(UUID playerId) {
        end(inventoryGuardBypassPlayers, playerId);
    }

    static boolean isInventoryGuardBypassed(UUID playerId) {
        return isActive(inventoryGuardBypassPlayers, playerId);
    }

    static void beginDeathDropPreservation(UUID playerId) {
        begin(deathDropPreservationPlayers, playerId);
    }

    static void endDeathDropPreservation(UUID playerId) {
        end(deathDropPreservationPlayers, playerId);
    }

    static boolean isDeathDropPreservationActive(UUID playerId) {
        return isActive(deathDropPreservationPlayers, playerId);
    }

    private static void begin(ThreadLocal<Map<UUID, Integer>> scopedPlayers, UUID playerId) {
        if (playerId == null) {
            return;
        }
        scopedPlayers.get().merge(playerId, 1, Integer::sum);
    }

    private static void end(ThreadLocal<Map<UUID, Integer>> scopedPlayers, UUID playerId) {
        if (playerId == null) {
            return;
        }

        Map<UUID, Integer> activePlayers = scopedPlayers.get();
        Integer currentDepth = activePlayers.get(playerId);
        if (currentDepth == null) {
            return;
        }
        if (currentDepth <= 1) {
            activePlayers.remove(playerId);
        } else {
            activePlayers.put(playerId, currentDepth - 1);
        }
        if (activePlayers.isEmpty()) {
            scopedPlayers.remove();
        }
    }

    private static boolean isActive(ThreadLocal<Map<UUID, Integer>> scopedPlayers, UUID playerId) {
        return playerId != null && scopedPlayers.get().getOrDefault(playerId, 0) > 0;
    }
}
