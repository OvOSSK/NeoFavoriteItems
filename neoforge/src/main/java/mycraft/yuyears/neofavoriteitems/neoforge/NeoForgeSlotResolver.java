package mycraft.yuyears.neofavoriteitems.neoforge;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;
import net.neoforged.neoforge.transfer.RangedResourceHandler;

import java.lang.reflect.Field;

public final class NeoForgeSlotResolver {
    private NeoForgeSlotResolver() {}

    public static boolean isPlayerInventorySlot(Slot slot) {
        var player = Minecraft.getInstance().player;
        return player != null && getPlayerInventoryIndex(slot) >= 0;
    }

    public static int getPlayerInventoryIndex(Slot slot) {
        var player = Minecraft.getInstance().player;
        if (player == null || slot == null) {
            return -1;
        }
        return resolvePlayerInventoryIndex(slot, player.getInventory());
    }

    public static boolean hasItem(Slot slot) {
        return slot.hasItem();
    }

    public static int resolvePlayerInventoryIndex(Slot slot, Inventory inventory) {
        Slot resolvedSlot = unwrapSlot(slot);
        if (resolvedSlot == null || inventory == null) {
            return -1;
        }
        if (resolvedSlot.container == inventory) {
            return resolvedSlot.getContainerSlot();
        }
        if (resolvedSlot instanceof ResourceHandlerSlot handlerSlot) {
            return resolveHandlerInventoryIndex(handlerSlot.getResourceHandler(), handlerSlot.getSlotIndex(), inventory);
        }
        return -1;
    }

    private static int resolveHandlerInventoryIndex(ResourceHandler<?> handler, int slot, Inventory inventory) {
        while (handler instanceof RangedResourceHandler<?> range) {
            Object start = readField(range, "start");
            Object delegate = readField(range, "delegate");
            if (!(start instanceof Integer offset) || !(delegate instanceof java.util.function.Supplier<?> supplier)
                || !(supplier.get() instanceof ResourceHandler<?> parent) || parent == handler) {
                return -1;
            }
            slot += offset;
            handler = parent;
        }
        if (handler == PlayerInventoryWrapper.of(inventory)) {
            return slot;
        }
        if (slot == 0 && handler instanceof WrappedInventorySlot wrapper && wrapper.neoFavoriteItems$container() == inventory) {
            return wrapper.neoFavoriteItems$inventoryIndex();
        }
        return -1;
    }

    private static Slot unwrapSlot(Slot slot) {
        if (slot == null) {
            return null;
        }

        Class<?> type = slot.getClass();
        while (type != null && type != Slot.class) {
            for (Field field : type.getDeclaredFields()) {
                if (!Slot.class.isAssignableFrom(field.getType())) {
                    continue;
                }

                try {
                    field.setAccessible(true);
                    Slot wrappedSlot = (Slot) field.get(slot);
                    if (wrappedSlot != null && wrappedSlot != slot) {
                        return wrappedSlot;
                    }
                } catch (IllegalAccessException ignored) {
                }
            }
            type = type.getSuperclass();
        }
        return slot;
    }

    private static Object readField(Object target, String name) {
        Class<?> type = target.getClass();
        while (type != null) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ignored) {
                type = type.getSuperclass();
            } catch (IllegalAccessException ignored) {
                return null;
            }
        }
        return null;
    }

}
