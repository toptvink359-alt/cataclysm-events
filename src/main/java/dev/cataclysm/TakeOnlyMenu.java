package dev.cataclysm;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** Обычное окно сундука, в которое нельзя ничего положить. */
class TakeOnlyMenu extends ChestMenu {
    TakeOnlyMenu(int id, Inventory inventory, Container container) {
        super(MenuType.GENERIC_9x3, id, inventory, container, 3);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        boolean top = slot >= 0 && slot < 27;
        if (top && !getCarried().isEmpty()) return;
        if (top && type == ClickType.SWAP && !player.getInventory().getItem(button).isEmpty()) return;
        super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return slot < 27 ? super.quickMoveStack(player, slot) : ItemStack.EMPTY;
    }
}
