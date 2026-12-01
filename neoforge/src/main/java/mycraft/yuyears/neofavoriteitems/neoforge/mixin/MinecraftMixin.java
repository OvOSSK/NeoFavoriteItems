package mycraft.yuyears.neofavoriteitems.neoforge.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.application.ClientDropGuard;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoFavoriteItemsNeoForge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeSlotInteractionHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(net.minecraft.client.Minecraft.class)
public abstract class MinecraftMixin {
    @Redirect(
        method = "handleKeybinds",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;dropItem(Lnet/minecraft/client/player/LocalPlayer;Z)V")
    )
    private void neoFavoriteItems$blockLockedHotbarDrop(MultiPlayerGameMode gameMode, LocalPlayer player, boolean dropAll) {
        int selectedSlot = player.getInventory().getSelectedSlot();
        boolean hasSelectedItem = !player.getInventory().getSelectedItem().isEmpty();
        if (ClientDropGuard.shouldBlockSelectedHotbarDrop(selectedSlot, hasSelectedItem, NeoFavoriteItemsNeoForge.isBypassKeyHeld())) {
            DebugLogger.debug("NeoForge blocked selected hotbar drop before client animation: slot={} dropAll={}", selectedSlot, dropAll);
            return;
        }
        gameMode.dropItem(player, dropAll);
    }

    @Redirect(
        method = "handleKeybinds",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V")
    )
    private void neoFavoriteItems$blockLockedOffhandSwap(
        ClientPacketListener listener,
        Packet<?> packet
    ) {
        if (packet instanceof ServerboundPlayerActionPacket actionPacket
            && actionPacket.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND
            && NeoForgeSlotInteractionHandler.shouldCancelOffhandSwap(Minecraft.getInstance().player.getInventory().getSelectedSlot())) {
            DebugLogger.debug("NeoForge blocked offhand swap before client packet: selectedSlot={}", Minecraft.getInstance().player.getInventory().getSelectedSlot());
            return;
        }
        listener.send(packet);
    }
}
