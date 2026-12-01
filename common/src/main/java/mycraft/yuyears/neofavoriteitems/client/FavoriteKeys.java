package mycraft.yuyears.neofavoriteitems.client;

import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public final class FavoriteKeys {
    public static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(NeoFavoriteItemsMod.MOD_ID, "controls"));

    private FavoriteKeys() {}
}
