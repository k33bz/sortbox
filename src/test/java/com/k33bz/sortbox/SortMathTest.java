package com.k33bz.sortbox;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortMathTest {

    private static SortMath.Piece p(int bucket, String key, int count, int max) {
        return new SortMath.Piece(bucket, key, count, max);
    }

    private static Map<Integer, Long> totals(List<SortMath.Piece> pieces) {
        Map<Integer, Long> t = new HashMap<>();
        for (SortMath.Piece piece : pieces) {
            t.merge(piece.bucket(), (long) piece.count(), Long::sum);
        }
        return t;
    }

    @Test
    void mergeCombinesManualSplits() {
        // The user's question in code form: 32+32 cobble split by hand recombines under merge.
        List<SortMath.Piece> out = SortMath.arrange(List.of(
                p(0, "cobblestone", 32, 64),
                p(0, "cobblestone", 32, 64)), true);
        assertEquals(1, out.size());
        assertEquals(64, out.get(0).count());
    }

    @Test
    void mergeEmitsFullStacksPlusRemainder() {
        List<SortMath.Piece> out = SortMath.arrange(List.of(
                p(0, "dirt", 40, 64),
                p(0, "dirt", 40, 64)), true);
        assertEquals(List.of(64, 16), out.stream().map(SortMath.Piece::count).toList());
    }

    @Test
    void noMergePreservesEveryStackCount() {
        List<SortMath.Piece> in = List.of(
                p(1, "stone", 12, 64),
                p(0, "dirt", 40, 64),
                p(1, "stone", 60, 64),
                p(0, "dirt", 3, 64));
        List<SortMath.Piece> out = SortMath.arrange(in, false);
        // Same multiset of (bucket,count); ordered by key, then fullest first.
        assertEquals(List.of(40, 3, 60, 12), out.stream().map(SortMath.Piece::count).toList());
        assertEquals(List.of(0, 0, 1, 1), out.stream().map(SortMath.Piece::bucket).toList());
        assertEquals(totals(in), totals(out));
    }

    @Test
    void distinctBucketsNeverMerge() {
        // Same key (two "diamond sword" with different components = different buckets).
        List<SortMath.Piece> out = SortMath.arrange(List.of(
                p(0, "diamond sword", 1, 1),
                p(1, "diamond sword", 1, 1)), true);
        assertEquals(2, out.size());
        assertEquals(totals(out), Map.of(0, 1L, 1, 1L));
    }

    @Test
    void unstackablesSurviveMerge() {
        List<SortMath.Piece> out = SortMath.arrange(
                IntStream.range(0, 5).mapToObj(i -> p(0, "saddle", 1, 1)).toList(), true);
        assertEquals(5, out.size());
        assertTrue(out.stream().allMatch(piece -> piece.count() == 1));
    }

    @Test
    void keysOrderAlphabetically() {
        List<SortMath.Piece> out = SortMath.arrange(List.of(
                p(0, "stonecutter", 1, 64),
                p(1, "andesite", 5, 64),
                p(2, "stone", 9, 64)), true);
        assertEquals(List.of("andesite", "stone", "stonecutter"),
                out.stream().map(SortMath.Piece::key).toList());
    }

    @Test
    void mergeNeverGrowsSlotUsageAndAlwaysPreservesTotals() {
        Random rng = new Random(20260716);
        String[] keys = {"a", "b", "c", "d", "e"};
        for (int trial = 0; trial < 500; trial++) {
            int n = 1 + rng.nextInt(54);
            List<SortMath.Piece> in = IntStream.range(0, n).mapToObj(i -> {
                int bucket = rng.nextInt(8);
                // max stack size derives from item components, so it is constant per bucket
                int max = switch (bucket % 3) {
                    case 0 -> 1;
                    case 1 -> 16;
                    default -> 64;
                };
                return p(bucket, keys[bucket % keys.length], 1 + rng.nextInt(max), max);
            }).toList();
            for (boolean merge : new boolean[]{true, false}) {
                List<SortMath.Piece> out = SortMath.arrange(in, merge);
                assertEquals(totals(in), totals(out), "totals must survive arrange (merge=" + merge + ")");
                assertTrue(out.size() <= in.size(), "arrange must never need more slots");
                assertTrue(out.stream().allMatch(piece -> piece.count() >= 1 && piece.count() <= piece.max()),
                        "every emitted stack within [1, max]");
            }
        }
    }
}
