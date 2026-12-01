package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.Identifier;

public final class FavoriteKeys {
    public static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(NeoFavoriteItemsMod.MOD_ID, "controls"));

    private FavoriteKeys() {}

    public static boolean isInventoryScreenOpen(Minecraft client) {
        return client != null && client.player != null && client.gui != null
            && client.gui.screen() instanceof AbstractContainerScreen<?>;
    }
}
