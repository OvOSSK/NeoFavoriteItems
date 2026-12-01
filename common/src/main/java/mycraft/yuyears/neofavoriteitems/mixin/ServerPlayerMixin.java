package mycraft.yuyears.neofavoriteitems.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @WrapMethod(method = "drop(Z)V")
    private void neoFavoriteItems$runSelectedSlotDrop(boolean wholeStack, Operation<Void> original) {
        ServerFavoriteService.runSelectedSlotDrop((ServerPlayer) (Object) this, () -> original.call(wholeStack));
    }

    @Inject(method = "restoreFrom", at = @At("HEAD"))
    private void neoFavoriteItems$beginRespawnInventoryRestoreBypass(ServerPlayer oldPlayer, boolean keepEverything, CallbackInfo ci) {
        ServerFavoriteService.beginRespawnInventoryRestoreBypass((ServerPlayer) (Object) this, keepEverything);
    }

    @Inject(method = "restoreFrom", at = @At("RETURN"))
    private void neoFavoriteItems$endRespawnInventoryRestoreBypass(ServerPlayer oldPlayer, boolean keepEverything, CallbackInfo ci) {
        ServerFavoriteService.endRespawnInventoryRestoreBypass((ServerPlayer) (Object) this, keepEverything);
    }
}
