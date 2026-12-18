package de.jplag.java_cpg.ai.variables.values.numbers.helpers;

import java.util.List;

import org.checkerframework.dataflow.qual.Impure;
import org.checkerframework.dataflow.qual.Pure;
import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.values.BooleanValue;

/**
 * Interval implementation for Integer values.
 * @author ujiqk
 * @version 1.0
 */
public class IntInterval extends Interval<Integer> {

    /**
     * The maximum value for Integer intervals.
     */
    public static final int MAX_VALUE = Integer.MAX_VALUE;
    /**
     * The minimum value for Integer intervals.
     */
    public static final int MIN_VALUE = Integer.MIN_VALUE;

    /**
     * Creates a new Integer interval representing the whole range of Integer values.
     */
    public IntInterval() {
        this.lowerBound = MIN_VALUE;
        this.upperBound = MAX_VALUE;
    }

    /**
     * Creates a new Integer interval representing a single number.
     * @param number the number
     */
    public IntInterval(int number) {
        this.lowerBound = number;
        this.upperBound = number;
    }

    /**
     * Creates a new Integer interval with the given bounds.
     * @param lowerBound the lower bound.
     * @param upperBound the upper bound.
     */
    public IntInterval(int lowerBound, int upperBound) {
        assert lowerBound <= upperBound : lowerBound + " is not <= " + upperBound;
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
    }

    /**
     * @param lo the exact lower bound of a result.
     * @param hi the exact upper bound of a result.
     * @return the interval of the results after Java's int overflow (wrap-around): exact if both bounds wrap by the same
     * amount, the whole range otherwise.
     */
    @Pure
    @NotNull
    static IntInterval wrapped(long lo, long hi) {
        assert lo <= hi;
        if (hi - lo >= (1L << 32)) {
            return new IntInterval();
        }
        int wrappedLo = (int) lo;
        int wrappedHi = (int) hi;
        if (wrappedLo <= wrappedHi) {
            return new IntInterval(wrappedLo, wrappedHi);
        }
        return new IntInterval();   // the results wrap around the end of the int range
    }

    /**
     * @param lo the exact lower bound of a result.
     * @param hi the exact upper bound of a result.
     * @return the results after Java's int overflow as one or two intervals: a range that wraps around the end of the int
     * range is split into its two parts.
     */
    @Pure
    @NotNull
    static List<IntInterval> wrappedParts(long lo, long hi) {
        assert lo <= hi;
        if (hi - lo >= (1L << 32)) {
            return List.of(new IntInterval());
        }
        int wrappedLo = (int) lo;
        int wrappedHi = (int) hi;
        if (wrappedLo <= wrappedHi) {
            return List.of(new IntInterval(wrappedLo, wrappedHi));
        }
        return List.of(new IntInterval(MIN_VALUE, wrappedHi), new IntInterval(wrappedLo, MAX_VALUE));
    }

    /**
     * Like the binary operations of this class, but a result that wraps around the end of the int range is split into two
     * intervals instead of being widened to the whole range.
     * @param operator one of + - * /.
     * @param other the right operand.
     * @return the possible results.
     */
    @Pure
    @NotNull
    public List<IntInterval> binaryParts(@NotNull String operator, @NotNull Interval<Integer> other) {
        long a = lowerBound;
        long b = upperBound;
        long c = getLowerBound(other);
        long d = getUpperBound(other);
        return switch (operator) {
            case "+" -> wrappedParts(a + c, b + d);
            case "-" -> wrappedParts(a - d, b - c);
            case "*" -> wrappedParts(Math.min(Math.min(a * c, a * d), Math.min(b * c, b * d)),
                    Math.max(Math.max(a * c, a * d), Math.max(b * c, b * d)));
            case "/" -> {
                if (c <= 0 && d >= 0) {
                    yield List.of(new IntInterval());
                }
                yield wrappedParts(Math.min(Math.min(a / c, a / d), Math.min(b / c, b / d)),
                        Math.max(Math.max(a / c, a / d), Math.max(b / c, b / d)));
            }
            default -> throw new IllegalArgumentException(operator);
        };
    }

    /**
     * Like the unary operations of this class, but a result that wraps around the end of the int range is split into two
     * intervals instead of being widened to the whole range.
     * @param operator one of ++ -- - abs.
     * @return the possible results.
     */
    @Pure
    @NotNull
    public List<IntInterval> unaryParts(@NotNull String operator) {
        return switch (operator) {
            case "++" -> wrappedParts((long) lowerBound + 1, (long) upperBound + 1);
            case "--" -> wrappedParts((long) lowerBound - 1, (long) upperBound - 1);
            case "-" -> wrappedParts(-(long) upperBound, -(long) lowerBound);
            case "abs" -> {
                if (lowerBound != MIN_VALUE) {
                    yield List.of(abs());
                }
                // Math.abs(MIN_VALUE) is MIN_VALUE in Java
                List<IntInterval> parts = new java.util.ArrayList<>();
                parts.add(new IntInterval(MIN_VALUE));
                if (upperBound != MIN_VALUE) {
                    parts.add(new IntInterval(MIN_VALUE + 1, upperBound).abs());
                }
                yield parts;
            }
            default -> throw new IllegalArgumentException(operator);
        };
    }

    @Pure
    private static int safeAbs(int x) {
        if (x == Integer.MIN_VALUE) {
            return Integer.MAX_VALUE;
        }
        return Math.abs(x);
    }

    /**
     * Safely extracts the lower bound as an int value. Handles both Double and Integer intervals due to type erasure.
     */
    private static int getLowerBound(@NotNull final Interval<Integer> interval) {
        return ((Number) interval.lowerBound).intValue();
    }

    /**
     * Safely extracts the upper bound as an int value. Handles both Double and Integer intervals due to type erasure.
     */
    private static int getUpperBound(@NotNull final Interval<Integer> interval) {
        return ((Number) interval.upperBound).intValue();
    }

    @Override
    public boolean getInformation() {
        return lowerBound.equals(upperBound);
    }

    @Override
    public Integer getValue() {
        assert lowerBound.equals(upperBound);
        return lowerBound;
    }

    @Override
    public IntInterval copy() {
        return new IntInterval(lowerBound, upperBound);
    }

    @Override
    public void setToUnknown() {
        this.lowerBound = MIN_VALUE;
        this.upperBound = MAX_VALUE;
    }

    @Pure
    @Override
    public IntInterval plus(@NotNull Interval<Integer> other) {
        return wrapped((long) lowerBound + getLowerBound(other), (long) upperBound + getUpperBound(other));
    }

    @Pure
    @Override
    public IntInterval minus(@NotNull Interval<Integer> other) {
        return wrapped((long) lowerBound - getUpperBound(other), (long) upperBound - getLowerBound(other));
    }

    @Pure
    @Override
    public IntInterval times(@NotNull Interval<Integer> other) {
        long p1 = (long) lowerBound * getLowerBound(other);
        long p2 = (long) lowerBound * getUpperBound(other);
        long p3 = (long) upperBound * getLowerBound(other);
        long p4 = (long) upperBound * getUpperBound(other);
        long loLong = Math.min(Math.min(p1, p2), Math.min(p3, p4));
        long hiLong = Math.max(Math.max(p1, p2), Math.max(p3, p4));
        return wrapped(loLong, hiLong);
    }

    @Pure
    @Override
    public IntInterval divided(@NotNull Interval<Integer> other) {
        if (getLowerBound(other) <= 0 && getUpperBound(other) >= 0) {
            return new IntInterval(MIN_VALUE, MAX_VALUE);
        }
        // the quotient is monotone in each operand on both sides of zero: the extremes are at the bounds (in long, so that
        // MIN_VALUE / -1 overflows like in Java: wrapped below)
        long p1 = (long) lowerBound / getLowerBound(other);
        long p2 = (long) lowerBound / getUpperBound(other);
        long p3 = (long) upperBound / getLowerBound(other);
        long p4 = (long) upperBound / getUpperBound(other);
        long loLong = Math.min(Math.min(p1, p2), Math.min(p3, p4));
        long hiLong = Math.max(Math.max(p1, p2), Math.max(p3, p4));
        return wrapped(loLong, hiLong);
    }

    /**
     * @param other the divisor.
     * @return the interval of the remainders: |result| &lt; |divisor| and the result has the sign of the dividend.
     */
    @Pure
    @NotNull
    public IntInterval remainder(@NotNull Interval<Integer> other) {
        if (getLowerBound(other) <= 0 && getUpperBound(other) >= 0) {
            return new IntInterval();   // may divide by zero
        }
        long maxRemainder = Math.max(Math.abs((long) getLowerBound(other)), Math.abs((long) getUpperBound(other))) - 1;
        int bound = (int) Math.min(maxRemainder, MAX_VALUE);
        int lo = lowerBound >= 0 ? 0 : Math.max(lowerBound, -bound);
        int hi = upperBound <= 0 ? 0 : Math.min(upperBound, bound);
        return new IntInterval(lo, hi);
    }

    @Pure
    @Override
    public BooleanValue equal(@NotNull Interval<Integer> other) {
        if (lowerBound.equals(upperBound) && getLowerBound(other) == getUpperBound(other) && lowerBound == getLowerBound(other)) {
            return new BooleanValue(true);
        } else if (upperBound < getLowerBound(other) || lowerBound > getUpperBound(other)) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue notEqual(@NotNull Interval<Integer> other) {
        if (upperBound < other.lowerBound || lowerBound > other.upperBound) {
            return new BooleanValue(true);
        } else if (lowerBound.equals(upperBound) && other.lowerBound.equals(other.upperBound) && lowerBound.equals(other.lowerBound)) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue smaller(@NotNull Interval<Integer> other) {
        if (upperBound < other.lowerBound) {
            return new BooleanValue(true);
        } else if (lowerBound >= other.upperBound) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue smallerEqual(@NotNull Interval<Integer> other) {
        if (upperBound <= other.lowerBound) {
            return new BooleanValue(true);
        } else if (lowerBound > other.upperBound) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue bigger(@NotNull Interval<Integer> other) {
        if (lowerBound > other.upperBound) {
            return new BooleanValue(true);
        } else if (upperBound <= other.lowerBound) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue biggerEqual(@NotNull Interval<Integer> other) {
        if (lowerBound >= getUpperBound(other)) {
            return new BooleanValue(true);
        } else if (upperBound < getLowerBound(other)) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Impure
    @Override
    public IntInterval plusPlus() {
        IntInterval result = wrapped((long) lowerBound + 1, (long) upperBound + 1);
        lowerBound = result.lowerBound;
        upperBound = result.upperBound;
        return this.copy();
    }

    @Impure
    @Override
    public IntInterval minusMinus() {
        IntInterval result = wrapped((long) lowerBound - 1, (long) upperBound - 1);
        lowerBound = result.lowerBound;
        upperBound = result.upperBound;
        return this.copy();
    }

    @Pure
    @Override
    public IntInterval unaryMinus() {
        return wrapped(-(long) upperBound, -(long) lowerBound);    // -MIN_VALUE is MIN_VALUE in Java
    }

    @Pure
    @Override
    public IntInterval abs() {
        if (lowerBound == MIN_VALUE) {
            return new IntInterval();       // Math.abs(MIN_VALUE) is MIN_VALUE in Java
        }
        if (upperBound < 0) {
            return new IntInterval(safeAbs(upperBound), safeAbs(lowerBound));
        } else if (lowerBound >= 0) {
            return new IntInterval(lowerBound, upperBound);
        } else {
            int max = Math.max(safeAbs(lowerBound), safeAbs(upperBound));
            return new IntInterval(0, max);
        }
    }

    @Impure
    @Override
    public void merge(@NotNull Interval<Integer> other) {
        int smallerLowerBound = Math.min(this.lowerBound, getLowerBound(other));
        int largerUpperBound = Math.max(this.upperBound, getUpperBound(other));
        assert smallerLowerBound <= largerUpperBound;
        this.lowerBound = smallerLowerBound;
        this.upperBound = largerUpperBound;
    }

    @Override
    public int compareTo(@NotNull Interval<Integer> o) {
        if (!this.lowerBound.equals(getLowerBound(o))) {
            return Integer.compare(this.lowerBound, getLowerBound(o));
        } else {
            return Integer.compare(this.upperBound, getUpperBound(o));
        }
    }

}
