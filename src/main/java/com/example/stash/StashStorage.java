package com.example.stash;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Unlimited stash, saved to <world>/stash/<player uuid>.json */
public final class StashStorage {
    private static final Logger LOGGER = LoggerFactory.getLogger("stash");
    private static final Map<UUID, List<ItemStack>> CACHE = new HashMap<>();

    private StashStorage() {}

    public static void clearCache() {
        CACHE.clear();
    }

    private static List<ItemStack> get(MinecraftServer server, UUID id) {
        return CACHE.computeIfAbsent(id, k -> load(server, k));
    }

    public static void deposit(MinecraftServer server, UUID id, ItemStack stack) {
        List<ItemStack> list = get(server, id);
        ItemStack remaining = stack.copy();
        for (ItemStack existing : list) {
            if (remaining.isEmpty()) break;
            if (ItemStack.isSameItemSameComponents(existing, remaining)) {
                int room = existing.getMaxStackSize() - existing.getCount();
                if (room > 0) {
                    int move = Math.min(room, remaining.getCount());
                    existing.grow(move);
                    remaining.shrink(move);
                }
            }
        }
        if (!remaining.isEmpty()) {
            list.add(remaining);
        }
        save(server, id, list);
    }

    /** Returns {moved, leftInStash}. Only removes from the stash what really arrived in the inventory. */
    public static int[] withdraw(MinecraftServer server, ServerPlayer player) {
        UUID id = player.getUUID();
        List<ItemStack> list = get(server, id);
        int moved = 0;
        Iterator<ItemStack> it = list.iterator();
        while (it.hasNext()) {
            ItemStack stack = it.next();
            int before = countMatching(player, stack);
            player.getInventory().add(stack.copy()); // work on a copy; don't trust what happens to it
            int arrived = countMatching(player, stack) - before;
            if (arrived > 0) {
                stack.shrink(arrived);
                moved += arrived;
            }
            if (stack.isEmpty()) {
                it.remove();
            }
        }
        int left = 0;
        for (ItemStack s : list) left += s.getCount();
        save(server, id, list);
        return new int[] { moved, left };
    }

    private static int countMatching(ServerPlayer player, ItemStack target) {
        int total = 0;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && ItemStack.isSameItemSameComponents(s, target)) {
                total += s.getCount();
            }
        }
        return total;
    }

    private static Path file(MinecraftServer server, UUID id) {
        return server.getWorldPath(LevelResource.ROOT).resolve("stash").resolve(id + ".json");
    }

    private static List<ItemStack> load(MinecraftServer server, UUID id) {
        List<ItemStack> list = new ArrayList<>();
        Path path = file(server, id);
        if (!Files.exists(path)) return list;
        try {
            var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            JsonArray array = JsonParser.parseString(Files.readString(path)).getAsJsonArray();
            for (JsonElement element : array) {
                ItemStack.CODEC.parse(ops, element).result().ifPresent(list::add);
            }
        } catch (Exception e) {
            LOGGER.error("Could not load stash from {}", path, e);
        }
        return list;
    }

    private static void save(MinecraftServer server, UUID id, List<ItemStack> list) {
        Path path = file(server, id);
        try {
            var ops = server.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            JsonArray array = new JsonArray();
            for (ItemStack stack : list) {
                ItemStack.CODEC.encodeStart(ops, stack).result().ifPresent(array::add);
            }
            Files.createDirectories(path.getParent());
            Files.writeString(path, array.toString());
        } catch (Exception e) {
            LOGGER.error("Could not save stash to {}", path, e);
        }
    }
}
