package mycraft.yuyears.neofavoriteitems.fabric;

import java.util.function.Consumer;
import mycraft.yuyears.neofavoriteitems.ConfigManager;
import mycraft.yuyears.neofavoriteitems.FavoritesManager;
import mycraft.yuyears.neofavoriteitems.NeoFavoriteItemsConfig;
import mycraft.yuyears.neofavoriteitems.ServerRulesSnapshot;
import mycraft.yuyears.neofavoriteitems.application.ServerFavoriteService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

public class LockedSlotInteractionGameTest {
    private static final int LOCKED = InventoryMenu.USE_ROW_SLOT_START;
    private static final int OTHER = LOCKED + 1;
    private static final int EMPTY = LOCKED + 2;

    @GameTest
    public void cursorExchangeAndRightClickWithScreenshotRules(GameTestHelper helper) {
        verify(helper, test -> {
            test.rules.general.autoUnlockEmptySlots = true;
            test.rules.lockBehavior.preventClick = false;
            test.rules.lockBehavior.preventSwap = false;
            test.inventory().setItem(0, diamonds(11));
            test.inventory().setItem(1, iron(7));
            test.lock(0);
            test.click(OTHER, 0, ContainerInput.PICKUP);
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), diamonds(11), "Cursor after exchange");
            test.stack(test.inventory().getItem(0), iron(7), "Locked slot after exchange");
            helper.assertTrue(FavoritesManager.getInstance().isSlotFavorite(0), "Occupied slot retains its lock");
            test.click(OTHER, 0, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), ItemStack.EMPTY, "Cursor after putting back exchanged stack");
            test.stack(test.inventory().getItem(1), diamonds(11), "Exchanged stack after putting it back");

            test.click(LOCKED, 1, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), iron(4), "Cursor after right-click pickup");
            test.stack(test.inventory().getItem(0), iron(3), "Locked slot after right-click pickup");
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.inventory().getItem(0), iron(7), "Merge back into locked slot");
            test.click(LOCKED, 0, ContainerInput.QUICK_MOVE);
            test.click(LOCKED, 1, ContainerInput.THROW);
            test.inventory().setItem(0, ItemStack.EMPTY);
            test.stack(test.inventory().getItem(0), iron(7), "Quick move, drop and external writes remain blocked");
        });
    }

    @GameTest
    public void defaultProtectionAndIndependentNumberKeySwaps(GameTestHelper helper) {
        verify(helper, test -> {
            test.inventory().setItem(0, diamonds(11));
            test.inventory().setItem(1, iron(7));
            test.lock(0);
            test.click(OTHER, 0, ContainerInput.PICKUP);
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), iron(7), "Blocked click preserves cursor");
            test.stack(test.inventory().getItem(0), diamonds(11), "Blocked click preserves slot");
            test.click(OTHER, 0, ContainerInput.PICKUP);
            test.click(LOCKED, 1, ContainerInput.SWAP);
            test.stack(test.inventory().getItem(0), diamonds(11), "Default protection blocks hotbar swap");

            test.rules.lockBehavior.preventSwap = false;
            test.click(LOCKED, 1, ContainerInput.SWAP);
            test.stack(test.inventory().getItem(0), iron(7), "Allowed hotbar swap updates locked slot");
            test.stack(test.inventory().getItem(1), diamonds(11), "Allowed hotbar swap updates partner");

            var chest = new SimpleContainer(9);
            chest.setItem(0, diamonds(5));
            var chestMenu = new ChestMenu(MenuType.GENERIC_9x1, 1, test.inventory(), chest, 1);
            chestMenu.clicked(0, 0, ContainerInput.SWAP, test.player);
            test.stack(test.inventory().getItem(0), diamonds(5), "Swap from chest updates a locked hotbar partner");
            test.stack(chest.getItem(0), iron(7), "Swap from chest receives the old hotbar stack");

            test.inventory().setItem(40, iron(4));
            test.lock(40);
            test.click(OTHER, 40, ContainerInput.SWAP);
            test.stack(test.inventory().getItem(40), diamonds(11), "Allowed offhand swap updates locked offhand");
            test.stack(test.inventory().getItem(1), iron(4), "Allowed offhand swap updates hotbar");
        });
    }

    @GameTest
    public void dragUsesItsOwnRuleAndConservesBothStacks(GameTestHelper helper) {
        verify(helper, test -> {
            test.inventory().setItem(0, iron(2));
            test.inventory().setItem(1, iron(3));
            test.lock(0);
            test.menu().setCarried(iron(8));
            test.drag();
            test.stack(test.inventory().getItem(0), iron(2), "Blocked drag must leave the locked slot alone");
            test.stack(test.inventory().getItem(1), iron(11), "Unlocked slot remains eligible for a blocked drag target");

            test.rules.lockBehavior.preventDrag = false;
            test.menu().setCarried(iron(8));
            test.drag();
            test.stack(test.inventory().getItem(0), iron(6), "Allowed drag includes the locked slot");
            test.stack(test.inventory().getItem(1), iron(15), "Allowed drag shares stacks evenly");
            test.stack(test.menu().getCarried(), ItemStack.EMPTY, "No carried stack remains after drag");
        });
    }

    @GameTest
    public void pickupAllAndEmptySlotPolicies(GameTestHelper helper) {
        verify(helper, test -> {
            test.rules.lockBehavior.preventClick = false;
            test.inventory().setItem(0, iron(3));
            test.inventory().setItem(1, iron(5));
            test.lock(0);
            test.menu().setCarried(iron(1));
            test.click(EMPTY, 0, ContainerInput.PICKUP_ALL);
            test.stack(test.menu().getCarried(), iron(9), "Allowed double-click picks up both stacks");
            test.stack(test.inventory().getItem(0), ItemStack.EMPTY, "Double-click empties the locked source");
            helper.assertTrue(FavoritesManager.getInstance().isSlotFavorite(0), "An empty lock is retained under default policy");

            test.rules.lockBehavior.preventClick = true;
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), iron(9), "Denied insertion preserves cursor");
            test.stack(test.inventory().getItem(0), ItemStack.EMPTY, "Locked empty slot rejects insertion");
            helper.assertTrue(test.inventory().getFreeSlot() != 0, "Automatic pickup skips a protected empty slot");

            test.rules.general.allowItemsIntoLockedEmptySlots = true;
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.inventory().getItem(0), iron(9), "Allowed insertion fills the locked empty slot");
            helper.assertTrue(FavoritesManager.getInstance().isSlotFavorite(0), "Allowed insertion retains the empty slot's lock");

            test.rules.general.autoUnlockEmptySlots = true;
            test.rules.lockBehavior.preventClick = false;
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.inventory().getItem(0), iron(9), "Auto-unlocked slot accepts the restored stack");
            helper.assertTrue(!FavoritesManager.getInstance().isSlotFavorite(0), "Auto-unlock clears the lock after pickup empties the slot");
        });
    }

    @GameTest
    public void quickMoveAndShiftClickRespectConfiguration(GameTestHelper helper) {
        verify(helper, test -> {
            test.inventory().setItem(0, diamonds(11));
            test.lock(0);
            test.rules.lockBehavior.preventQuickMove = false;
            test.click(LOCKED, 0, ContainerInput.QUICK_MOVE);
            test.stack(test.inventory().getItem(0), diamonds(11), "Shift-click protection blocks the source");
            test.rules.lockBehavior.preventShiftClick = false;
            test.click(LOCKED, 0, ContainerInput.QUICK_MOVE);
            test.stack(test.inventory().getItem(0), ItemStack.EMPTY, "Allowed Shift-click removes the source stack");
            test.stack(test.inventory().getItem(9), diamonds(11), "Allowed Shift-click transfers the complete stack");
        });
    }

    @GameTest
    public void chestTransferSkipsProtectedTargets(GameTestHelper helper) {
        verify(helper, test -> {
            test.inventory().setItem(0, diamonds(11));
            test.lock(0);
            var chest = new SimpleContainer(9);
            chest.setItem(0, diamonds(5));
            var menu = new ChestMenu(MenuType.GENERIC_9x1, 1, test.inventory(), chest, 1);
            menu.clicked(0, 0, ContainerInput.QUICK_MOVE, test.player);
            test.stack(test.inventory().getItem(0), diamonds(11), "Quick move skips a protected merge target");
            test.stack(test.inventory().getItem(8), diamonds(5), "Quick move transfers all items to an unlocked slot");
            test.stack(chest.getItem(0), ItemStack.EMPTY, "Chest source was fully transferred");

            test.inventory().setItem(8, ItemStack.EMPTY);
            test.rules.lockBehavior.preventQuickMove = false;
            chest.setItem(0, diamonds(5));
            menu.clicked(0, 0, ContainerInput.QUICK_MOVE, test.player);
            test.stack(test.inventory().getItem(0), diamonds(16), "Disabling quick move protection permits the locked merge target");
            test.stack(chest.getItem(0), ItemStack.EMPTY, "Merged chest source was fully transferred");
        });
    }

    @GameTest
    public void dropAndDeathProtectionRespectConfiguration(GameTestHelper helper) {
        verify(helper, test -> {
            test.inventory().setItem(0, diamonds(11));
            test.inventory().setItem(1, iron(7));
            test.lock(0);
            test.click(LOCKED, 0, ContainerInput.THROW);
            test.stack(test.inventory().getItem(0), diamonds(11), "Default drop protection keeps the stack");
            test.rules.lockBehavior.preventDrop = false;
            test.click(LOCKED, 0, ContainerInput.THROW);
            test.stack(test.inventory().getItem(0), diamonds(10), "Allowed drop removes exactly one item");

            test.rules.deathBehavior.preserveLockedSlotContents = true;
            test.dropInventoryOnDeath();
            test.stack(test.inventory().getItem(0), diamonds(10), "Death protection preserves locked slot");
            test.stack(test.inventory().getItem(1), ItemStack.EMPTY, "Death protection still clears unlocked slots");
            test.rules.deathBehavior.preserveLockedSlotContents = false;
            test.dropInventoryOnDeath();
            test.stack(test.inventory().getItem(0), ItemStack.EMPTY, "Disabled death protection clears locked slot");
        });
    }

    @GameTest
    public void bypassMustBeHeldAndAllowed(GameTestHelper helper) {
        verify(helper.makeMockServerPlayerInLevel(), helper, test -> {
            test.inventory().setItem(0, diamonds(11));
            test.lock(0);
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), ItemStack.EMPTY, "Without bypass the default rules deny pickup");
            ServerFavoriteService.updateBypassState((ServerPlayer) test.player, true);
            test.rules.lockBehavior.allowBypassWithKey = false;
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), ItemStack.EMPTY, "A disabled bypass key does not override protection");
            test.rules.lockBehavior.allowBypassWithKey = true;
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.stack(test.menu().getCarried(), diamonds(11), "Holding the allowed bypass key enables pickup");
            test.stack(test.inventory().getItem(0), ItemStack.EMPTY, "Bypassed pickup empties the source");
            test.click(LOCKED, 0, ContainerInput.PICKUP);
            test.click(LOCKED, 0, ContainerInput.THROW);
            test.stack(test.inventory().getItem(0), diamonds(10), "Menu drop can use the bypass key");
            ServerFavoriteService.updateBypassState((ServerPlayer) test.player, false);
            test.click(LOCKED, 0, ContainerInput.THROW);
            test.stack(test.inventory().getItem(0), diamonds(10), "Cleared bypass restores menu drop protection");
        });
    }

    @GameTest
    public void survivalHotbarDropAndOffhandPacketsRespectRules(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        player.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        verify(player, helper, test -> {
            test.inventory().setItem(0, diamonds(11));
            test.inventory().setItem(40, iron(7));
            test.lock(0);
            var drop = new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.DROP_ITEM, BlockPos.ZERO, Direction.DOWN
            );
            var dropAll = new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.DROP_ALL_ITEMS, BlockPos.ZERO, Direction.DOWN
            );
            var swap = new ServerboundPlayerActionPacket(
                ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN
            );
            player.connection.handlePlayerAction(drop);
            player.connection.handlePlayerAction(swap);
            test.stack(test.inventory().getItem(0), diamonds(11), "Default rules block hotbar drop and offhand swap");
            ServerFavoriteService.updateBypassState(player, true);
            player.connection.handlePlayerAction(drop);
            player.connection.handlePlayerAction(dropAll);
            player.connection.handlePlayerAction(swap);
            test.stack(test.inventory().getItem(0), diamonds(11), "Held menu bypass cannot allow world drops or offhand swaps");
            test.stack(test.inventory().getItem(40), iron(7), "World offhand swap keeps the offhand stack");
            test.rules.lockBehavior.preventDrop = false;
            player.connection.handlePlayerAction(drop);
            test.stack(test.inventory().getItem(0), diamonds(10), "Allowing drop works outside inventory screens");
            test.rules.lockBehavior.preventSwap = false;
            player.connection.handlePlayerAction(swap);
            test.stack(test.inventory().getItem(0), iron(7), "Offhand swap updates selected slot");
            test.stack(test.inventory().getItem(40), diamonds(10), "Offhand swap updates offhand");
        });
    }

    @GameTest
    public void creativeSlotPacketUsesClickProtection(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        verify(player, helper, test -> {
            player.getAbilities().instabuild = true;
            test.inventory().setItem(0, diamonds(11));
            test.lock(0);
            player.connection.handleSetCreativeModeSlot(new ServerboundSetCreativeModeSlotPacket(LOCKED, iron(7)));
            test.stack(test.inventory().getItem(0), diamonds(11), "Creative updates respect click protection");
            test.rules.lockBehavior.preventClick = false;
            player.connection.handleSetCreativeModeSlot(new ServerboundSetCreativeModeSlotPacket(LOCKED, iron(7)));
            test.stack(test.inventory().getItem(0), iron(7), "Allowed creative slot updates use the click rule");
        });
    }

    @GameTest
    public void togglingFavoritesFollowsEmptySlotPolicy(GameTestHelper helper) {
        var player = helper.makeMockServerPlayerInLevel();
        verify(player, helper, test -> {
            test.rules.general.lockEmptySlots = false;
            helper.assertTrue(!ServerFavoriteService.toggleFavorite(player, 0).accepted(), "Configuration may forbid locking empty slots");
            test.rules.general.lockEmptySlots = true;
            test.rules.general.autoUnlockEmptySlots = true;
            helper.assertTrue(!ServerFavoriteService.toggleFavorite(player, 0).accepted(), "Auto-unlock forbids creating a new empty lock");
            test.rules.general.autoUnlockEmptySlots = false;
            helper.assertTrue(ServerFavoriteService.toggleFavorite(player, 0).accepted(), "Settings permit adding an empty lock");
            helper.assertTrue(ServerFavoriteService.getFavoritesFor(player).contains(0), "Server records the newly locked slot");
            helper.assertTrue(ServerFavoriteService.toggleFavorite(player, 0).accepted(), "The same slot can be unlocked");
            helper.assertTrue(ServerFavoriteService.getFavoritesFor(player).isEmpty(), "Server removes the unlocked slot");
            test.inventory().setItem(0, diamonds(11));
            test.rules.general.lockEmptySlots = false;
            helper.assertTrue(ServerFavoriteService.toggleFavorite(player, 0).accepted(), "Occupied slots can still be locked");
        });
    }

    private static void verify(GameTestHelper helper, Consumer<Fixture> exercise) {
        verify(helper.makeMockPlayer(GameType.SURVIVAL), helper, exercise);
    }

    private static void verify(Player player, GameTestHelper helper, Consumer<Fixture> exercise) {
        var config = ConfigManager.getInstance().getConfig();
        var previous = ServerRulesSnapshot.from(config);
        var favorites = FavoritesManager.getStateService();
        favorites.setPlayer(player.getUUID());
        try {
            ServerRulesSnapshot.from(new NeoFavoriteItemsConfig()).applyTo(config);
            exercise.accept(new Fixture(helper, config, player));
        } finally {
            previous.applyTo(config);
            favorites.removePlayer(player.getUUID());
            favorites.useClientState();
            ServerFavoriteService.clearPlayerState(player);
        }
        helper.succeed();
    }

    private static ItemStack diamonds(int count) {
        return new ItemStack(Items.DIAMOND, count);
    }

    private static ItemStack iron(int count) {
        return new ItemStack(Items.IRON_INGOT, count);
    }

    private record Fixture(GameTestHelper helper, NeoFavoriteItemsConfig rules, Player player) {
        Inventory inventory() {
            return player.getInventory();
        }

        InventoryMenu menu() {
            return player.inventoryMenu;
        }

        void lock(int slot) {
            FavoritesManager.getInstance().setSlotFavorite(slot, true);
        }

        void click(int slot, int button, ContainerInput input) {
            menu().clicked(slot, button, input, player);
        }

        void drag() {
            click(AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, AbstractContainerMenu.getQuickcraftMask(0, 0), ContainerInput.QUICK_CRAFT);
            click(LOCKED, AbstractContainerMenu.getQuickcraftMask(1, 0), ContainerInput.QUICK_CRAFT);
            click(OTHER, AbstractContainerMenu.getQuickcraftMask(1, 0), ContainerInput.QUICK_CRAFT);
            click(AbstractContainerMenu.SLOT_CLICKED_OUTSIDE, AbstractContainerMenu.getQuickcraftMask(2, 0), ContainerInput.QUICK_CRAFT);
        }

        void dropInventoryOnDeath() {
            ServerFavoriteService.beginDeathDropPreservation(player);
            try {
                inventory().dropAll();
            } finally {
                ServerFavoriteService.endDeathDropPreservation(player);
            }
        }

        void stack(ItemStack actual, ItemStack expected, String message) {
            helper.assertTrue(ItemStack.matches(actual, expected), message + ": expected " + expected + ", got " + actual);
        }
    }
}
