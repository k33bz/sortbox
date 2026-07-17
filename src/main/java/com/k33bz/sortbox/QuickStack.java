package com.k33bz.sortbox;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Terraria-style quick stack: on chest sort, items from the player's MAIN inventory move into
 * the chest — but only item types the chest already holds. The hotbar, armor, and offhand are
 * never touched, so tools and carried essentials stay put.
 */
public final class QuickStack {

    /** Player main storage is rows 1-3 (indices 9-35); 0-8 is the hotbar. */
    public static final int MAIN_START = 9;
    public static final int MAIN_END = 36; // exclusive

    private QuickStack() {
    }

    /** @return total item count moved into the container. */
    public static int run(ServerPlayer player, Container chest) {
        Inventory inv = player.getInventory();
        int end = Math.min(MAIN_END, inv.getContainerSize());
        int moved = 0;
        for (int i = MAIN_START; i < end; i++) {
            if (Inventory.isHotbarSlot(i)) {
                continue; // layout paranoia: never drain the hotbar
            }
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || !containerHas(chest, stack)) {
                continue;
            }
            int before = stack.getCount();
            ItemStack rest = insert(chest, stack);
            if (rest.getCount() != before) {
                inv.setItem(i, rest);
                moved += before - rest.getCount();
            }
        }
        if (moved > 0) {
            inv.setChanged();
            chest.setChanged();
        }
        return moved;
    }

    private static boolean containerHas(Container c, ItemStack stack) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            ItemStack existing = c.getItem(i);
            if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack)) {
                return true;
            }
        }
        return false;
    }

    /** Top off matching partial stacks, then take one empty slot. Returns what didn't fit. */
    private static ItemStack insert(Container c, ItemStack stack) {
        ItemStack rest = stack.copy();
        for (int i = 0; i < c.getContainerSize() && !rest.isEmpty(); i++) {
            ItemStack existing = c.getItem(i);
            if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, rest)) {
                continue;
            }
            int space = existing.getMaxStackSize() - existing.getCount();
            if (space <= 0) {
                continue;
            }
            int take = Math.min(space, rest.getCount());
            c.setItem(i, existing.copyWithCount(existing.getCount() + take));
            rest.shrink(take);
        }
        if (!rest.isEmpty()) {
            // A source stack never exceeds its own max size, so one empty slot always fits it.
            for (int i = 0; i < c.getContainerSize(); i++) {
                if (c.getItem(i).isEmpty()) {
                    c.setItem(i, rest);
                    return ItemStack.EMPTY;
                }
            }
        }
        return rest;
    }
}
