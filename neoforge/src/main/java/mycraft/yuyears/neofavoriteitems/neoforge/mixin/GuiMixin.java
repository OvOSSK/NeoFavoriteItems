package mycraft.yuyears.neofavoriteitems.neoforge.mixin;

import mycraft.yuyears.neofavoriteitems.neoforge.render.NeoForgeOverlayRenderer;
import mycraft.yuyears.neofavoriteitems.render.HudSlotProbe;
import mycraft.yuyears.neofavoriteitems.render.OverlayRenderPhase;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class GuiMixin {
    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void neoFavoriteItems$renderBelowHotbarItem(GuiGraphicsExtractor graphics, int x, int y,
                                                         DeltaTracker deltaTracker, Player player,
                                                         ItemStack stack, int seed, CallbackInfo ci) {
        HudSlotProbe.enterGuiSlot();
        NeoForgeOverlayRenderer.renderHudSlot(graphics, player, stack, x, y, OverlayRenderPhase.BELOW_ITEM);
    }

    @Inject(method = "extractSlot", at = @At("RETURN"))
    private void neoFavoriteItems$renderAboveHotbarItem(GuiGraphicsExtractor graphics, int x, int y,
                                                         DeltaTracker deltaTracker, Player player,
                                                         ItemStack stack, int seed, CallbackInfo ci) {
        NeoForgeOverlayRenderer.renderHudSlot(graphics, player, stack, x, y, OverlayRenderPhase.ABOVE_ITEM);
        HudSlotProbe.exitGuiSlot();
    }
}
