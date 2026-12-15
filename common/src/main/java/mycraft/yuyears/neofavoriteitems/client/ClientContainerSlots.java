package mycraft.yuyears.neofavoriteitems.client;

import java.util.stream.Stream;
import mycraft.yuyears.neofavoriteitems.mixin.ContainerSlotGroupsAccessor;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;

public final class ClientContainerSlots {
    private ClientContainerSlots() {}

    public static Stream<SlotWidget> visibleWidgets(AbstractContainerScreen<?> screen) {
        return ((ContainerSlotGroupsAccessor) screen).neoFavoriteItems$getSlotGroups().stream()
            .filter(SlotGroup::isVisible)
            .flatMap(group -> group.children().stream())
            .filter(widget -> widget.isVisible() && widget.slot().isActive());
    }

    public static Slot at(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        return visibleWidgets(screen)
            .filter(widget -> widget.isActive()
                && mouseX >= widget.getX() && mouseX < widget.getX() + widget.getWidth()
                && mouseY >= widget.getY() && mouseY < widget.getY() + widget.getHeight())
            .map(SlotWidget::slot).findFirst().orElse(null);
    }
}
