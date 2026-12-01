package mycraft.yuyears.neofavoriteitems.fabric.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.yiyihehe.quickcraft.sort.QuickCrossBoxSortProtection", remap = false)
public abstract class QuickCraftCrossBoxSortCompatMixin {
    @ModifyReturnValue(method = "isLocked", at = @At("RETURN"))
    private static boolean neoFavoriteItems$protectFavoriteWorkspace(boolean locked, int inventoryIndex) {
        return locked || FavoritesManager.getInstance().isSlotFavorite(inventoryIndex);
    }
}
