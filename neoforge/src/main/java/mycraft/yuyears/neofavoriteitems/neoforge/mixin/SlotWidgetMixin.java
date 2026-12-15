package mycraft.yuyears.neofavoriteitems.neoforge.mixin;

import mycraft.yuyears.neofavoriteitems.neoforge.render.NeoForgeOverlayRenderer;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderPhase;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
public abstract class SlotWidgetMixin {
    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void neoFavoriteItems$renderBelowItem(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        NeoForgeOverlayRenderer.renderSlotWidget(graphics, (SlotWidget) (Object) this, OverlayRenderPhase.BELOW_ITEM);
    }
}
