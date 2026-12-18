package de.jplag.java_cpg.ai.variables.values.numbers;

import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * A Java long value: either exactly known (64 bit, with Java's wrap-around semantics) or unknown. Used independently of
 * the configured int domain.
 */
public class LongValue extends Value implements ILongNumber {

    private long value;
    private boolean information;    // whether exact information is available

    /**
     * A long value with no information.
     */
    public LongValue() {
        super(new Type(Type.TypeEnum.LONG));
        information = false;
    }

    /**
     * A long value with exact information.
     * @param value the value.
     */
    public LongValue(long value) {
        super(new Type(Type.TypeEnum.LONG));
        this.value = value;
        information = true;
    }

    private LongValue(long value, boolean information) {
        super(new Type(Type.TypeEnum.LONG));
        this.value = value;
        this.information = information;
    }

    /**
     * @param number a number value; ints and chars are widened exactly, doubles are converted like a Java (long) cast.
     * @return the number as long value.
     */
    @NotNull
    public static LongValue of(@NotNull INumberValue number) {
        if (number instanceof LongValue longValue) {
            return longValue;
        }
        if (!number.getInformation()) {
            return new LongValue();
        }
        if (number instanceof ILongNumber longNumber) {     // other domains: exact above 2^53
            return new LongValue(longNumber.getLongValue());
        }
        return new LongValue((long) number.getValue());
    }

    @Override
    public boolean getInformation() {
        return information;
    }

    /**
     * @return the value as double (may lose precision for large values). Only call if information is true.
     */
    @Override
    public double getValue() {
        assert information;
        return value;
    }

    /**
     * @return the exact value. Only call if information is true.
     */
    @Override
    public long getLongValue() {
        assert information;
        return value;
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        if (other instanceof IStringValue) {    // string concatenation: keep the operand order
            IValue thisString = information ? Value.valueFactory(Long.toString(value)) : Value.valueFactory(new Type(Type.TypeEnum.STRING));
            return thisString.binaryOperation(operator, other);
        }
        boolean shift = operator.equals("<<") || operator.equals(">>") || operator.equals(">>>");
        if (!shift && (other instanceof LongIntervalValue || other instanceof LongSetValue)) {
            // the other operand has more information than an exact-or-unknown value: evaluate in its domain
            IValue thisInDomain = other instanceof LongIntervalValue ? (information ? new LongIntervalValue(value) : new LongIntervalValue())
                    : (information ? new LongSetValue(value) : new LongSetValue());
            return thisInDomain.binaryOperation(operator, other);
        }
        if (!shift && other instanceof INumberValue otherFloat && other.getType().getTypeEnum() == Type.TypeEnum.FLOAT) {
            // binary numeric promotion: long op double is evaluated as double op double
            IValue thisFloat = information ? Value.valueFactory((double) value) : Value.valueFactory(new Type(Type.TypeEnum.FLOAT));
            return thisFloat.binaryOperation(operator, otherFloat);
        }
        LongValue otherLong = other instanceof INumberValue number ? of(number) : new LongValue();
        boolean known = information && otherLong.information;
        long otherValue = known ? otherLong.value : 0;
        switch (operator) {
            case "<", ">", "<=", ">=", "==", "!=" -> {
                if (!known) {
                    return new BooleanValue();
                }
                return new BooleanValue(switch (operator) {
                    case "<" -> value < otherValue;
                    case ">" -> value > otherValue;
                    case "<=" -> value <= otherValue;
                    case ">=" -> value >= otherValue;
                    case "==" -> value == otherValue;
                    default -> value != otherValue;
                });
            }
            case "pow" -> {     // Math.pow always returns a double
                if (!known) {
                    return Value.valueFactory(new Type(Type.TypeEnum.FLOAT));
                }
                return Value.valueFactory(Math.pow(value, otherValue));
            }
            case "compareTo" -> {
                return known ? Value.valueFactory(Long.compare(value, otherValue)) : Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "+", "-", "*", "/", "%", "max", "min", "&", "|", "^", "<<", ">>", ">>>" -> {
                if (!known || ((operator.equals("/") || operator.equals("%")) && otherValue == 0)) {
                    return new LongValue();     // division by zero throws in Java
                }
                return new LongValue(switch (operator) {    // Java long arithmetic wraps around
                    case "+" -> value + otherValue;
                    case "-" -> value - otherValue;
                    case "*" -> value * otherValue;
                    case "/" -> value / otherValue;
                    case "%" -> value % otherValue;
                    case "max" -> Math.max(value, otherValue);
                    case "min" -> Math.min(value, otherValue);
                    case "&" -> value & otherValue;
                    case "|" -> value | otherValue;
                    case "^" -> value ^ otherValue;
                    case "<<" -> value << otherValue;
                    case ">>" -> value >> otherValue;
                    default -> value >>> otherValue;
                });
            }
            default -> throw new UnsupportedOperationException(
                    "Binary operation " + operator + " not supported between " + getType() + " and " + other.getType());
        }
    }

    @Override
    public IValue unaryOperation(@NotNull String operator) {
        switch (operator) {
            case "toString" -> {
                return information ? Value.valueFactory(Long.toString(value)) : Value.valueFactory(new Type(Type.TypeEnum.STRING));
            }
            case "++", "--", "-", "+", "~", "abs", "round" -> {
                if (!information) {
                    return new LongValue();
                }
                return new LongValue(switch (operator) {
                    case "++" -> value + 1;
                    case "--" -> value - 1;
                    case "-" -> -value;
                    case "~" -> ~value;
                    case "abs" -> Math.abs(value);
                    default -> value;
                });
            }
            default -> {
                // Math functions take a double: promote
                IValue thisFloat = information ? Value.valueFactory((double) value) : Value.valueFactory(new Type(Type.TypeEnum.FLOAT));
                return thisFloat.unaryOperation(operator);
            }
        }
    }

    @NotNull
    @Override
    public Value copy() {
        return new LongValue(value, information);
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (other instanceof JavaObject javaObject) {   // could be a Long object
            other = javaObject.accessField("value", new Type(Type.TypeEnum.UNKNOWN));
        }
        if (!(other instanceof INumberValue number) || other instanceof VoidValue) {
            this.information = false;
            return;
        }
        LongValue otherLong = of(number);
        if (!(this.information && otherLong.information && this.value == otherLong.value)) {
            this.information = false;
        }
    }

    @Override
    public void setToUnknown() {
        this.information = false;
    }

    @Override
    public void setInitialValue() {
        value = 0;
        information = true;
    }

}
