
package mycraft.yuyears.neofavoriteitems.fabric.render;

import mycraft.yuyears.neofavoriteitems.fabric.FabricSlotResolver;
import mycraft.yuyears.neofavoriteitems.fabric.NeoFavoriteItemsFabricClient;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.domain.LogicalSlotIndex;
import mycraft.yuyears.neofavoriteitems.integration.SlotMappingService;
import mycraft.yuyears.neofavoriteitems.render.HotbarSlotLayout;
import mycraft.yuyears.neofavoriteitems.render.HudSlotProbe;
import mycraft.yuyears.neofavoriteitems.render.HudSlotLayouts;
import mycraft.yuyears.neofavoriteitems.render.OverlayProfile;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderer;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderPhase;
import mycraft.yuyears.neofavoriteitems.render.SlotRenderTarget;
import mycraft.yuyears.neofavoriteitems.render.pipeline.OverlayDrawEngine;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import mycraft.yuyears.neofavoriteitems.client.ClientContainerSlots;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import mycraft.yuyears.neofavoriteitems.common.util.ReflectionHelper;

public class FabricOverlayRenderer extends OverlayRenderer {
    private static FabricOverlayRenderer instance;
    private final OverlayDrawEngine drawEngine = new OverlayDrawEngine();

    public FabricOverlayRenderer() {
        instance = this;
        registerHudEvents();
        DebugLogger.debug("Fabric overlay renderer registered");
    }

    private void registerHudEvents() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
            Identifier.fromNamespaceAndPath("neo_favorite_items", "hotbar"),
            this::renderHotbarOverlays);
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
        OverlayProfile profile = resolveProfile(target, isHoldingBypassKey, isHoldingLockOperationKey);
        if (profile != null) {
            drawEngine.renderOne(context, target, profile);
        }
    }

    private void submitHudSlotOverlay(SlotRenderTarget target, boolean isHoldingBypassKey, OverlayRenderPhase phase) {
        OverlayProfile profile = resolveHudProfile(target, isHoldingBypassKey);
        if (profile != null) drawEngine.submit(target, profile, phase);
    }

    public static void renderScreenAbove(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
        if (instance != null) instance.renderScreenAboveInternal(screen, graphics);
    }

    private void renderScreenAboveInternal(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
        NeoFavoriteItemsFabricClient.logKeyStatesIfChanged();
        drawEngine.beginFrame();
        boolean bypassHeld = NeoFavoriteItemsFabricClient.isBypassKeyHeld();
        boolean lockKeyHeld = NeoFavoriteItemsFabricClient.isLockOperationKeyHeld();
        ClientContainerSlots.visibleWidgets(screen).forEach(widget -> {
            SlotRenderTarget target = resolveWidgetTarget(widget);
            if (target != null) {
                OverlayProfile profile = resolveProfile(target, bypassHeld, lockKeyHeld);
                if (profile != null) drawEngine.submit(target, profile, OverlayRenderPhase.ABOVE_ITEM);
            }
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
        var player = Minecraft.getInstance().player;
        if (player == null || !FabricSlotResolver.isPlayerInventorySlot(slot, player)) return null;
        var logicalSlot = SlotMappingService.fromPlayerInventoryIndex(FabricSlotResolver.getPlayerInventoryIndex(slot));
        if (logicalSlot.isEmpty()) return null;
        boolean hasItem = FabricSlotResolver.hasItem(slot);
        if (!isLockableSlot(logicalSlot.get(), hasItem) && !shouldRenderOverlay(logicalSlot.get())) return null;
        return SlotRenderTarget.standard(
            logicalSlot.get(), hasItem, widget.getX() + 1, widget.getY() + 1
        );
    }

    private void renderSlotWidgetInternal(GuiGraphicsExtractor graphics, SlotWidget widget, OverlayRenderPhase phase) {
        SlotRenderTarget target = resolveWidgetTarget(widget);
        if (target == null) return;
        OverlayProfile profile = resolveProfile(
            target,
            NeoFavoriteItemsFabricClient.isBypassKeyHeld(),
            NeoFavoriteItemsFabricClient.isLockOperationKeyHeld()
        );
        if (profile != null) drawEngine.renderOne(graphics, target, profile, phase);
    }

    public void renderHotbarOverlays(GuiGraphicsExtractor context) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.gui.hud.isHidden()) {
            return;
        }

        int screenWidth = client.getWindow().getGuiScaledWidth();
        int screenHeight = client.getWindow().getGuiScaledHeight();
        boolean isHoldingBypassKey = NeoFavoriteItemsFabricClient.isBypassKeyHeld();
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
            NeoFavoriteItemsFabricClient.isBypassKeyHeld(),
            phase
        );
        drawEngine.render(graphics);
    }

}
