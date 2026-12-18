package de.jplag.java_cpg.ai.variables.values.numbers;

import java.util.List;

import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.numbers.helpers.LongInterval;

/**
 * Long value represented by an interval of possible values.
 * @author ujiqk
 * @version 1.0
 */
public class LongIntervalValue extends Value implements ILongNumber {

    private final LongInterval interval;

    /**
     * A long value with no information.
     */
    public LongIntervalValue() {
        this(new LongInterval());
    }

    /**
     * A long value with exact information.
     * @param number the value.
     */
    public LongIntervalValue(long number) {
        this(new LongInterval(number));
    }

    /**
     * A long value between the given bounds.
     * @param lowerBound the lower bound.
     * @param upperBound the upper bound.
     */
    public LongIntervalValue(long lowerBound, long upperBound) {
        this(new LongInterval(lowerBound, upperBound));
    }

    private LongIntervalValue(@NotNull LongInterval interval) {
        super(new Type(Type.TypeEnum.LONG));
        this.interval = interval;
    }

    /**
     * @return the lower bound of the possible values.
     */
    public long getLowerBound() {
        return interval.getLowerBound();
    }

    /**
     * @return the upper bound of the possible values.
     */
    public long getUpperBound() {
        return interval.getUpperBound();
    }

    @Override
    public boolean getInformation() {
        return interval.getInformation();
    }

    @Override
    public double getValue() {
        return interval.getValue();
    }

    @Override
    public long getLongValue() {
        return interval.getValue();
    }

    /**
     * @return this value as an exact or unknown {@link LongValue}, to evaluate operations with Java's semantics.
     */
    @NotNull
    private LongValue toLongValue() {
        return getInformation() ? new LongValue(getLongValue()) : new LongValue();
    }

    /**
     * @param result the result of an operation of {@link LongValue}s.
     * @return the result in the configured domains.
     */
    @NotNull
    private static IValue toIntervalDomain(@NotNull IValue result) {
        if (result instanceof LongValue longValue) {
            return longValue.getInformation() ? new LongIntervalValue(longValue.getLongValue()) : new LongIntervalValue();
        }
        return Value.inConfiguredDomain(result);
    }

    /**
     * @param other an operand.
     * @return the operand as long interval (binary numeric promotion of ints and chars), null if it is not an integral
     * number.
     */
    private static LongInterval asLongInterval(@NotNull IValue other) {
        if (other instanceof LongIntervalValue longInterval) {
            return longInterval.interval;
        }
        if (!(other instanceof INumberValue number) || other.getType().getTypeEnum() == Type.TypeEnum.FLOAT) {
            return null;
        }
        List<long[]> ranges = Value.longRanges(number);
        if (ranges == null) {
            return new LongInterval();
        }
        long lo = ranges.stream().mapToLong(range -> range[0]).min().orElseThrow();
        long hi = ranges.stream().mapToLong(range -> range[1]).max().orElseThrow();
        return new LongInterval(lo, hi);
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        boolean shift = operator.equals("<<") || operator.equals(">>") || operator.equals(">>>");
        LongInterval b = shift ? null : asLongInterval(other);
        if (b == null) {
            // strings, doubles, shifts (the distance is an int): Java's semantics of LongValue
            return toIntervalDomain(toLongValue().binaryOperation(operator, other));
        }
        LongInterval a = this.interval;
        if (a.getInformation() && b.getInformation()) {
            return toIntervalDomain(toLongValue().binaryOperation(operator, new LongValue(b.getValue())));
        }
        switch (operator) {
            case "+" -> {
                return new LongIntervalValue(a.plus(b));
            }
            case "-" -> {
                return new LongIntervalValue(a.minus(b));
            }
            case "*" -> {
                return new LongIntervalValue(a.times(b));
            }
            case "/" -> {
                return new LongIntervalValue(a.divided(b));
            }
            case "%" -> {
                return new LongIntervalValue(a.remainder(b));
            }
            case "<" -> {
                return a.smaller(b);
            }
            case ">" -> {
                return a.bigger(b);
            }
            case "<=" -> {
                return a.smallerEqual(b);
            }
            case ">=" -> {
                return a.biggerEqual(b);
            }
            case "==" -> {
                return a.equal(b);
            }
            case "!=" -> {
                return a.notEqual(b);
            }
            case "max" -> {
                return new LongIntervalValue(Math.max(a.getLowerBound(), b.getLowerBound()), Math.max(a.getUpperBound(), b.getUpperBound()));
            }
            case "min" -> {
                return new LongIntervalValue(Math.min(a.getLowerBound(), b.getLowerBound()), Math.min(a.getUpperBound(), b.getUpperBound()));
            }
            case "compareTo" -> {   // Long.compare: an int
                BooleanValue smaller = a.smaller(b);
                BooleanValue bigger = a.bigger(b);
                int lo = smaller.getInformation() && !smaller.getValue() ? 0 : -1;
                int hi = bigger.getInformation() && !bigger.getValue() ? 0 : 1;
                return Value.getNewIntValue(List.of(new int[] {lo, hi}));
            }
            default -> {
                // bitwise operators, pow, ...: the type of the result as in Java, no information
                return toIntervalDomain(new LongValue().binaryOperation(operator, new LongValue()));
            }
        }
    }

    @Override
    public IValue unaryOperation(@NotNull String operator) {
        switch (operator) {
            case "++" -> {
                return new LongIntervalValue(interval.copy().plusPlus());
            }
            case "--" -> {
                return new LongIntervalValue(interval.copy().minusMinus());
            }
            case "-" -> {
                return new LongIntervalValue(interval.unaryMinus());
            }
            case "+" -> {
                return copy();
            }
            case "abs" -> {
                return new LongIntervalValue(interval.abs());
            }
            case "~" -> {   // ~x == -x - 1 is decreasing
                return new LongIntervalValue(~interval.getUpperBound(), ~interval.getLowerBound());
            }
            default -> {
                // toString, math functions, ...: Java's semantics of LongValue
                return toIntervalDomain(toLongValue().unaryOperation(operator));
            }
        }
    }

    @NotNull
    @Override
    public IValue copy() {
        return new LongIntervalValue(interval.copy());
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (other instanceof JavaObject javaObject) {   // could be a Long object
            other = javaObject.accessField("value", new Type(Type.TypeEnum.UNKNOWN));
        }
        LongInterval otherInterval = asLongInterval(other);
        if (otherInterval == null && other instanceof INumberValue number && number.getInformation()) {
            otherInterval = new LongInterval((long) number.getValue());   // a double whose cast is not explicit in the EOG
        }
        if (otherInterval == null) {
            interval.setToUnknown();
        } else {
            interval.merge(otherInterval);
        }
    }

    @Override
    public void setToUnknown() {
        interval.setToUnknown();
    }

    @Override
    public void setInitialValue() {
        interval.merge(new LongInterval(0));
        interval.setLowerBound(0L);
        interval.setUpperBound(0L);
    }

}
