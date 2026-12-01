package mycraft.yuyears.neofavoriteitems.neoforge.mixin;

import net.minecraft.world.Container;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = VanillaContainerWrapper.class, remap = false)
public interface VanillaContainerWrapperAccessor {
    @Accessor("container")
    Container neoFavoriteItems$getContainer();
}
