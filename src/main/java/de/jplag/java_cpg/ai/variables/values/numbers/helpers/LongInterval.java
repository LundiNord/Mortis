package de.jplag.java_cpg.ai.variables.values.numbers.helpers;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

import org.checkerframework.dataflow.qual.Impure;
import org.checkerframework.dataflow.qual.Pure;
import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.values.BooleanValue;

/**
 * Interval implementation for long values. Bounds of results are computed exactly and then wrap around like Java's long
 * arithmetic.
 * @author ujiqk
 * @version 1.0
 */
public class LongInterval extends Interval<Long> {

    /**
     * The maximum value for long intervals.
     */
    public static final long MAX_VALUE = Long.MAX_VALUE;
    /**
     * The minimum value for long intervals.
     */
    public static final long MIN_VALUE = Long.MIN_VALUE;

    private static final BigInteger RANGE = BigInteger.ONE.shiftLeft(64);

    /**
     * Creates a new long interval representing the whole range of long values.
     */
    public LongInterval() {
        this.lowerBound = MIN_VALUE;
        this.upperBound = MAX_VALUE;
    }

    /**
     * Creates a new long interval representing a single number.
     * @param number the number
     */
    public LongInterval(long number) {
        this.lowerBound = number;
        this.upperBound = number;
    }

    /**
     * Creates a new long interval with the given bounds.
     * @param lowerBound the lower bound.
     * @param upperBound the upper bound.
     */
    public LongInterval(long lowerBound, long upperBound) {
        assert lowerBound <= upperBound : lowerBound + " is not <= " + upperBound;
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
    }

    /**
     * @param lo the exact lower bound of a result.
     * @param hi the exact upper bound of a result.
     * @return the results after Java's long overflow as one or two intervals: a range that wraps around the end of the long
     * range is split into its two parts.
     */
    @Pure
    @NotNull
    static List<LongInterval> wrappedParts(@NotNull BigInteger lo, @NotNull BigInteger hi) {
        assert lo.compareTo(hi) <= 0;
        if (hi.subtract(lo).compareTo(RANGE) >= 0) {
            return List.of(new LongInterval());
        }
        long wrappedLo = lo.longValue();    // the low 64 bits, like Java's overflow
        long wrappedHi = hi.longValue();
        if (wrappedLo <= wrappedHi) {
            return List.of(new LongInterval(wrappedLo, wrappedHi));
        }
        return List.of(new LongInterval(MIN_VALUE, wrappedHi), new LongInterval(wrappedLo, MAX_VALUE));
    }

    /**
     * @return the hull of the results after Java's long overflow: exact if both bounds wrap by the same amount, the whole
     * range otherwise.
     */
    @Pure
    @NotNull
    static LongInterval wrapped(@NotNull BigInteger lo, @NotNull BigInteger hi) {
        List<LongInterval> parts = wrappedParts(lo, hi);
        return parts.size() == 1 ? parts.getFirst() : new LongInterval();
    }

    @NotNull
    private static BigInteger big(long value) {
        return BigInteger.valueOf(value);
    }

    @NotNull
    private static BigInteger min(@NotNull BigInteger... values) {
        BigInteger result = values[0];
        for (BigInteger value : values) {
            result = result.min(value);
        }
        return result;
    }

    @NotNull
    private static BigInteger max(@NotNull BigInteger... values) {
        BigInteger result = values[0];
        for (BigInteger value : values) {
            result = result.max(value);
        }
        return result;
    }

    /**
     * Like the binary operations of this class, but a result that wraps around the end of the long range is split into two
     * intervals instead of being widened to the whole range.
     * @param operator one of + - * /.
     * @param other the right operand.
     * @return the possible results.
     */
    @Pure
    @NotNull
    public List<LongInterval> binaryParts(@NotNull String operator, @NotNull Interval<Long> other) {
        BigInteger a = big(lowerBound);
        BigInteger b = big(upperBound);
        BigInteger c = big(getLowerBound(other));
        BigInteger d = big(getUpperBound(other));
        return switch (operator) {
            case "+" -> wrappedParts(a.add(c), b.add(d));
            case "-" -> wrappedParts(a.subtract(d), b.subtract(c));
            case "*" -> {
                BigInteger[] products = {a.multiply(c), a.multiply(d), b.multiply(c), b.multiply(d)};
                yield wrappedParts(min(products), max(products));
            }
            case "/" -> {
                if (c.signum() <= 0 && d.signum() >= 0) {
                    yield List.of(new LongInterval());     // may divide by zero
                }
                // the quotient is monotone in each operand on both sides of zero: the extremes are at the bounds;
                // BigInteger division truncates toward zero like Java, MIN_VALUE / -1 wraps below
                BigInteger[] quotients = {a.divide(c), a.divide(d), b.divide(c), b.divide(d)};
                yield wrappedParts(min(quotients), max(quotients));
            }
            default -> throw new IllegalArgumentException(operator);
        };
    }

    /**
     * Like the unary operations of this class, but a result that wraps around the end of the long range is split into two
     * intervals instead of being widened to the whole range.
     * @param operator one of ++ -- - abs.
     * @return the possible results.
     */
    @Pure
    @NotNull
    public List<LongInterval> unaryParts(@NotNull String operator) {
        BigInteger a = big(lowerBound);
        BigInteger b = big(upperBound);
        return switch (operator) {
            case "++" -> wrappedParts(a.add(BigInteger.ONE), b.add(BigInteger.ONE));
            case "--" -> wrappedParts(a.subtract(BigInteger.ONE), b.subtract(BigInteger.ONE));
            case "-" -> wrappedParts(b.negate(), a.negate());
            case "abs" -> {
                if (lowerBound != MIN_VALUE) {
                    yield List.of(abs());
                }
                // Math.abs(MIN_VALUE) is MIN_VALUE in Java
                List<LongInterval> parts = new ArrayList<>();
                parts.add(new LongInterval(MIN_VALUE));
                if (upperBound != MIN_VALUE) {
                    parts.add(new LongInterval(MIN_VALUE + 1, upperBound).abs());
                }
                yield parts;
            }
            default -> throw new IllegalArgumentException(operator);
        };
    }

    /**
     * Extracts the lower bound as a long value.
     */
    private static long getLowerBound(@NotNull final Interval<Long> interval) {
        return ((Number) interval.lowerBound).longValue();
    }

    /**
     * Extracts the upper bound as a long value.
     */
    private static long getUpperBound(@NotNull final Interval<Long> interval) {
        return ((Number) interval.upperBound).longValue();
    }

    @Override
    public boolean getInformation() {
        return lowerBound.equals(upperBound);
    }

    @Override
    public Long getValue() {
        assert lowerBound.equals(upperBound);
        return lowerBound;
    }

    @Override
    public LongInterval copy() {
        return new LongInterval(lowerBound, upperBound);
    }

    @Override
    public void setToUnknown() {
        this.lowerBound = MIN_VALUE;
        this.upperBound = MAX_VALUE;
    }

    @Pure
    @Override
    public LongInterval plus(@NotNull Interval<Long> other) {
        return wrapped(big(lowerBound).add(big(getLowerBound(other))), big(upperBound).add(big(getUpperBound(other))));
    }

    @Pure
    @Override
    public LongInterval minus(@NotNull Interval<Long> other) {
        return wrapped(big(lowerBound).subtract(big(getUpperBound(other))), big(upperBound).subtract(big(getLowerBound(other))));
    }

    @Pure
    @Override
    public LongInterval times(@NotNull Interval<Long> other) {
        List<LongInterval> parts = binaryParts("*", other);
        return parts.size() == 1 ? parts.getFirst() : new LongInterval();
    }

    @Pure
    @Override
    public LongInterval divided(@NotNull Interval<Long> other) {
        List<LongInterval> parts = binaryParts("/", other);
        return parts.size() == 1 ? parts.getFirst() : new LongInterval();
    }

    /**
     * @param other the divisor.
     * @return the interval of the remainders: |result| &lt; |divisor| and the result has the sign of the dividend.
     */
    @Pure
    @NotNull
    public LongInterval remainder(@NotNull Interval<Long> other) {
        if (getLowerBound(other) <= 0 && getUpperBound(other) >= 0) {
            return new LongInterval();   // may divide by zero
        }
        BigInteger maxRemainder = big(getLowerBound(other)).abs().max(big(getUpperBound(other)).abs()).subtract(BigInteger.ONE);
        long bound = maxRemainder.min(big(MAX_VALUE)).longValue();
        long lo = lowerBound >= 0 ? 0 : Math.max(lowerBound, -bound);
        long hi = upperBound <= 0 ? 0 : Math.min(upperBound, bound);
        return new LongInterval(lo, hi);
    }

    @Pure
    @Override
    public BooleanValue equal(@NotNull Interval<Long> other) {
        if (getInformation() && getLowerBound(other) == getUpperBound(other) && lowerBound == getLowerBound(other)) {
            return new BooleanValue(true);
        } else if (upperBound < getLowerBound(other) || lowerBound > getUpperBound(other)) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue notEqual(@NotNull Interval<Long> other) {
        BooleanValue equal = equal(other);
        return equal.getInformation() ? new BooleanValue(!equal.getValue()) : new BooleanValue();
    }

    @Pure
    @Override
    public BooleanValue smaller(@NotNull Interval<Long> other) {
        if (upperBound < getLowerBound(other)) {
            return new BooleanValue(true);
        } else if (lowerBound >= getUpperBound(other)) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue smallerEqual(@NotNull Interval<Long> other) {
        if (upperBound <= getLowerBound(other)) {
            return new BooleanValue(true);
        } else if (lowerBound > getUpperBound(other)) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue bigger(@NotNull Interval<Long> other) {
        if (lowerBound > getUpperBound(other)) {
            return new BooleanValue(true);
        } else if (upperBound <= getLowerBound(other)) {
            return new BooleanValue(false);
        } else {
            return new BooleanValue();
        }
    }

    @Pure
    @Override
    public BooleanValue biggerEqual(@NotNull Interval<Long> other) {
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
    public LongInterval plusPlus() {
        LongInterval result = wrapped(big(lowerBound).add(BigInteger.ONE), big(upperBound).add(BigInteger.ONE));
        lowerBound = result.lowerBound;
        upperBound = result.upperBound;
        return this.copy();
    }

    @Impure
    @Override
    public LongInterval minusMinus() {
        LongInterval result = wrapped(big(lowerBound).subtract(BigInteger.ONE), big(upperBound).subtract(BigInteger.ONE));
        lowerBound = result.lowerBound;
        upperBound = result.upperBound;
        return this.copy();
    }

    @Pure
    @Override
    public LongInterval unaryMinus() {
        return wrapped(big(upperBound).negate(), big(lowerBound).negate());    // -MIN_VALUE is MIN_VALUE in Java
    }

    @Pure
    @Override
    public LongInterval abs() {
        if (lowerBound == MIN_VALUE) {
            return new LongInterval();       // Math.abs(MIN_VALUE) is MIN_VALUE in Java
        }
        if (upperBound < 0) {
            return new LongInterval(-upperBound, -lowerBound);
        } else if (lowerBound >= 0) {
            return new LongInterval(lowerBound, upperBound);
        } else {
            return new LongInterval(0, Math.max(-lowerBound, upperBound));
        }
    }

    @Impure
    @Override
    public void merge(@NotNull Interval<Long> other) {
        this.lowerBound = Math.min(this.lowerBound, getLowerBound(other));
        this.upperBound = Math.max(this.upperBound, getUpperBound(other));
    }

    @Override
    public int compareTo(@NotNull Interval<Long> o) {
        if (this.lowerBound != getLowerBound(o)) {
            return Long.compare(this.lowerBound, getLowerBound(o));
        } else {
            return Long.compare(this.upperBound, getUpperBound(o));
        }
    }

}
