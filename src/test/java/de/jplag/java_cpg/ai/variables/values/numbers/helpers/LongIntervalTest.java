package de.jplag.java_cpg.ai.variables.values.numbers.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Java's long arithmetic at the ends of the long range.
 */
class LongIntervalTest {

    private static final long MAX = Long.MAX_VALUE;
    private static final long MIN = Long.MIN_VALUE;

    private static List<List<Long>> bounds(List<LongInterval> intervals) {
        return intervals.stream().map(interval -> List.of(interval.getLowerBound(), interval.getUpperBound())).toList();
    }

    @Test
    void overflowSplitsIntoTwoParts() {
        List<LongInterval> parts = new LongInterval(MAX - 1, MAX).binaryParts("+", new LongInterval(1));
        assertEquals(List.of(List.of(MIN, MIN), List.of(MAX, MAX)), bounds(parts));
        // the hull of a split result is the whole range
        LongInterval hull = new LongInterval(MAX - 1, MAX).plus(new LongInterval(1));
        assertEquals(List.of(MIN, MAX), List.of(hull.getLowerBound(), hull.getUpperBound()));
    }

    @Test
    void overflowByTheSameAmountStaysExact() {
        LongInterval wrapped = new LongInterval(MAX - 7, MAX).plus(new LongInterval(8));
        assertEquals(List.of(MIN, MIN + 7), List.of(wrapped.getLowerBound(), wrapped.getUpperBound()));
        LongInterval product = new LongInterval(1L << 62).times(new LongInterval(4));    // 2^64 is 0 in Java
        assertEquals(List.of(0L, 0L), List.of(product.getLowerBound(), product.getUpperBound()));
    }

    @Test
    void minValueEdgeCases() {
        assertEquals(MIN, new LongInterval(MIN).divided(new LongInterval(-1)).getValue());     // MIN / -1 == MIN
        assertEquals(MIN, new LongInterval(MIN).unaryMinus().getValue());                        // -MIN == MIN
        assertEquals(List.of(List.of(MIN, MIN), List.of(MAX - 1, MAX)), bounds(new LongInterval(MIN, MIN + 2).unaryParts("abs")));
    }

    @Test
    void remainder() {
        LongInterval small = new LongInterval(5, 9).remainder(new LongInterval(3));
        assertEquals(List.of(0L, 2L), List.of(small.getLowerBound(), small.getUpperBound()));
        LongInterval byMin = new LongInterval(-10, 10).remainder(new LongInterval(MIN));     // |MIN| does not fit a long
        assertEquals(List.of(-10L, 10L), List.of(byMin.getLowerBound(), byMin.getUpperBound()));
    }

    @Test
    void comparisonsAreExactAboveTwoToThe53() {
        assertTrue(new LongInterval(MAX - 1).smaller(new LongInterval(MAX)).getValue());
        assertFalse(new LongInterval(MAX - 1).equal(new LongInterval(MAX)).getValue());
    }

}
