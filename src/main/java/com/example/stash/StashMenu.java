package com.example.stash;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/**
 * A chest menu where picking up from a stash slot copies the item instead of
 * removing it. Shift-click out (QUICK_MOVE) behaves normally and removes it.
 */
public class StashMenu extends ChestMenu {
    private final int stashSlots;

    public StashMenu(int containerId, Inventory playerInventory, Container container, int rows) {
        super(menuTypeFor(rows), containerId, playerInventory, container, rows);
        this.stashSlots = rows * 9;
    }

    private static MenuType<ChestMenu> menuTypeFor(int rows) {
        return switch (rows) {
            case 1 -> MenuType.GENERIC_9x1;
            case 2 -> MenuType.GENERIC_9x2;
            case 3 -> MenuType.GENERIC_9x3;
            case 4 -> MenuType.GENERIC_9x4;
            case 5 -> MenuType.GENERIC_9x5;
            default -> MenuType.GENERIC_9x6;
        };
    }

    @Override
    public void clicked(int slotId, int button, ContainerInput input, Player player) {
        boolean inStash = slotId >= 0 && slotId < stashSlots;

        if (inStash && input == ContainerInput.PICKUP && getCarried().isEmpty()) {
            ItemStack inSlot = this.slots.get(slotId).getItem();
            if (!inSlot.isEmpty()) {
                // Left click: copy the whole stack. Right click: copy a single item.
                ItemStack copy = inSlot.copy();
                if (button == 1) {
                    copy.setCount(1);
                }
                setCarried(copy);
                return; // original stays in the stash
            }
        }

        // Everything else (shift-click, placing items in, inventory slots, etc.) is vanilla.
        super.clicked(slotId, button, input, player);
    }
}
