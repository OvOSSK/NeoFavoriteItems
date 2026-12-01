package mycraft.yuyears.neofavoriteitems.neoforge.mixin;

import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import mycraft.yuyears.neofavoriteitems.neoforge.WrappedInventorySlot;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.neoforged.neoforge.transfer.item.VanillaContainerWrapper$SlotWrapper", remap = false)
public abstract class TransferSlotWrapperMixin implements WrappedInventorySlot {
    @Shadow @Final private int index;
    @Shadow @Final private VanillaContainerWrapper this$0;

    @Override
    public Container neoFavoriteItems$container() {
        return ((VanillaContainerWrapperAccessor) this$0).neoFavoriteItems$getContainer();
    }

    @Override
    public int neoFavoriteItems$inventoryIndex() {
        return index;
    }

    // Check before the transaction takes a snapshot so rollback can restore every legitimate mutation.
    @Inject(method = "insert(ILnet/neoforged/neoforge/transfer/item/ItemResource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)I",
        at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$guardInsert(int slot, ItemResource resource, int amount,
                                               TransactionContext transaction, CallbackInfoReturnable<Integer> result) {
        if (amount > 0 && !resource.isEmpty() && neoFavoriteItems$container() instanceof Inventory inventory
            && ServerFavoriteService.shouldPreventInventorySet(inventory, index, resource.toStack(amount))) {
            result.setReturnValue(0);
        }
    }

    @Inject(method = "extract(ILnet/neoforged/neoforge/transfer/item/ItemResource;ILnet/neoforged/neoforge/transfer/transaction/TransactionContext;)I",
        at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$guardExtract(int slot, ItemResource resource, int amount,
                                                TransactionContext transaction, CallbackInfoReturnable<Integer> result) {
        if (amount > 0 && neoFavoriteItems$container() instanceof Inventory inventory
            && ServerFavoriteService.shouldPreventInventoryRemove(inventory, index)) {
            result.setReturnValue(0);
        }
    }
}
