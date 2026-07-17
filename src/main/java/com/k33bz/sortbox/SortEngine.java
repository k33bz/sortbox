package com.k33bz.sortbox;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * ItemStack adapter around {@link SortMath}: snapshots a slot range, buckets identical
 * stacks ({@link ItemStack#isSameItemSameComponents} — renamed/enchanted/damaged items are
 * distinct buckets and therefore never merged), arranges, and writes back.
 *
 * <p>Item-count safety: totals per bucket are re-verified against the snapshot before a
 * single slot is written. On any mismatch the container is left untouched — a refused sort
 * beats a lost stack.</p>
 */
public final class SortEngine {

    /** Non-empty stack counts before/after — merged = before - after. */
    public record Report(int stacksBefore, int stacksAfter) {
        public int merged() {
            return stacksBefore - stacksAfter;
        }
    }

    private SortEngine() {
    }

    /**
     * Sort slots {@code [from, to)} of {@code container} in place.
     *
     * @return report, or null if the arrangement failed verification and nothing was written.
     */
    public static Report sort(Container container, int from, int to, String mode, boolean merge) {
        List<ItemStack> templates = new ArrayList<>();
        List<SortMath.Piece> pieces = new ArrayList<>();
        long[] beforeTotals = new long[to - from];

        for (int i = from; i < to; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            int bucket = -1;
            for (int b = 0; b < templates.size(); b++) {
                if (ItemStack.isSameItemSameComponents(templates.get(b), stack)) {
                    bucket = b;
                    break;
                }
            }
            if (bucket < 0) {
                bucket = templates.size();
                templates.add(stack.copyWithCount(1));
            }
            beforeTotals[bucket] += stack.getCount();
            pieces.add(new SortMath.Piece(bucket, keyFor(stack, mode), stack.getCount(), stack.getMaxStackSize()));
        }
        if (pieces.isEmpty()) {
            return new Report(0, 0);
        }

        List<SortMath.Piece> arranged = SortMath.arrange(pieces, merge);

        // Verify before touching the container: same slot budget, same total per bucket.
        long[] afterTotals = new long[templates.size()];
        for (SortMath.Piece p : arranged) {
            afterTotals[p.bucket()] += p.count();
        }
        if (arranged.size() > to - from) {
            Sortbox.LOGGER.error("[sortbox] arrangement wants {} slots but range has {} — aborting sort",
                    arranged.size(), to - from);
            return null;
        }
        for (int b = 0; b < templates.size(); b++) {
            if (afterTotals[b] != beforeTotals[b]) {
                Sortbox.LOGGER.error("[sortbox] count mismatch for {} ({} -> {}) — aborting sort",
                        BuiltInRegistries.ITEM.getKey(templates.get(b).getItem()), beforeTotals[b], afterTotals[b]);
                return null;
            }
        }

        int i = from;
        for (SortMath.Piece p : arranged) {
            container.setItem(i++, templates.get(p.bucket()).copyWithCount(p.count()));
        }
        for (; i < to; i++) {
            container.setItem(i, ItemStack.EMPTY);
        }
        container.setChanged();
        return new Report(pieces.size(), arranged.size());
    }

    /**
     * Alpha sorts by what the player reads (display name, so renamed items file under their
     * name), with registry id as tiebreak; id sorts by registry id alone, which keeps material
     * families (oak_*, all the copper_*) adjacent.
     */
    static String keyFor(ItemStack stack, String mode) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        if (PlayerSettings.MODE_ID.equals(mode)) {
            return id;
        }
        // "\n" separator sorts below every printable char, so "stone" files before "stonecutter"
        // even though the registry-id tiebreak follows; display names can never contain it.
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT) + "\n" + id;
    }
}
