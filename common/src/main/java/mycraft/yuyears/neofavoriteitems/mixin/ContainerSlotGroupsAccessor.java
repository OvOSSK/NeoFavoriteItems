package mycraft.yuyears.neofavoriteitems.mixin;

import java.util.List;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerSlotGroupsAccessor {
    @Accessor("slotGroups")
    List<SlotGroup> neoFavoriteItems$getSlotGroups();
}
