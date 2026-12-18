package de.jplag.java_cpg.ai.variables.values.numbers;

import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.TestOnly;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.numbers.helpers.IntInterval;

/**
 * Integer value represented as a set of intervals.
 * @author ujiqk
 * @version 1.0
 */
public class IntSetValue extends NumberSetValue<Integer, IntInterval> implements IIntNumber {

    /**
     * Integer value represented as a set of intervals with no information.
     */
    public IntSetValue() {
        super(new Type(Type.TypeEnum.INT));
        values.add(new IntInterval());
    }

    private IntSetValue(TreeSet<IntInterval> values) {
        super(new Type(Type.TypeEnum.INT), values);
    }

    /**
     * Constructor for IntSetValue that is known to be a single number.
     * @param number the single integer number
     */
    public IntSetValue(int number) {
        super(new Type(Type.TypeEnum.INT));
        values.add(new IntInterval(number));
    }

    /**
     * Constructor for IntSetValue that is known to be one of the possible numbers.
     * @param possibleNumbers the possible integer numbers
     */
    public IntSetValue(@NotNull Set<Integer> possibleNumbers) {
        super(new Type(Type.TypeEnum.INT));
        values = new TreeSet<>();
        for (Integer number : possibleNumbers) {
            values.add(new IntInterval(number));
        }
        if (values.isEmpty()) {
            values.add(new IntInterval());
        }
        mergeOverlappingIntervals();
    }

    /**
     * Constructor for IntSetValue that is known to be within a certain range.
     * @param lowerBound the lower bound of the range
     * @param upperBound the upper bound of the range
     */
    public IntSetValue(int lowerBound, int upperBound) {
        super(new Type(Type.TypeEnum.INT));
        values.add(new IntInterval(lowerBound, upperBound));
    }

    @Override
    protected IntInterval createFullInterval() {
        return new IntInterval();
    }

    @Override
    protected IntInterval createInterval(Integer lowerBound, Integer upperBound) {
        return new IntInterval(lowerBound, upperBound);
    }

    @Override
    protected NumberSetValue<Integer, IntInterval> createInstance(TreeSet<IntInterval> values) {
        return new IntSetValue(values);
    }

    @NotNull
    @Override
    protected java.util.List<IntInterval> binaryParts(@NotNull java.lang.String operator, @NotNull IntInterval left, @NotNull IntInterval right) {
        return left.binaryParts(operator, right);
    }

    @NotNull
    @Override
    protected java.util.List<IntInterval> unaryParts(@NotNull java.lang.String operator, @NotNull IntInterval interval) {
        return interval.unaryParts(operator);
    }

    @Override
    protected IntInterval remainder(@NotNull IntInterval dividend, @NotNull IntInterval divisor) {
        return dividend.remainder(divisor);
    }

    /**
     * @param ranges ranges [lower, upper] of possible values; null or empty for no information.
     * @return a value that is in one of the ranges.
     */
    @NotNull
    public static IntSetValue fromRanges(@org.jetbrains.annotations.Nullable java.util.List<int[]> ranges) {
        if (ranges == null || ranges.isEmpty()) {
            return new IntSetValue();
        }
        TreeSet<IntInterval> intervals = new TreeSet<>();
        for (int[] range : ranges) {
            intervals.add(new IntInterval(range[0], range[1]));
        }
        IntSetValue value = new IntSetValue(intervals);
        value.mergeOverlappingIntervals();
        return value;
    }

    /**
     * @return the ranges [lower, upper] of the possible values.
     */
    @NotNull
    public java.util.List<int[]> ranges() {
        return values.stream().map(interval -> new int[] {interval.getLowerBound(), interval.getUpperBound()}).toList();
    }

    @NotNull
    @Override
    protected Value toBasicValue() {
        return getInformation() ? new IntValue((int) getValue()) : new IntValue();
    }

    @NotNull
    @Override
    protected NumberSetValue<Integer, IntInterval> fromExact(double number) {
        return new IntSetValue((int) number);
    }

    @NotNull
    @Override
    public Value copy() {
        return new IntSetValue(copyValues());
    }

    @Override
    public void setInitialValue() {
        values = new TreeSet<>();
        values.add(createInterval(0, 0));
    }

    /**
     * Use for testing only!
     * @return the set of intervals representing the integer value.
     */
    @TestOnly
    public SortedSet<IntInterval> getIntervals() {
        return values;
    }

}
