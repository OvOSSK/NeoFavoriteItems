package mycraft.yuyears.neofavoriteitems.fabric.mixin.compat;

import java.util.Collection;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.application.AutomaticToolSwitchCompatService;
import mycraft.yuyears.neofavoriteitems.fabric.FabricSlotResolver;
import net.minecraft.client.Minecraft;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "fi.dy.masa.tweakeroo.util.InventoryUtils", remap = false)
public abstract class TweakerooToolSwitchCompatMixin {
    @ModifyArg(
        method = {"trySwitchToEffectiveTool", "trySwitchToWeapon"},
        at = @At(
            value = "INVOKE",
            target = "Lfi/dy/masa/tweakeroo/util/InventoryUtils;findSlotWithBestItemMatch(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lfi/dy/masa/tweakeroo/util/InventoryUtils$ItemPickerTest;[Lnet/minecraft/util/valueproviders/UniformInt;)I",
            remap = false
        ),
        index = 2
    )
    private static UniformInt[] neoFavoriteItems$excludeLockedToolSources(UniformInt[] ranges) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return ranges;
        }

        FavoritesManager favorites = FavoritesManager.getInstance();
        return AutomaticToolSwitchCompatService.availableCandidateRanges(ranges, menuIndex -> {
            if (menuIndex >= player.inventoryMenu.slots.size()) {
                return false;
            }
            Slot slot = player.inventoryMenu.getSlot(menuIndex);
            return FabricSlotResolver.isPlayerInventorySlot(slot, player)
                && favorites.isSlotFavorite(FabricSlotResolver.getPlayerInventoryIndex(slot));
        });
    }

    @ModifyArg(
        method = "swapToolToHand",
        at = @At(
            value = "INVOKE",
            target = "Lfi/dy/masa/tweakeroo/util/InventoryUtils;getUsableHotbarSlotForTool(ILjava/util/Collection;Lnet/minecraft/world/inventory/AbstractContainerMenu;)I",
            remap = false
        ),
        index = 1
    )
    private static Collection<Integer> neoFavoriteItems$excludeLockedHotbarDestinations(Collection<Integer> validSlots) {
        return AutomaticToolSwitchCompatService.availableHotbarSlots(validSlots, FavoritesManager.getInstance()::isSlotFavorite);
    }
}
