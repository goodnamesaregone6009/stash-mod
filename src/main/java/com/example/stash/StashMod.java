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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * /stash : opens an infinite-copy chest. SINGLEPLAYER ONLY.
 * The mod is client-environment-only (fabric.mod.json) and the command
 * additionally refuses to run on any dedicated server.
 */
public class StashMod implements ModInitializer {
    private static final int ROWS = 6;
    // Contents live for this game session (cleared when the world closes).
    private static final Map<UUID, SimpleContainer> STASHES = new HashMap<>();

    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> STASHES.clear());

        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) ->
            dispatcher.register(Commands.literal("stash").executes(ctx -> {
                CommandSourceStack source = ctx.getSource();
                if (source.getServer().isDedicatedServer()) {
                    source.sendFailure(Component.literal("/stash only works in singleplayer."));
                    return 0;
                }
                ServerPlayer player = source.getPlayerOrException();
                SimpleContainer container = STASHES.computeIfAbsent(
                    player.getUUID(), id -> new SimpleContainer(ROWS * 9));
                player.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, p) -> new StashMenu(containerId, inventory, container, ROWS),
                    Component.literal("Stash")));
                return Command.SINGLE_SUCCESS;
            })));
    }
}
