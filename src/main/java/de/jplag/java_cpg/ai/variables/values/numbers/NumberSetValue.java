package de.jplag.java_cpg.ai.variables.values.numbers;

import java.util.TreeSet;

import org.checkerframework.dataflow.qual.Impure;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.helpers.Interval;

/**
 * Abstract base class for numeric values represented as sets of intervals.
 * @param <T> The type of number (Integer, Double, etc.)
 * @param <I> The interval type for this number
 */
public abstract class NumberSetValue<T extends Number & Comparable<T>, I extends Interval<T>> extends Value implements INumberValue {

    protected TreeSet<I> values;

    protected NumberSetValue(Type type) {
        super(type);
        values = new TreeSet<>();
    }

    protected NumberSetValue(Type type, TreeSet<I> values) {
        super(type);
        this.values = values;
    }

    protected abstract I createFullInterval();

    protected abstract I createInterval(T lowerBound, T upperBound);

    protected abstract NumberSetValue<T, I> createInstance(TreeSet<I> values);

    /**
     * @return a deep copy of the interval set, so that mutating intervals of the copy does not affect this value.
     */
    @SuppressWarnings("unchecked")
    protected TreeSet<I> copyValues() {
        TreeSet<I> copied = new TreeSet<>();
        for (I interval : values) {
            copied.add((I) interval.copy());
        }
        return copied;
    }

    /**
     * @return this value as an exact or unknown value of the default domain, to evaluate operations with Java's semantics.
     */
    @NotNull
    protected abstract Value toBasicValue();

    /**
     * @param number an exact number.
     * @return a value of this domain with exactly this number.
     */
    @NotNull
    protected abstract NumberSetValue<T, I> fromExact(double number);

    /**
     * @param operator one of + - * /.
     * @param left an interval of the left operand.
     * @param right an interval of the right operand.
     * @return the intervals of the possible results.
     */
    @SuppressWarnings("unchecked")
    @NotNull
    protected java.util.List<I> binaryParts(@NotNull String operator, @NotNull I left, @NotNull I right) {
        return java.util.List.of((I) switch (operator) {
            case "+" -> left.plus(right);
            case "-" -> left.minus(right);
            case "*" -> left.times(right);
            default -> left.divided(right);
        });
    }

    /**
     * @param operator one of ++ -- - abs.
     * @param interval an interval of the operand.
     * @return the intervals of the possible results.
     */
    @SuppressWarnings("unchecked")
    @NotNull
    protected java.util.List<I> unaryParts(@NotNull String operator, @NotNull I interval) {
        I copy = (I) interval.copy();
        return java.util.List.of((I) switch (operator) {
            case "++" -> copy.plusPlus();
            case "--" -> copy.minusMinus();
            case "-" -> copy.unaryMinus();
            default -> copy.abs();
        });
    }

    /**
     * Compares bounds numerically. Doubles compare like Java's operators (-0.0 equals 0.0); long sets override this, as
     * doubles lose precision above 2^53.
     * @return negative, zero or positive like {@link Comparable#compareTo}.
     */
    protected int compareBounds(@NotNull T a, @NotNull T b) {
        double x = a.doubleValue();
        double y = b.doubleValue();
        return x < y ? -1 : (x > y ? 1 : 0);
    }

    /**
     * @param dividend an interval of the dividend.
     * @param divisor an interval of the divisor.
     * @return the interval of the remainders, null if this domain does not compute remainders.
     */
    @Nullable
    protected I remainder(@NotNull I dividend, @NotNull I divisor) {
        return null;
    }

    /**
     * @param number an exact number of any domain.
     * @return a value of this domain with exactly this number.
     */
    @NotNull
    protected NumberSetValue<T, I> fromExactNumber(@NotNull INumberValue number) {
        return fromExact(number.getValue());
    }

    /**
     * Binary numeric promotion of the other operand into this domain.
     * @param operator the operator.
     * @param other the other operand.
     * @return the operand as value of this class if it can be converted, otherwise the operand itself.
     */
    @NotNull
    protected IValue promoteOperand(@NotNull String operator, @NotNull IValue other) {
        if (other instanceof ICharValue character && this instanceof IIntNumber) {     // char to int
            return character.getInformation() ? fromExact(character.getValue()) : new IntSetValue(Character.MIN_VALUE, Character.MAX_VALUE);
        }
        return other;
    }

    @Override
    public boolean getInformation() {
        return values.size() == 1 && values.getFirst().getInformation();
    }

    @Override
    public double getValue() {
        assert getInformation();
        return values.getFirst().getValue().doubleValue();
    }

    @Override
    @SuppressWarnings("unchecked")
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        boolean shift = operator.equals("<<") || operator.equals(">>") || operator.equals(">>>");
        if (this instanceof IIntNumber && other instanceof ILongNumber && !shift) {    // int op long is a long operation
            return Value.toLongDomain(this).binaryOperation(operator, other);
        }
        other = promoteOperand(operator, other);
        if (other.getClass() != this.getClass()) {
            // strings, other number types, unknown values: Java's semantics of the default domain
            return Value.inConfiguredDomain(toBasicValue().binaryOperation(operator, other));
        }
        NumberSetValue<T, I> otherValue = (NumberSetValue<T, I>) other;
        if (this.getInformation() && otherValue.getInformation()) {
            return Value.inConfiguredDomain(toBasicValue().binaryOperation(operator, otherValue.toBasicValue()));
        }
        if (this.values.isEmpty() || otherValue.values.isEmpty()) {
            return new VoidValue();
        }
        switch (operator) {
            case "+" -> {
                TreeSet<I> newValues = new TreeSet<>();
                for (I interval : otherValue.values) {
                    for (I value : values) {
                        newValues.addAll(binaryParts("+", value, interval));
                    }
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            case "-" -> {
                TreeSet<I> newValues = new TreeSet<>();
                for (I interval : otherValue.values) {
                    for (I value : values) {
                        newValues.addAll(binaryParts("-", value, interval));
                    }
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            case "<" -> {
                if (compareBounds(values.getLast().getUpperBound(), otherValue.values.getFirst().getLowerBound()) < 0) {
                    return new BooleanValue(true);
                } else if (compareBounds(values.getFirst().getLowerBound(), otherValue.values.getLast().getUpperBound()) >= 0) {
                    return new BooleanValue(false);
                } else {
                    return new BooleanValue();
                }
            }
            case ">" -> {
                if (compareBounds(values.getFirst().getLowerBound(), otherValue.values.getLast().getUpperBound()) > 0) {
                    return new BooleanValue(true);
                } else if (compareBounds(values.getLast().getUpperBound(), otherValue.values.getFirst().getLowerBound()) <= 0) {
                    return new BooleanValue(false);
                } else {
                    return new BooleanValue();
                }
            }
            case "<=" -> {
                if (compareBounds(values.getLast().getUpperBound(), otherValue.values.getFirst().getLowerBound()) <= 0) {
                    return new BooleanValue(true);
                } else if (compareBounds(values.getFirst().getLowerBound(), otherValue.values.getLast().getUpperBound()) > 0) {
                    return new BooleanValue(false);
                } else {
                    return new BooleanValue();
                }
            }
            case ">=" -> {
                if (compareBounds(values.getFirst().getLowerBound(), otherValue.values.getLast().getUpperBound()) >= 0) {
                    return new BooleanValue(true);
                } else if (compareBounds(values.getLast().getUpperBound(), otherValue.values.getFirst().getLowerBound()) < 0) {
                    return new BooleanValue(false);
                } else {
                    return new BooleanValue();
                }
            }
            case "==", "!=" -> {
                // both are not exact (handled above): equal is never certain; different if no intervals overlap
                for (I interval : values) {
                    for (I otherInterval : otherValue.values) {
                        BooleanValue equal = interval.equal(otherInterval);
                        if (!equal.getInformation() || equal.getValue()) {
                            return new BooleanValue();
                        }
                    }
                }
                return new BooleanValue(operator.equals("!="));
            }
            case "*" -> {
                TreeSet<I> newValues = new TreeSet<>();
                for (I interval : otherValue.values) {
                    for (I value : values) {
                        newValues.addAll(binaryParts("*", value, interval));
                    }
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            case "/" -> {
                TreeSet<I> newValues = new TreeSet<>();
                for (I interval : otherValue.values) {
                    for (I value : values) {
                        newValues.addAll(binaryParts("/", value, interval));
                    }
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            case "min" -> {
                T upper = values.getLast().getUpperBound().compareTo(otherValue.values.getLast().getUpperBound()) < 0
                        ? values.getLast().getUpperBound()
                        : otherValue.values.getLast().getUpperBound();
                // include all intervals in the result but all are capped at upper
                TreeSet<I> newValues = new TreeSet<>();
                for (I interval : otherValue.values) {
                    T upperBound = interval.getUpperBound().compareTo(upper) < 0 ? interval.getUpperBound() : upper;
                    T lowerBound = interval.getLowerBound().compareTo(upperBound) < 0 ? interval.getLowerBound() : upperBound;
                    newValues.add(createInterval(lowerBound, upperBound));
                }
                for (I interval : values) {
                    T upperBound = interval.getUpperBound().compareTo(upper) < 0 ? interval.getUpperBound() : upper;
                    T lowerBound = interval.getLowerBound().compareTo(upperBound) < 0 ? interval.getLowerBound() : upperBound;
                    newValues.add(createInterval(lowerBound, upperBound));
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            case "max" -> {
                T lower = values.getFirst().getLowerBound().compareTo(otherValue.values.getFirst().getLowerBound()) > 0
                        ? values.getFirst().getLowerBound()
                        : otherValue.values.getFirst().getLowerBound();
                // include all intervals in the result, but all are floored at lower
                TreeSet<I> newValues = new TreeSet<>();
                try {
                    for (I interval : otherValue.values) {
                        T lowerBound = interval.getLowerBound().compareTo(lower) > 0 ? interval.getLowerBound() : lower;
                        T upperBound = interval.getUpperBound().compareTo(lowerBound) > 0 ? interval.getUpperBound() : lowerBound;
                        newValues.add(createInterval(lowerBound, upperBound));
                    }
                    for (I interval : values) {
                        T lowerBound = interval.getLowerBound().compareTo(lower) > 0 ? interval.getLowerBound() : lower;
                        T upperBound = interval.getUpperBound().compareTo(lowerBound) > 0 ? interval.getUpperBound() : lowerBound;
                        newValues.add(createInterval(lowerBound, upperBound));
                    }
                } catch (Exception e) {
                    throw new RuntimeException("Failed to create interval instance", e);
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            case "%" -> {
                TreeSet<I> newValues = new TreeSet<>();
                for (I divisor : otherValue.values) {
                    for (I value : values) {
                        I remainder = remainder(value, divisor);
                        if (remainder == null) {    // doubles
                            return Value.inConfiguredDomain(new FloatValue());
                        }
                        newValues.add(remainder);
                    }
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            default -> {
                // bitwise operators, shifts, ...: the type of the result as in Java, no information
                Value unknown = createInstance(new TreeSet<>(java.util.List.of(createFullInterval()))).toBasicValue();
                return Value.inConfiguredDomain(unknown.binaryOperation(operator, unknown.copy()));
            }
        }
    }

    @Override
    @Impure
    @SuppressWarnings("unchecked")
    public IValue unaryOperation(@NotNull String operator) {
        switch (operator) {
            case "++", "--", "-", "abs" -> {
                TreeSet<I> newValues = new TreeSet<>();
                for (I interval : values) {
                    newValues.addAll(unaryParts(operator, interval));
                }
                NumberSetValue<T, I> newValue = createInstance(newValues);
                newValue.mergeOverlappingIntervals();
                return newValue;
            }
            case "+" -> {
                return copy();
            }
            default -> {
                // toString, ~, math functions, ...: Java's semantics of the default domain
                return Value.inConfiguredDomain(toBasicValue().unaryOperation(operator));
            }
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public void merge(@NotNull IValue other) {
        if (other.getClass() != this.getClass()) {
            // e.g. unknown values, or values whose cast is not explicit in the EOG
            if (other instanceof INumberValue number && number.getInformation()) {
                other = fromExactNumber(number);
            } else {
                this.setToUnknown();
                return;
            }
        }
        TreeSet<I> otherValues = ((NumberSetValue<T, I>) other).copyValues();
        this.values.addAll(otherValues);
        mergeOverlappingIntervals();
    }

    @Override
    public void setToUnknown() {
        values = new TreeSet<>();
        values.add(createFullInterval());
    }

    protected void mergeOverlappingIntervals() {
        if (values.size() < 2) {
            return;
        }
        TreeSet<I> newValues = new TreeSet<>();
        TreeSet<I> remaining = new TreeSet<>(values);
        newValues.add(remaining.pollFirst());
        for (I interval : remaining) {
            I lastInterval = newValues.last();
            if (compareBounds(lastInterval.getUpperBound(), interval.getLowerBound()) >= 0) {
                T maxUpper = compareBounds(lastInterval.getUpperBound(), interval.getUpperBound()) > 0 ? lastInterval.getUpperBound()
                        : interval.getUpperBound();
                lastInterval.setUpperBound(maxUpper);
            } else {
                newValues.add(interval);
            }
        }
        this.values = newValues;
    }

}
