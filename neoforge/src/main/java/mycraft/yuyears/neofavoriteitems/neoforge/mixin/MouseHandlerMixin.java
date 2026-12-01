package mycraft.yuyears.neofavoriteitems.neoforge.mixin;

import net.minecraft.client.input.MouseButtonInfo;
import org.lwjgl.sdl.SDLMouse;
import mycraft.yuyears.neofavoriteitems.DebugLogger;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoFavoriteItemsNeoForge;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeLockOperationStateMachine;
import mycraft.yuyears.neofavoriteitems.neoforge.NeoForgeMouseTweaksBridge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = net.minecraft.client.MouseHandler.class, priority = 2000)
public abstract class MouseHandlerMixin {
    @Shadow
    private double xpos;

    @Shadow
    private double ypos;

    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void neoFavoriteItems$handleLockOperationPress(long window, MouseButtonInfo button, int action, CallbackInfo ci) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getWindow().handle() != window
            || button.button() != SDLMouse.SDL_BUTTON_LEFT
            || action != 1
            || !(minecraft.gui.screen() instanceof AbstractContainerScreen<?>)
            || !NeoFavoriteItemsNeoForge.isLockOperationKeyHeld()) {
            return;
        }

        double scaledMouseX = net.minecraft.client.MouseHandler.getScaledXPos(minecraft.getWindow(), xpos);
        double scaledMouseY = net.minecraft.client.MouseHandler.getScaledYPos(minecraft.getWindow(), ypos);
        if (NeoForgeLockOperationStateMachine.INSTANCE.beginPress(scaledMouseX, scaledMouseY, "mouse-handler")) {
            if (NeoForgeMouseTweaksBridge.isAvailable()) {
                DebugLogger.debug(
                    "NeoForge mouse handler press primed lock state machine for Mouse Tweaks: mouseX={} mouseY={}",
                    scaledMouseX,
                    scaledMouseY
                );
            } else {
                DebugLogger.debug("NeoForge mouse handler press consumed by lock state machine: mouseX={} mouseY={}", scaledMouseX, scaledMouseY);
                ci.cancel();
            }
        }
    }
}
