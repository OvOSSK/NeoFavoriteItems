package mycraft.yuyears.neofavoriteitems.neoforge.mixin;

import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.sdl.SDLMouse;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoFavoriteItemsNeoForge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeLockOperationStateMachine;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeMouseTweaksBridge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeSlotInteractionHandler;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeSlotResolver;
import mycraft.yuyears.neofavoriteitems.neoforge.render.NeoForgeOverlayRenderer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    @Inject(method = "extractSlots", at = @At("RETURN"))
    private void neoFavoriteItems$renderAboveItems(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        NeoForgeOverlayRenderer.renderScreenAbove((AbstractContainerScreen<?>) (Object) this, graphics);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void neoFavoriteItems$clearBypassOnClose(CallbackInfo ci) {
        NeoFavoriteItemsNeoForge.ClientEventHandler.onContainerScreenClosed();
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$handleLockOperationMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() == SDLMouse.SDL_BUTTON_LEFT
            && NeoFavoriteItemsNeoForge.isLockOperationKeyHeld()
            && NeoForgeLockOperationStateMachine.INSTANCE.beginPress(event.x(), event.y(), "container-mouseClicked")) {
            DebugLogger.debug("NeoForge container mouseClicked consumed by lock state machine: mouseX={} mouseY={}", event.x(), event.y());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$handleLockOperationMouseDragged(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir
    ) {
        if (event.button() == SDLMouse.SDL_BUTTON_LEFT
            && !NeoForgeMouseTweaksBridge.isAvailable()
            && NeoForgeLockOperationStateMachine.INSTANCE.consumeActiveDrag("container-mouseDragged")) {
            DebugLogger.debug("NeoForge container mouseDragged consumed by lock state machine without sampling: mouseX={} mouseY={}", event.x(), event.y());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$handleLockOperationMouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() == SDLMouse.SDL_BUTTON_LEFT && NeoForgeLockOperationStateMachine.INSTANCE.isActive()) {
            NeoForgeLockOperationStateMachine.INSTANCE.finish();
            DebugLogger.debug("NeoForge container mouseReleased finished lock state machine: mouseX={} mouseY={}", event.x(), event.y());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$guardFavoriteSlot(SlotWidget widget, int slotId, int button, ContainerInput clickType, CallbackInfo ci) {
        Slot slot = widget == null ? null : widget.slot();
        DebugLogger.debug(
            "NeoForge slotClicked: slotNull={} slotId={} button={} clickType={} lockOperation={} bypass={}",
            slot == null,
            slotId,
            button,
            clickType,
            NeoFavoriteItemsNeoForge.isLockOperationKeyHeld(),
            NeoFavoriteItemsNeoForge.isBypassKeyHeld()
        );
        if (slot == null || !NeoForgeSlotResolver.isPlayerInventorySlot(slot)) {
            DebugLogger.debug("NeoForge slotClicked ignored: reason={} slotId={}", slot == null ? "null_slot" : "not_player_inventory", slotId);
            return;
        }

        if ((NeoFavoriteItemsNeoForge.isLockOperationKeyHeld() || NeoForgeLockOperationStateMachine.INSTANCE.isActive()) && button == 0
            && (clickType == ContainerInput.QUICK_MOVE || clickType == ContainerInput.PICKUP)) {
            DebugLogger.debug(
                "NeoForge slotClicked canceled after lock-operation mouse interception: slotId={} clickType={}",
                slotId,
                clickType
            );
            ci.cancel();
            return;
        }

        if (NeoForgeSlotInteractionHandler.shouldCancelGuardedInteraction(slot, clickType, button)) {
            ci.cancel();
        }
    }
}
