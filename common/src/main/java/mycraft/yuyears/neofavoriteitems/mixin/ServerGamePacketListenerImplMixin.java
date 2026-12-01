package mycraft.yuyears.neofavoriteitems.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow public ServerPlayer player;

    @Inject(
        method = "handlePlayerAction",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;getAction()Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket$Action;"),
        cancellable = true
    )
    private void neoFavoriteItems$guardOffhandSwapAction(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (packet.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND
            && ServerFavoriteService.shouldCancelOffhandSwap(player)) {
            ci.cancel();
        }
    }

    @Inject(
        method = "handleSetCreativeModeSlot",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;hasInfiniteMaterials()Z"),
        cancellable = true
    )
    private void neoFavoriteItems$guardCreativeSlotSet(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        if (ServerFavoriteService.shouldCancelCreativeSlotSet(player, packet.slotNum(), packet.itemStack())) {
            ci.cancel();
        }
    }

    @WrapOperation(
        method = "handleSetCreativeModeSlot",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/Slot;setByPlayer(Lnet/minecraft/world/item/ItemStack;)V")
    )
    private void neoFavoriteItems$writeCreativeSlot(Slot slot, ItemStack stack, Operation<Void> original) {
        ServerFavoriteService.runMenuClick(
            player.inventoryMenu, player, slot.index, 0, ContainerInput.PICKUP, () -> original.call(slot, stack)
        );
    }
}
