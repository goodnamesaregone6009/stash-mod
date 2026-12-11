package com.example.stash;

import com.mojang.brigadier.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;

/**
 * /deposit : opens a chest; closing it moves the contents into your stash.
 * /stash   : moves the stash contents into your inventory.
 * SINGLEPLAYER ONLY (client-environment mod + dedicated-server check).
 */
public class StashMod implements ModInitializer {
    private static final int ROWS = 6;

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> StashStorage.clearCache());

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> {
            dispatcher.register(Commands.literal("deposit").executes(ctx -> {
                CommandSourceStack source = ctx.getSource();
                if (source.getServer().isDedicatedServer()) {
                    source.sendFailure(Component.literal("/deposit only works in singleplayer."));
                    return 0;
                }
                ServerPlayer player = source.getPlayerOrException();
                SimpleContainer temp = new SimpleContainer(ROWS * 9);
                player.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, p) ->
                        new StashMenu(containerId, inventory, temp, ROWS, source.getServer()),
                    Component.literal("Deposit items")));
                return Command.SINGLE_SUCCESS;
            }));

            dispatcher.register(Commands.literal("stash").executes(ctx -> {
                CommandSourceStack source = ctx.getSource();
                if (source.getServer().isDedicatedServer()) {
                    source.sendFailure(Component.literal("/stash only works in singleplayer."));
                    return 0;
                }
                ServerPlayer player = source.getPlayerOrException();
                int[] result = StashStorage.withdraw(source.getServer(), player);
                int moved = result[0];
                int left = result[1];
                if (moved == 0 && left == 0) {
                    source.sendSystemMessage(Component.literal("Your stash is empty."));
                } else if (left == 0) {
                    source.sendSystemMessage(Component.literal("Moved " + moved + " items to your inventory."));
                } else {
                    source.sendSystemMessage(Component.literal(
                        "Moved " + moved + " items. Inventory full, " + left + " still in your stash."));
                }
                return Command.SINGLE_SUCCESS;
            }));
        });
    }
}
