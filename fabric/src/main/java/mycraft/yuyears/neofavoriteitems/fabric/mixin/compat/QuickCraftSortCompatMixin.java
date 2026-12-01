package mycraft.yuyears.neofavoriteitems.fabric.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.fabric.FabricSlotResolver;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.yiyihehe.quickcraft.QuickSort", remap = false)
public abstract class QuickCraftSortCompatMixin {
    @Inject(method = "toUnlockedPlayerSortSlotIds", at = @At("RETURN"), cancellable = true)
    private static void neoFavoriteItems$excludeFavoriteSortSlots(
        AbstractContainerMenu menu, List<Slot> slots, CallbackInfoReturnable<List<Integer>> cir
    ) {
        List<Integer> available = cir.getReturnValue().stream()
            .filter(id -> !neoFavoriteItems$isFavoriteSortSlot(menu.getSlot(id)))
            .toList();
        cir.setReturnValue(available);
    }

    @WrapOperation(
        method = {"isContainerSortableSlot", "findSwapBufferHotbarIndex", "storeCursorStackInVisibleSlots"},
        at = @At(
            value = "INVOKE",
            target = "Lcom/yiyihehe/quickcraft/QuickContainerLock;isLockedSlot(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/inventory/Slot;)Z"
        )
    )
    private static boolean neoFavoriteItems$protectFavoriteSortWorkspace(
        AbstractContainerMenu menu, Slot slot, Operation<Boolean> original
    ) {
        return original.call(menu, slot) || neoFavoriteItems$isFavoriteSortSlot(slot);
    }

    @Unique
    private static boolean neoFavoriteItems$isFavoriteSortSlot(Slot slot) {
        return FabricSlotResolver.isPlayerInventorySlot(slot)
            && FavoritesManager.getInstance().isSlotFavorite(FabricSlotResolver.getPlayerInventoryIndex(slot));
    }
}
