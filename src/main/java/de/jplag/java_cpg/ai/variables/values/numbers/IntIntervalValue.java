package de.jplag.java_cpg.ai.variables.values.numbers;

import java.util.Set;

import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.helpers.IntInterval;

/**
 * Represents integer values as intervals.
 * @author ujiqk
 * @version 1.0
 */
public class IntIntervalValue extends Value implements INumberValue, IIntNumber {

    private final IntInterval interval;

    /**
     * a IntIntervalValue with no information.
     */
    public IntIntervalValue() {
        super(new Type(Type.TypeEnum.INT));
        interval = new IntInterval();
    }

    /**
     * Constructor for IntIntervalValue which value is between given bounds.
     * @param lowerBound the lower bound.
     * @param upperBound the upper bound.
     */
    public IntIntervalValue(int lowerBound, int upperBound) {
        super(new Type(Type.TypeEnum.INT));
        interval = new IntInterval(lowerBound, upperBound);
    }

    /**
     * Constructor for IntIntervalValue with exact information.
     * @param number the integer value.
     */
    public IntIntervalValue(int number) {
        super(new Type(Type.TypeEnum.INT));
        interval = new IntInterval(number);
    }

    /**
     * Constructor for IntIntervalValue which value is a set of possible values.
     * @param possibleValues the set of possible integer values.
     */
    public IntIntervalValue(@NotNull Set<Integer> possibleValues) {
        super(new Type(Type.TypeEnum.INT));
        if (possibleValues.isEmpty()) {
            interval = new IntInterval();
        } else {
            interval = new IntInterval(java.util.Collections.min(possibleValues), java.util.Collections.max(possibleValues));
        }
    }

    private IntIntervalValue(IntInterval interval) {
        super(new Type(Type.TypeEnum.INT));
        this.interval = interval;
    }

    /**
     * @return the lower bound of the possible values.
     */
    public int getLowerBound() {
        return interval.getLowerBound();
    }

    /**
     * @return the upper bound of the possible values.
     */
    public int getUpperBound() {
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

    /**
     * @return this value as an exact or unknown {@link IntValue}, to evaluate operations with Java's semantics.
     */
    @NotNull
    private IntValue toIntValue() {
        return getInformation() ? new IntValue((int) getValue()) : new IntValue();
    }

    /**
     * @param result the result of an operation of {@link IntValue}s.
     * @return the result in the interval domain.
     */
    @NotNull
    private static IValue toIntervalDomain(@NotNull IValue result) {
        if (result instanceof IntValue intValue) {
            return intValue.getInformation() ? new IntIntervalValue((int) intValue.getValue()) : new IntIntervalValue();
        }
        return result;
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        if (other instanceof ICharValue character) {   // binary numeric promotion: char to int
            other = character.getInformation() ? new IntIntervalValue((int) character.getValue())
                    : new IntIntervalValue(Character.MIN_VALUE, Character.MAX_VALUE);
        }
        boolean shift = operator.equals("<<") || operator.equals(">>") || operator.equals(">>>");
        if (!shift && other instanceof ILongNumber) {   // int op long is a long operation
            return Value.toLongDomain(this).binaryOperation(operator, other);
        }
        if (!(other instanceof IntIntervalValue otherValue)) {
            // strings, doubles, longs, unknown values: exact Java semantics of IntValue (unknown if this is not exact)
            return toIntervalDomain(toIntValue().binaryOperation(operator, other));
        }
        if (this.getInformation() && otherValue.getInformation()) {
            return toIntervalDomain(toIntValue().binaryOperation(operator, otherValue.toIntValue()));
        }
        IntInterval a = this.interval;
        IntInterval b = otherValue.interval;
        switch (operator) {
            case "+" -> {
                return new IntIntervalValue(a.copy().plus(b));
            }
            case "-" -> {
                return new IntIntervalValue(a.copy().minus(b));
            }
            case "*" -> {
                return new IntIntervalValue(a.copy().times(b));
            }
            case "/" -> {
                return new IntIntervalValue(a.copy().divided(b));
            }
            case "%" -> {
                return new IntIntervalValue(a.remainder(b));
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
                return new IntIntervalValue(Math.max(a.getLowerBound(), b.getLowerBound()), Math.max(a.getUpperBound(), b.getUpperBound()));
            }
            case "min" -> {
                return new IntIntervalValue(Math.min(a.getLowerBound(), b.getLowerBound()), Math.min(a.getUpperBound(), b.getUpperBound()));
            }
            case "compareTo" -> {
                BooleanValue smaller = a.smaller(b);
                BooleanValue bigger = a.bigger(b);
                int lo = smaller.getInformation() && !smaller.getValue() ? 0 : -1;
                int hi = bigger.getInformation() && !bigger.getValue() ? 0 : 1;
                return new IntIntervalValue(lo, hi);
            }
            default -> {
                // bitwise operators, shifts, pow, ...: the type of the result as in Java, no information
                return toIntervalDomain(new IntValue().binaryOperation(operator, new IntValue()));
            }
        }
    }

    @Override
    public IValue unaryOperation(@NotNull String operator) {
        switch (operator) {
            case "++" -> {
                return new IntIntervalValue(this.interval.copy().plusPlus());
            }
            case "--" -> {
                return new IntIntervalValue(this.interval.copy().minusMinus());
            }
            case "-" -> {
                return new IntIntervalValue(this.interval.copy().unaryMinus());
            }
            case "+" -> {
                return copy();
            }
            case "abs" -> {
                return new IntIntervalValue(this.interval.copy().abs());
            }
            case "~" -> {   // ~x == -x - 1 is decreasing
                return new IntIntervalValue(~interval.getUpperBound(), ~interval.getLowerBound());
            }
            default -> {
                // toString, math functions, ...: Java's semantics of IntValue
                return toIntervalDomain(toIntValue().unaryOperation(operator));
            }
        }
    }

    @NotNull
    @Override
    public IValue copy() {
        return new IntIntervalValue(interval.copy());
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (other instanceof VoidValue) {
            other = new IntIntervalValue();
        }
        if (other instanceof IFloatNumber floatNumber) {    // can happen because some casts are not explicit in eog
            if (floatNumber.getInformation()) {
                other = new IntIntervalValue((int) floatNumber.getValue());
            } else {
                other = new IntIntervalValue();
            }
        }
        if (other instanceof IntIntervalValue otherInterval) {
            this.interval.merge(otherInterval.interval);
        } else if (other instanceof INumberValue number && number.getInformation()) {
            this.interval.merge(new IntInterval((int) number.getValue()));
        } else {
            this.interval.setToUnknown();
        }
    }

    @Override
    public void setToUnknown() {
        interval.setToUnknown();
    }

    @Override
    public void setInitialValue() {
        interval.setUpperBound(0);
        interval.setLowerBound(0);
    }

}
