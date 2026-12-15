package mycraft.yuyears.neofavoriteitems.neoforge.render;

import org.lwjgl.sdl.SDLMouse;
import com.mojang.blaze3d.platform.InputConstants;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsMod;
import mycraft.yuyears.neofavoriteitems.application.InteractionGuardService;
import mycraft.yuyears.neofavoriteitems.client.ClientInteractionFeedback;
import mycraft.yuyears.neofavoriteitems.domain.InteractionType;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.integration.SlotMappingService;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoFavoriteItemsNeoForge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeLockOperationStateMachine;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeMouseTweaksBridge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeSlotResolver;
import mycraft.yuyears.neofavoriteitems.render.HotbarSlotLayout;
import mycraft.yuyears.neofavoriteitems.render.HudSlotProbe;
import mycraft.yuyears.neofavoriteitems.render.HudSlotLayouts;
import mycraft.yuyears.neofavoriteitems.render.OverlayProfile;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderer;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderPhase;
import mycraft.yuyears.neofavoriteitems.render.SlotRenderTarget;
import mycraft.yuyears.neofavoriteitems.render.pipeline.OverlayDrawEngine;
import net.minecraft.client.Minecraft;
import mycraft.yuyears.neofavoriteitems.client.ClientContainerSlots;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.lang.reflect.Method;

public class NeoForgeOverlayRenderer extends OverlayRenderer {
    private static NeoForgeOverlayRenderer instance;
    private final OverlayDrawEngine drawEngine = new OverlayDrawEngine();

    public NeoForgeOverlayRenderer() {
        instance = this;
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onMouseButtonPressed(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() != SDLMouse.SDL_BUTTON_LEFT && event.getButton() != SDLMouse.SDL_BUTTON_RIGHT) {
            return;
        }

        if (event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            DebugLogger.debug(
                "NeoForge mouse click pre: screen={} button={} lockOperation={} bypass={}",
                screen.getClass().getName(),
                event.getButton(),
                NeoFavoriteItemsNeoForge.isLockOperationKeyHeld(),
                NeoFavoriteItemsNeoForge.isBypassKeyHeld()
            );
            Slot slot = findSlotAt(screen, event.getMouseX(), event.getMouseY());
            boolean lockOperation = NeoFavoriteItemsNeoForge.isLockOperationKeyHeld()
                && event.getButton() == SDLMouse.SDL_BUTTON_LEFT;

            if (!lockOperation) {
                guardFavoriteSlotClick(event, slot);
            } else {
                if (NeoForgeLockOperationStateMachine.INSTANCE.beginPress(event.getMouseX(), event.getMouseY(), "screen-event")) {
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onMouseDragged(ScreenEvent.MouseDragged.Pre event) {
        if (event.getMouseButton() == SDLMouse.SDL_BUTTON_LEFT
            && !NeoForgeMouseTweaksBridge.isAvailable()
            && NeoForgeLockOperationStateMachine.INSTANCE.consumeActiveDrag("screen-event-drag")) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onMouseButtonReleased(ScreenEvent.MouseButtonReleased.Pre event) {
        if (event.getButton() == SDLMouse.SDL_BUTTON_LEFT && NeoForgeLockOperationStateMachine.INSTANCE.isActive()) {
            NeoForgeLockOperationStateMachine.INSTANCE.finish();
            event.setCanceled(true);
            return;
        }

        if ((event.getButton() == SDLMouse.SDL_BUTTON_LEFT || event.getButton() == SDLMouse.SDL_BUTTON_RIGHT)
            && event.getScreen() instanceof AbstractContainerScreen<?> screen) {
            Slot slot = findSlotAt(screen, event.getMouseX(), event.getMouseY());
            if (shouldCancelFavoriteSlotInteraction(slot)) {
                event.setCanceled(true);
            }
        }
    }

    private void guardFavoriteSlotClick(ScreenEvent.MouseButtonPressed.Pre event, Slot slot) {
        if (shouldCancelFavoriteSlotInteraction(slot)) {
            ClientInteractionFeedback.playDeniedSound();
            event.setCanceled(true);
        }
    }

    private boolean shouldCancelFavoriteSlotInteraction(Slot slot) {
        if (slot == null || !isPlayerInventorySlot(slot)) {
            return false;
        }

        int inventoryIndex = getContainerSlotIndex(slot);
        InteractionType interactionType = hasShiftDown() ? InteractionType.QUICK_MOVE : InteractionType.CLICK;
        var decision = InteractionGuardService.getInstance().evaluate(
            inventoryIndex,
            interactionType,
            NeoFavoriteItemsNeoForge.isBypassKeyHeld(),
            hasItem(slot)
        );
        if (decision.denied()) {
            DebugLogger.debug("NeoForge slot interaction canceled: inventoryIndex={} interactionType={}", inventoryIndex, interactionType);
            return true;
        }
        return false;
    }

    private boolean hasShiftDown() {
        return InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
            || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    }

    public void renderSlotOverlay(GuiGraphicsExtractor context, int x, int y, LogicalSlotIndex slotIndex, boolean isHoldingBypassKey) {
        renderSlotOverlay(context, SlotRenderTarget.standard(slotIndex, true, x, y), isHoldingBypassKey, false);
    }

    public void renderSlotOverlay(GuiGraphicsExtractor context, int x, int y, LogicalSlotIndex slotIndex, boolean hasItem, boolean isHoldingBypassKey, boolean isHoldingLockOperationKey) {
        renderSlotOverlay(
            context,
            SlotRenderTarget.standard(slotIndex, hasItem, x, y),
            isHoldingBypassKey,
            isHoldingLockOperationKey
        );
    }

    private void renderSlotOverlay(GuiGraphicsExtractor context, SlotRenderTarget target, boolean isHoldingBypassKey, boolean isHoldingLockOperationKey) {
        drawEngine.beginFrame();
        submitSlotOverlay(target, isHoldingBypassKey, isHoldingLockOperationKey, OverlayRenderPhase.ALL);
        drawEngine.render(context);
    }

    private void submitSlotOverlay(SlotRenderTarget target, boolean isHoldingBypassKey,
                                   boolean isHoldingLockOperationKey, OverlayRenderPhase phase) {
        OverlayProfile profile = resolveProfile(target, isHoldingBypassKey, isHoldingLockOperationKey);
        if (profile != null) drawEngine.submit(target, profile, phase);
    }

    private void submitHudSlotOverlay(SlotRenderTarget target, boolean isHoldingBypassKey, OverlayRenderPhase phase) {
        OverlayProfile profile = resolveHudProfile(target, isHoldingBypassKey);
        if (profile != null) drawEngine.submit(target, profile, phase);
    }

    public static void renderScreenAbove(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
        if (instance != null) instance.renderScreenAboveInternal(screen, graphics);
    }

    private void renderScreenAboveInternal(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
        drawEngine.beginFrame();
        boolean bypassHeld = NeoFavoriteItemsNeoForge.isBypassKeyHeld();
        boolean lockKeyHeld = NeoFavoriteItemsNeoForge.isLockOperationKeyHeld();
        ClientContainerSlots.visibleWidgets(screen).forEach(widget -> {
            SlotRenderTarget target = resolveWidgetTarget(widget);
            if (target != null) submitSlotOverlay(target, bypassHeld, lockKeyHeld, OverlayRenderPhase.ABOVE_ITEM);
        });
        drawEngine.render(graphics);
    }

    public static void renderSlotWidget(GuiGraphicsExtractor graphics, SlotWidget widget, OverlayRenderPhase phase) {
        if (instance != null && widget.slot().isActive()) {
            instance.renderSlotWidgetInternal(graphics, widget, phase);
        }
    }

    private SlotRenderTarget resolveWidgetTarget(SlotWidget widget) {
        Slot slot = widget.slot();
        if (!isPlayerInventorySlot(slot)) return null;
        var logicalSlot = SlotMappingService.fromPlayerInventoryIndex(getContainerSlotIndex(slot));
        if (logicalSlot.isEmpty()) return null;
        boolean hasItem = hasItem(slot);
        if (!isLockableSlot(logicalSlot.get(), hasItem) && !shouldRenderOverlay(logicalSlot.get())) return null;
        return SlotRenderTarget.standard(logicalSlot.get(), hasItem, widget.getX() + 1, widget.getY() + 1);
    }

    private void renderSlotWidgetInternal(GuiGraphicsExtractor graphics, SlotWidget widget, OverlayRenderPhase phase) {
        SlotRenderTarget target = resolveWidgetTarget(widget);
        if (target == null) return;
        OverlayProfile profile = resolveProfile(target, NeoFavoriteItemsNeoForge.isBypassKeyHeld(),
            NeoFavoriteItemsNeoForge.isLockOperationKeyHeld());
        if (profile != null) drawEngine.renderOne(graphics, target, profile, phase);
    }

    public void renderHotbarOverlays(GuiGraphicsExtractor context) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) {
            return;
        }

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        boolean isHoldingBypassKey = NeoFavoriteItemsNeoForge.isBypassKeyHeld();
        drawEngine.beginFrame();
        boolean supplied = HudSlotLayouts.collect(client.player, screenWidth, screenHeight, target -> {
            if (!target.hasItem() || !HudSlotProbe.wasObserved(target.logicalSlot(), target.x(), target.y()))
                submitHudSlotOverlay(target, isHoldingBypassKey, OverlayRenderPhase.ALL);
        });
        for (int hotbarSlot = 0; !supplied && hotbarSlot < 9; hotbarSlot++) {
            LogicalSlotIndex slotIndex = LogicalSlotIndex.of(hotbarSlot);
            boolean hasItem = !client.player.getInventory().getItem(hotbarSlot).isEmpty();
            if (hasItem) continue;
            submitHudSlotOverlay(
                SlotRenderTarget.standard(
                    slotIndex,
                    hasItem,
                    HotbarSlotLayout.x(screenWidth, hotbarSlot),
                    HotbarSlotLayout.y(screenHeight)
                ),
                isHoldingBypassKey,
                OverlayRenderPhase.ALL
            );
        }
        drawEngine.render(context);
        HudSlotProbe.clearObserved();
    }

    public static void renderHudSlot(GuiGraphicsExtractor graphics, Player player, ItemStack stack, int x, int y,
                                     OverlayRenderPhase phase) {
        if (instance != null) instance.renderHudSlotInternal(graphics, player, stack, x, y, phase);
    }

    private void renderHudSlotInternal(GuiGraphicsExtractor graphics, Player player, ItemStack stack, int x, int y,
                                       OverlayRenderPhase phase) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) return;
        var logicalSlot = HudSlotProbe.resolve(player, stack);
        if (logicalSlot.isEmpty()) return;
        HudSlotProbe.markObserved(logicalSlot.get(), x, y);
        SlotRenderTarget target = SlotRenderTarget.standard(
            logicalSlot.get(), true, x, y
        );
        drawEngine.beginFrame();
        submitHudSlotOverlay(
            target,
            NeoFavoriteItemsNeoForge.isBypassKeyHeld(),
            phase
        );
        drawEngine.render(graphics);
    }

    private Slot findSlotAt(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        Slot lockSlot = NeoForgeLockOperationStateMachine.INSTANCE.findLockOperationSlot(screen, mouseX, mouseY);
        if (lockSlot != null) {
            return lockSlot;
        }

        Slot sophisticatedSlot = invokeSophisticatedFindSlot(screen, mouseX, mouseY);
        if (sophisticatedSlot != null) {
            return sophisticatedSlot;
        }

        return ClientContainerSlots.at(screen, mouseX, mouseY);
    }

    private Slot invokeSophisticatedFindSlot(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        if (!isSophisticatedStorageScreen(screen)) {
            return null;
        }

        try {
            Method method = screen.getClass().getMethod("getHoveredSlot", double.class, double.class);
            Object result = method.invoke(screen, mouseX, mouseY);
            return result instanceof Slot slot ? slot : null;
        } catch (ReflectiveOperationException e) {
            DebugLogger.debug("NeoForge lock-operation sophisticated slot lookup failed: {}", e.toString());
            return null;
        }
    }

    private boolean isSophisticatedStorageScreen(AbstractContainerScreen<?> screen) {
        Class<?> current = screen.getClass();
        while (current != null) {
            if ("net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase".equals(current.getName())) {
                return true;
            }
            current = current.getSuperclass();
        }
        return false;
    }

    private boolean isPlayerInventorySlot(Slot slot) {
        return NeoForgeSlotResolver.isPlayerInventorySlot(slot);
    }

    private boolean hasItem(Slot slot) {
        return NeoForgeSlotResolver.hasItem(slot);
    }

    private int getContainerSlotIndex(Slot slot) {
        return NeoForgeSlotResolver.getPlayerInventoryIndex(slot);
    }
}
