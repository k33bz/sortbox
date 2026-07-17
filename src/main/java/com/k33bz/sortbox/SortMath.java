package com.k33bz.sortbox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure arrangement logic, decoupled from ItemStack so it unit-tests without a game runtime.
 *
 * <p>A {@link Piece} is one non-empty stack: {@code bucket} identifies its exact item
 * (item + components — two pieces share a bucket only if they are fully identical and thus
 * mergeable), {@code key} is the sort string for that bucket, {@code count}/{@code max} are
 * the stack size and its cap.</p>
 *
 * <p>Invariant either way: the total count per bucket is preserved exactly, and the output
 * never uses more slots than the input (merging can only shrink). Callers re-verify this
 * before writing anything back.</p>
 */
public final class SortMath {

    public record Piece(int bucket, String key, int count, int max) {
    }

    private SortMath() {
    }

    public static List<Piece> arrange(List<Piece> pieces, boolean merge) {
        if (!merge) {
            // Order-only: every stack keeps its exact count; identical items group together,
            // fullest first. Stable sort, so equal (key, count) pieces keep their relative order.
            List<Piece> out = new ArrayList<>(pieces);
            out.sort(Comparator.comparing(Piece::key)
                    .thenComparingInt(Piece::bucket)
                    .thenComparing(Comparator.comparingInt(Piece::count).reversed()));
            return out;
        }

        // Aggregate per bucket (insertion order preserved for deterministic tie-breaks).
        Map<Integer, long[]> totals = new LinkedHashMap<>();
        Map<Integer, String> keys = new LinkedHashMap<>();
        Map<Integer, Integer> maxes = new LinkedHashMap<>();
        for (Piece p : pieces) {
            totals.computeIfAbsent(p.bucket(), b -> new long[1])[0] += p.count();
            keys.putIfAbsent(p.bucket(), p.key());
            maxes.putIfAbsent(p.bucket(), Math.max(1, p.max()));
        }

        List<Integer> order = new ArrayList<>(totals.keySet());
        order.sort(Comparator.<Integer, String>comparing(keys::get).thenComparingInt(b -> b));

        List<Piece> out = new ArrayList<>();
        for (int bucket : order) {
            long remaining = totals.get(bucket)[0];
            int max = maxes.get(bucket);
            String key = keys.get(bucket);
            while (remaining > 0) {
                int take = (int) Math.min(max, remaining);
                out.add(new Piece(bucket, key, take, max));
                remaining -= take;
            }
        }
        return out;
    }
}
