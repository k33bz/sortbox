package com.k33bz.sortbox;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;

import java.util.Locale;

/**
 * Turns a detected double-click into a sort. The clicked slot's backing container decides
 * the target: the player's own inventory sorts its main storage (rows 1-3, hotbar untouched),
 * a simple storage container sorts wholesale — but only under menu types whose container
 * section is plain storage (chest/barrel/ender chest, shulker box, hopper, dropper/dispenser).
 * Furnaces, villagers, anvils and other menus with special slots are deliberately not matched.
 */
public final class SortAction {

    private SortAction() {
    }

    /** @return true if a sort ran (the triggering click should then be cancelled). */
    public static boolean trigger(ServerPlayer player, AbstractContainerMenu menu, Slot slot) {
        PlayerSettings.Settings s = PlayerSettings.of(player);
        Container target = slot.container;

        if (target == player.getInventory()) {
            int cs = slot.getContainerSlot();
            if (Inventory.isHotbarSlot(cs) || cs >= QuickStack.MAIN_END) {
                return false; // hotbar/armor/offhand slots don't trigger anything
            }
            SortEngine.Report r = SortEngine.sort(target, QuickStack.MAIN_START, QuickStack.MAIN_END,
                    s.mode, s.merge);
            if (r == null) {
                return false;
            }
            finish(player, menu, "Inventory sorted", s, r, 0);
            return true;
        }

        if (!(menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu
                || menu instanceof HopperMenu || menu instanceof DispenserMenu)) {
            return false;
        }
        if (slot.isFake() || !slot.allowModification(player)) {
            return false;
        }

        int stacked = s.stack ? QuickStack.run(player, target) : 0;
        SortEngine.Report r = SortEngine.sort(target, 0, target.getContainerSize(), s.mode, s.merge);
        if (r == null) {
            return stacked > 0; // quick-stack already moved items; still resync + cancel
        }
        finish(player, menu, "Sorted", s, r, stacked);
        return true;
    }

    private static void finish(ServerPlayer player, AbstractContainerMenu menu, String what,
                               PlayerSettings.Settings s, SortEngine.Report r, int stacked) {
        // The client predicted a no-op click; push the rearranged slots (and any quick-stacked
        // player inventory changes) in one full resync.
        menu.sendAllDataToRemote();

        StringBuilder msg = new StringBuilder(what).append(" (").append(s.mode).append(")");
        if (r.merged() > 0) {
            msg.append(String.format(Locale.ROOT, " · merged %d stacks", r.merged()));
        }
        if (stacked > 0) {
            msg.append(String.format(Locale.ROOT, " · quick-stacked %d items", stacked));
        }
        player.sendOverlayMessage(Component.literal(msg.toString()).withStyle(ChatFormatting.AQUA));
    }
}
