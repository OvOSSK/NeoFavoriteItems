package mycraft.yuyears.neofavoriteitems.fabric;

import mycraft.yuyears.neofavoriteitems.client.FavoriteKeys;
import com.mojang.blaze3d.platform.InputConstants;
import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.client.NeoFavoriteItemsConfigScreen;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConstants;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.fabric.mixin.KeyMappingAccessor;
import mycraft.yuyears.neofavoriteitems.PlatformFavoriteSupport;
import mycraft.yuyears.neofavoriteitems.fabric.render.FabricOverlayRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class NeoFavoriteItemsFabricClient implements ClientModInitializer {
    private static KeyMapping lockOperationKey;
    private static KeyMapping bypassLockKey;
    private static KeyMapping configUiKey;
    private static boolean lastLoggedLockOperationKeyState;
    private static boolean lastLoggedBypassLockKeyState;

    public static void showSlotToggleMessage(LogicalSlotIndex slot) {
        PlatformFavoriteSupport.showSlotToggleMessage(slot);
    }

    public static boolean isBypassKeyHeld() {
        return FavoriteKeys.isInventoryScreenOpen(Minecraft.getInstance()) && isKeyHeld(bypassLockKey);
    }

    public static boolean isLockOperationKeyHeld() {
        return isKeyHeld(lockOperationKey);
    }

    private static boolean isKeyHeld(KeyMapping keyMapping) {
        if (keyMapping == null) {
            return false;
        }

        InputConstants.Key key = ((KeyMappingAccessor) keyMapping).neoFavoriteItems$getKey();
        if (key == null || key == InputConstants.UNKNOWN) {
            return false;
        }
        if (key.getType() != InputConstants.Type.KEYBOARD) {
            return keyMapping.isDown();
        }

        var client = Minecraft.getInstance();
        if (client == null || client.getWindow() == null) {
            return false;
        }
        return InputConstants.isKeyDown(key.getValue());
    }

    public static void logKeyStatesIfChanged() {
        boolean lockHeld = isLockOperationKeyHeld();
        boolean bypassHeld = isBypassKeyHeld();
        if (lockHeld != lastLoggedLockOperationKeyState || bypassHeld != lastLoggedBypassLockKeyState) {
            DebugLogger.debug("Fabric key state changed: lockOperation={} bypass={}", lockHeld, bypassHeld);
            lastLoggedLockOperationKeyState = lockHeld;
        }
        syncBypassKeyState(bypassHeld);
    }

    public static void onContainerScreenClosed() {
        syncBypassKeyState(false);
    }

    private static void syncBypassKeyState(boolean held) {
        if (held != lastLoggedBypassLockKeyState) {
            lastLoggedBypassLockKeyState = held;
            FabricFavoriteNetworking.sendBypassKeyState(held);
        }
    }

    @Override
    public void onInitializeClient() {
        NeoFavoriteItemsMod.getInstance().onClientInitialize();

        var client = Minecraft.getInstance();
        PlatformFavoriteSupport.initializeClient(client.gameDirectory.toPath());
        DebugLogger.debug("Fabric client initialized; config debug enabled");

        new FabricOverlayRenderer();

        registerKeybindings();
        FabricFavoriteNetworking.registerClientReceivers();
        ClientTickEvents.END_CLIENT_TICK.register(client1 -> {
            PlatformFavoriteSupport.reloadClientConfigIfChanged();
            while (configUiKey != null && configUiKey.consumeClick()) {
                NeoFavoriteItemsConfigScreen.open(client1);
            }
            if (client1.player != null) {
                logKeyStatesIfChanged();
            } else {
                onContainerScreenClosed();
            }
            PlatformFavoriteSupport.synchronizeClientPersistence(client1, FabricFavoriteNetworking.isServerPresent());
        });
    }

    private void registerKeybindings() {
        lockOperationKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            NeoFavoriteItemsConstants.LOCK_OPERATION_KEY_ID,
            NeoFavoriteItemsConstants.DEFAULT_LOCK_OPERATION_KEY_CODE,
            FavoriteKeys.CATEGORY
        ));

        bypassLockKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            NeoFavoriteItemsConstants.BYPASS_LOCK_KEY_ID,
            NeoFavoriteItemsConstants.DEFAULT_BYPASS_LOCK_KEY_CODE,
            FavoriteKeys.CATEGORY
        ));
        configUiKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            NeoFavoriteItemsConstants.CONFIG_UI_KEY_ID,
            NeoFavoriteItemsConstants.DEFAULT_CONFIG_UI_KEY_CODE,
            FavoriteKeys.CATEGORY
        ));
        DebugLogger.debug("Registered Fabric keybindings: lockOperation default=LEFT_ALT, bypass default=LEFT_CONTROL");
    }
}
