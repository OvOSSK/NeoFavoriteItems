package mycraft.yuyears.neofavoriteitems.fabric.mixin;

import org.lwjgl.sdl.SDLMouse;
import net.minecraft.client.input.MouseButtonEvent;
import mycraft.yuyears.neofavoriteitems.fabric.FabricSlotInteractionHandler;
import mycraft.yuyears.neofavoriteitems.fabric.FabricSlotResolver;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.fabric.FabricMouseTweaksBridge;
import mycraft.yuyears.neofavoriteitems.fabric.NeoFavoriteItemsFabricClient;
import mycraft.yuyears.neofavoriteitems.fabric.render.FabricOverlayRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Inject(method = "removed", at = @At("HEAD"))
    private void neoFavoriteItems$clearBypassOnClose(CallbackInfo ci) {
        NeoFavoriteItemsFabricClient.onContainerScreenClosed();
    }

    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void neoFavoriteItems$renderBelowItem(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
        FabricOverlayRenderer.renderSlotBelow((AbstractContainerScreen<?>)(Object)this, graphics, slot);
    }

    @Inject(method = "extractTooltip", at = @At("HEAD"))
    private void neoFavoriteItems$renderAboveItem(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        FabricOverlayRenderer.renderScreenAbove((AbstractContainerScreen<?>)(Object)this, graphics);
    }

    @Unique
    private static final int neoFavoriteItems$LEFT_BUTTON = SDLMouse.SDL_BUTTON_LEFT;
    @Shadow
    private Slot getHoveredSlot(double mouseX, double mouseY) {
        return null;
    }

    @Unique
    private boolean neoFavoriteItems$lockOperationActive;
    @Unique
    private Slot neoFavoriteItems$lastLockSlot;

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$handleMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        Slot slot = getHoveredSlot(event.x(), event.y());
        if (event.button() == neoFavoriteItems$LEFT_BUTTON && NeoFavoriteItemsFabricClient.isLockOperationKeyHeld()) {
            if (neoFavoriteItems$beginLockOperation(slot, event.x(), event.y())) {
                cir.setReturnValue(true);
            }
            return;
        }

        if (neoFavoriteItems$guardNormalClick(slot, event)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$handleMouseDragged(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() != neoFavoriteItems$LEFT_BUTTON || !neoFavoriteItems$lockOperationActive || FabricMouseTweaksBridge.isAvailable()) {
            return;
        }
        if (!NeoFavoriteItemsFabricClient.isLockOperationKeyHeld()) {
            neoFavoriteItems$finishLockOperation();
            return;
        }
        DebugLogger.debug("Fabric container state machine drag consumed without sampling");
        cir.setReturnValue(true);
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$handleMouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() == neoFavoriteItems$LEFT_BUTTON && neoFavoriteItems$lockOperationActive) {
            neoFavoriteItems$finishLockOperation();
            cir.setReturnValue(true);
        }
    }

    @Unique
    private boolean neoFavoriteItems$beginLockOperation(Slot slot, double mouseX, double mouseY) {
        if (slot == null || !FabricSlotResolver.isPlayerInventorySlot(slot)) {
            return false;
        }
        neoFavoriteItems$lockOperationActive = true;
        neoFavoriteItems$lastLockSlot = null;
        neoFavoriteItems$toggleLockSlot(slot, "click");
        return true;
    }

    @Unique
    private void neoFavoriteItems$toggleLockSlot(Slot slot, String phase) {
        if (slot == null || slot == neoFavoriteItems$lastLockSlot || !FabricSlotResolver.isPlayerInventorySlot(slot)) {
            return;
        }
        neoFavoriteItems$lastLockSlot = slot;
        if (FabricSlotInteractionHandler.handleLockOperationToggle(slot)) {
            DebugLogger.debug(
                "Fabric container state machine lock {} handled: inventoryIndex={}",
                phase,
                FabricSlotResolver.getPlayerInventoryIndex(slot)
            );
        }
    }

    @Unique
    private boolean neoFavoriteItems$guardNormalClick(Slot slot, MouseButtonEvent event) {
        neoFavoriteItems$finishLockOperation();
        if (slot == null || !FabricSlotResolver.isPlayerInventorySlot(slot)) {
            return false;
        }

        ContainerInput clickType = event.hasShiftDown() ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP;
        return FabricSlotInteractionHandler.shouldCancelGuardedInteraction(slot, clickType, event.button() == SDLMouse.SDL_BUTTON_RIGHT ? 1 : 0);
    }

    @Unique
    private void neoFavoriteItems$finishLockOperation() {
        neoFavoriteItems$lockOperationActive = false;
        neoFavoriteItems$lastLockSlot = null;
    }

    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$guardFavoriteSlot(Slot slot, int i, int j, ContainerInput clickType, CallbackInfo ci) {
        DebugLogger.debug(
            "Fabric slotClicked: slotNull={} slotId={} button={} clickType={} lockOperation={} bypass={}",
            slot == null,
                i,
                j,
            clickType,
            NeoFavoriteItemsFabricClient.isLockOperationKeyHeld(),
            NeoFavoriteItemsFabricClient.isBypassKeyHeld()
        );
        if (slot == null || !FabricSlotResolver.isPlayerInventorySlot(slot)) {
            DebugLogger.debug("Fabric slotClicked ignored: reason={} slotId={}", slot == null ? "null_slot" : "not_player_inventory", i);
            return;
        }

        if (NeoFavoriteItemsFabricClient.isLockOperationKeyHeld() && j == 0
            && (clickType == ContainerInput.QUICK_MOVE || clickType == ContainerInput.PICKUP)) {
            DebugLogger.debug(
                "Fabric slotClicked canceled after lock-operation mouse interception: slotId={} clickType={}",
                i,
                clickType
            );
            ci.cancel();
            return;
        }

        if (FabricSlotInteractionHandler.shouldCancelGuardedInteraction(slot, clickType, j)) {
            ci.cancel();
        }
    }
}
