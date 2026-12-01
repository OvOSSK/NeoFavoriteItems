package mycraft.yuyears.neofavoriteitems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$serverGuardFavoriteSlot(int slotId, int button, ContainerInput clickType, Player player, CallbackInfo ci) {
        if (player == null) {
            return;
        }
        ServerFavoriteService.beginAuthorizedInstantSwapClick(
            (AbstractContainerMenu) (Object) this,
            player,
            slotId,
            button,
            clickType
        );
        if (ServerFavoriteService.shouldCancelMenuClick((AbstractContainerMenu) (Object) this, player, slotId, button, clickType)) {
            ci.cancel();
        }
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void neoFavoriteItems$finishAuthorizedInstantSwapClick(int slotId, int button, ContainerInput clickType, Player player, CallbackInfo ci) {
        ServerFavoriteService.finishAuthorizedInstantSwapClick(player);
    }

    @WrapOperation(
        method = "clicked",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;doClick(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V"
        )
    )
    private void neoFavoriteItems$runMenuClick(
        AbstractContainerMenu menu, int slotId, int button, ContainerInput input, Player player, Operation<Void> original
    ) {
        ServerFavoriteService.runMenuClick(menu, player, slotId, button, input, () -> original.call(menu, slotId, button, input, player));
    }

    @Redirect(
        method = "moveItemStackTo",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/Slot;getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I",
            ordinal = 0
        )
    )
    private int neoFavoriteItems$skipLockedOccupiedMergeTarget(Slot slot, ItemStack incomingStack) {
        return ServerFavoriteService.shouldPreventInPlaceSlotMerge(slot, incomingStack)
            ? slot.getItem().getCount()
            : slot.getMaxStackSize(incomingStack);
    }
}
