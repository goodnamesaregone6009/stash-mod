package com.example.stash;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** A normal chest menu. When it closes, everything inside is moved into the stash. */
public class StashMenu extends ChestMenu {
    private final Container depositContainer;
    private final MinecraftServer server;

    public StashMenu(int containerId, Inventory playerInventory, Container container,
                     int rows, MinecraftServer server) {
        super(menuTypeFor(rows), containerId, playerInventory, container, rows);
        this.depositContainer = container;
        this.server = server;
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
    public void removed(Player player) {
        super.removed(player); // returns anything on your cursor to you first

        if (player instanceof ServerPlayer serverPlayer) {
            int total = 0;
            for (int i = 0; i < depositContainer.getContainerSize(); i++) {
                ItemStack stack = depositContainer.getItem(i);
                if (!stack.isEmpty()) {
                    total += stack.getCount();
                    StashStorage.deposit(server, serverPlayer.getUUID(), stack.copy());
                    depositContainer.setItem(i, ItemStack.EMPTY);
                }
            }
            if (total > 0) {
                    serverPlayer.level().playSound(null, serverPlayer.blockPosition(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 1.0f, 1.0f);
                serverPlayer.sendSystemMessage(Component.literal("Deposited " + total + " items into your stash."));
            }
        }
    }
}
