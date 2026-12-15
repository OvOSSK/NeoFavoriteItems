package mycraft.yuyears.neofavoriteitems.neoforge.mixin.compat;

import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.sdl.SDLMouse;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoFavoriteItemsNeoForge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeLockOperationStateMachine;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeMouseTweaksBridge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeSlotInteractionHandler;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeSlotResolver;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase", remap = false)
public abstract class SophisticatedStorageScreenCompatMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
    private void neoFavoriteItems$interceptSophisticatedMouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        DebugLogger.debug(
            "NeoForge Sophisticated mouseClicked head: event.button()={} lockOperation={} bypass={} mouseX={} mouseY={}",
            event.button(),
            NeoFavoriteItemsNeoForge.isLockOperationKeyHeld(),
            NeoFavoriteItemsNeoForge.isBypassKeyHeld(),
            event.x(),
            event.y()
        );
        if (event.button() == SDLMouse.SDL_BUTTON_LEFT
            && NeoFavoriteItemsNeoForge.isLockOperationKeyHeld()
            && NeoForgeLockOperationStateMachine.INSTANCE.beginPress(event.x(), event.y(), "sophisticated-mouseClicked")) {
            DebugLogger.debug("NeoForge Sophisticated mouseClicked consumed by lock state machine: mouseX={} mouseY={}", event.x(), event.y());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true, require = 0)
    private void neoFavoriteItems$interceptSophisticatedMouseDragged(MouseButtonEvent event, double dragX, double dragY, CallbackInfoReturnable<Boolean> cir
    ) {
        if (event.button() == SDLMouse.SDL_BUTTON_LEFT
            && !NeoForgeMouseTweaksBridge.isAvailable()
            && NeoForgeLockOperationStateMachine.INSTANCE.consumeActiveDrag("sophisticated-mouseDragged")) {
            DebugLogger.debug("NeoForge Sophisticated mouseDragged consumed by lock state machine without sampling: mouseX={} mouseY={}", event.x(), event.y());
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true, require = 0)
    private void neoFavoriteItems$interceptSophisticatedMouseReleased(MouseButtonEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (event.button() == SDLMouse.SDL_BUTTON_LEFT && NeoForgeLockOperationStateMachine.INSTANCE.isActive()) {
            NeoForgeLockOperationStateMachine.INSTANCE.finish();
            DebugLogger.debug("NeoForge Sophisticated mouseReleased finished lock state machine: mouseX={} mouseY={}", event.x(), event.y());
            cir.setReturnValue(true);
        }
    }

    @Inject(
        method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V",
        at = @At("HEAD"),
        cancellable = true,
        require = 0
    )
    private void neoFavoriteItems$guardSophisticatedSlotClick(SlotWidget widget, int slotId, int button, ContainerInput clickType, CallbackInfo ci) {
        Slot slot = widget == null ? null : widget.slot();
        DebugLogger.debug(
            "NeoForge Sophisticated slotClicked: slotNull={} slotId={} button={} clickType={} lockOperation={} bypass={}",
            slot == null,
            slotId,
            button,
            clickType,
            NeoFavoriteItemsNeoForge.isLockOperationKeyHeld(),
            NeoFavoriteItemsNeoForge.isBypassKeyHeld()
        );
        if (slot == null || !NeoForgeSlotResolver.isPlayerInventorySlot(slot)) {
            return;
        }

        if (NeoFavoriteItemsNeoForge.isLockOperationKeyHeld() && button == 0
            && (clickType == ContainerInput.QUICK_MOVE || clickType == ContainerInput.PICKUP)) {
            if (!NeoForgeLockOperationStateMachine.INSTANCE.isActive()
                && NeoForgeLockOperationStateMachine.INSTANCE.toggleLeakedSlotClick(slot, "sophisticated-slotClicked")) {
                DebugLogger.debug(
                    "NeoForge Sophisticated slotClicked routed synthetic lock click: slotId={} inventoryIndex={}",
                    slotId,
                    NeoForgeSlotResolver.getPlayerInventoryIndex(slot)
                );
            }
            DebugLogger.debug(
                "NeoForge Sophisticated slotClicked canceled after lock-operation mouse interception: slotId={} clickType={}",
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
