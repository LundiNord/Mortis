package de.jplag.java_cpg.ai.variables.values.numbers;

import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.numbers.helpers.LongInterval;

/**
 * Long value represented as a set of intervals of possible values.
 * @author ujiqk
 * @version 1.0
 */
public class LongSetValue extends NumberSetValue<Long, LongInterval> implements ILongNumber {

    /**
     * A long value with no information.
     */
    public LongSetValue() {
        super(new Type(Type.TypeEnum.LONG));
        values.add(new LongInterval());
    }

    /**
     * A long value with exact information.
     * @param number the value.
     */
    public LongSetValue(long number) {
        super(new Type(Type.TypeEnum.LONG));
        values.add(new LongInterval(number));
    }

    /**
     * A long value between the given bounds.
     * @param lowerBound the lower bound.
     * @param upperBound the upper bound.
     */
    public LongSetValue(long lowerBound, long upperBound) {
        super(new Type(Type.TypeEnum.LONG));
        values.add(new LongInterval(lowerBound, upperBound));
    }

    private LongSetValue(TreeSet<LongInterval> values) {
        super(new Type(Type.TypeEnum.LONG), values);
    }

    /**
     * @param ranges ranges [lower, upper] of possible values; null or empty for no information.
     * @return a value that is in one of the ranges.
     */
    @NotNull
    public static LongSetValue fromRanges(@Nullable List<long[]> ranges) {
        if (ranges == null || ranges.isEmpty()) {
            return new LongSetValue();
        }
        TreeSet<LongInterval> intervals = new TreeSet<>();
        for (long[] range : ranges) {
            intervals.add(new LongInterval(range[0], range[1]));
        }
        LongSetValue value = new LongSetValue(intervals);
        value.mergeOverlappingIntervals();
        return value;
    }

    /**
     * @return the ranges [lower, upper] of the possible values.
     */
    @NotNull
    public List<long[]> ranges() {
        return values.stream().map(interval -> new long[] {interval.getLowerBound(), interval.getUpperBound()}).toList();
    }

    @Override
    public long getLongValue() {
        assert getInformation();
        return values.getFirst().getValue();
    }

    @Override
    protected int compareBounds(@NotNull Long a, @NotNull Long b) {
        return Long.compare(a, b);  // doubles lose precision above 2^53
    }

    @Override
    protected LongInterval remainder(@NotNull LongInterval dividend, @NotNull LongInterval divisor) {
        return dividend.remainder(divisor);
    }

    @NotNull
    @Override
    protected IValue promoteOperand(@NotNull String operator, @NotNull IValue other) {
        boolean shift = operator.equals("<<") || operator.equals(">>") || operator.equals(">>>");
        if (shift || other instanceof LongSetValue || !(other instanceof INumberValue number)
                || other.getType().getTypeEnum() == Type.TypeEnum.FLOAT) {
            return other;
        }
        return fromRanges(Value.longRanges(number));    // ints, chars and longs of other domains
    }

    @NotNull
    @Override
    protected NumberSetValue<Long, LongInterval> fromExactNumber(@NotNull INumberValue number) {
        return number instanceof ILongNumber longNumber ? new LongSetValue(longNumber.getLongValue()) : fromExact(number.getValue());
    }

    @Override
    protected LongInterval createFullInterval() {
        return new LongInterval();
    }

    @Override
    protected LongInterval createInterval(Long lowerBound, Long upperBound) {
        return new LongInterval(lowerBound, upperBound);
    }

    @Override
    protected NumberSetValue<Long, LongInterval> createInstance(TreeSet<LongInterval> values) {
        return new LongSetValue(values);
    }

    @NotNull
    @Override
    protected List<LongInterval> binaryParts(@NotNull String operator, @NotNull LongInterval left, @NotNull LongInterval right) {
        return left.binaryParts(operator, right);
    }

    @NotNull
    @Override
    protected List<LongInterval> unaryParts(@NotNull String operator, @NotNull LongInterval interval) {
        return interval.unaryParts(operator);
    }

    @NotNull
    @Override
    protected Value toBasicValue() {
        return getInformation() ? new LongValue(getLongValue()) : new LongValue();
    }

    @NotNull
    @Override
    protected NumberSetValue<Long, LongInterval> fromExact(double number) {
        return new LongSetValue((long) number);
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (other instanceof JavaObject javaObject) {   // could be a Long object
            other = javaObject.accessField("value", new Type(Type.TypeEnum.UNKNOWN));
        }
        if (!(other instanceof LongSetValue) && other instanceof INumberValue number && other.getType().getTypeEnum() != Type.TypeEnum.FLOAT) {
            other = fromRanges(Value.longRanges(number));
        }
        super.merge(other);
    }

    @NotNull
    @Override
    public Value copy() {
        return new LongSetValue(copyValues());
    }

    @Override
    public void setInitialValue() {
        values = new TreeSet<>();
        values.add(createInterval(0L, 0L));
    }

    /**
     * Use for testing only!
     * @return the set of intervals representing the long value.
     */
    @TestOnly
    public SortedSet<LongInterval> getIntervals() {
        return values;
    }

}
