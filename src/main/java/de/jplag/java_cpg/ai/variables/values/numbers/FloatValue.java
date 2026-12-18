package de.jplag.java_cpg.ai.variables.values.numbers;

import java.util.Set;

import org.checkerframework.dataflow.qual.Impure;
import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Represents a floating point value with optional exact information.
 */
public class FloatValue extends Value implements INumberValue, IFloatNumber {

    private double value;
    private boolean information;    // whether exact information is available

    /**
     * a IntValue with no information.
     */
    public FloatValue() {
        super(new Type(Type.TypeEnum.FLOAT));
        information = false;
    }

    /**
     * Constructor for FloatValue with exact information.
     * @param value the float value.
     */
    public FloatValue(double value) {
        super(new Type(Type.TypeEnum.FLOAT));
        this.value = value;
        information = true;
    }

    /**
     * Constructor for FloatValue with a range.
     * @param lowerBound the lower bound of the range.
     * @param upperBound the upper bound of the range.
     */
    public FloatValue(double lowerBound, double upperBound) {
        super(new Type(Type.TypeEnum.FLOAT));
        assert lowerBound <= upperBound;
        if (lowerBound == upperBound) {
            this.value = lowerBound;
            this.information = true;
        } else {
            this.information = false;
        }
    }

    /**
     * Constructor for FloatValue with a set of possible values.
     * @param values the set of possible float values.
     */
    public FloatValue(@NotNull Set<Double> values) {
        super(new Type(Type.TypeEnum.FLOAT));
        if (values.size() == 1) {
            this.value = values.iterator().next();
            this.information = true;
        } else {
            this.information = false;
        }
    }

    private FloatValue(double value, boolean information) {
        super(new Type(Type.TypeEnum.FLOAT));
        this.value = value;
        this.information = information;
    }

    /**
     * @return whether exact information is available.
     */
    public boolean getInformation() {
        return information;
    }

    /**
     * @return the value. Only call if information is true.
     */
    public double getValue() {
        assert information;
        return value;
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        if (other instanceof IStringValue) {    // string concatenation: keep the operand order
            IValue thisString = information ? Value.valueFactory(Double.toString(value)) : Value.valueFactory(new Type(Type.TypeEnum.STRING));
            return thisString.binaryOperation(operator, other);
        }
        boolean known = information && other instanceof INumberValue otherNumber && otherNumber.getInformation();
        double otherValue = known ? ((INumberValue) other).getValue() : 0;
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
            case "compareTo" -> {
                return known ? Value.valueFactory(java.lang.Double.compare(value, otherValue)) : Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "+", "-", "*", "/", "%", "pow", "max", "min", "atan2", "hypot" -> {
                if (!known) {
                    return new FloatValue();
                }
                return new FloatValue(switch (operator) {
                    case "+" -> value + otherValue;
                    case "-" -> value - otherValue;
                    case "*" -> value * otherValue;
                    case "/" -> value / otherValue;
                    case "%" -> value % otherValue;
                    case "pow" -> Math.pow(value, otherValue);
                    case "max" -> Math.max(value, otherValue);
                    case "min" -> Math.min(value, otherValue);
                    case "atan2" -> Math.atan2(value, otherValue);
                    default -> Math.hypot(value, otherValue);
                });
            }
            default -> throw new UnsupportedOperationException(
                    "Binary operation " + operator + " not supported between " + getType() + " and " + other.getType());
        }
    }

    @Override
    @Impure
    public IValue unaryOperation(@NotNull String operator) {
        switch (operator) {
            case "toString" -> {
                return information ? Value.valueFactory(java.lang.Double.toString(value)) : Value.valueFactory(new Type(Type.TypeEnum.STRING));
            }
            case "++" -> {
                if (information) {
                    return new FloatValue(this.value + 1);
                } else {
                    return new FloatValue();
                }
            }
            case "--" -> {
                if (information) {
                    return new FloatValue(this.value - 1);
                } else {
                    return new FloatValue();
                }
            }
            case "+" -> {
                if (information) {
                    return new FloatValue(this.value);
                } else {
                    return new FloatValue();
                }
            }
            case "-" -> {
                if (information) {
                    return new FloatValue(-this.value);
                } else {
                    return new FloatValue();
                }
            }
            case "sqrt" -> {
                if (information) {
                    return new FloatValue(Math.sqrt(this.value));
                } else {
                    return new FloatValue();
                }
            }
            case "abs" -> {
                if (information) {
                    return new FloatValue(Math.abs(this.value));
                } else {
                    return new FloatValue();
                }
            }
            case "ceil" -> {
                if (information) {
                    return new FloatValue(Math.ceil(this.value));
                } else {
                    return new FloatValue();
                }
            }
            case "floor" -> {
                if (information) {
                    return new FloatValue(Math.floor(this.value));
                } else {
                    return new FloatValue();
                }
            }
            case "sin", "cos", "tan", "exp", "log", "log10", "cbrt", "signum", "toRadians", "toDegrees", "rint" -> {
                if (!information) {
                    return new FloatValue();
                }
                return new FloatValue(switch (operator) {
                    case "sin" -> Math.sin(value);
                    case "cos" -> Math.cos(value);
                    case "tan" -> Math.tan(value);
                    case "exp" -> Math.exp(value);
                    case "log" -> Math.log(value);
                    case "log10" -> Math.log10(value);
                    case "cbrt" -> Math.cbrt(value);
                    case "signum" -> Math.signum(value);
                    case "toRadians" -> Math.toRadians(value);
                    case "toDegrees" -> Math.toDegrees(value);
                    default -> Math.rint(value);
                });
            }
            case "round" -> {   // Math.round(double) returns a long
                return information ? Value.getNewLongValue(Math.round(value)) : Value.getNewLongValue();
            }
            default -> throw new UnsupportedOperationException("Unary operation " + operator + " not supported for " + getType());
        }
    }

    @NotNull
    @Override
    public Value copy() {
        return new FloatValue(value, information);
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (other instanceof VoidValue) {
            this.information = false;
            return;
        }
        if (!(other instanceof INumberValue otherNumber)) {
            this.information = false;
            return;
        }
        // other may be an int value (e.g. "double d = 1.5; if (c) d = 0;")
        if (this.information && otherNumber.getInformation() && this.value == otherNumber.getValue()) {
            // keep information
        } else {
            this.information = false;
        }
    }

    @Override
    public void setToUnknown() {
        this.information = false;
    }

    @Override
    public void setInitialValue() {
        value = 0.0;
        information = true;
    }

}
