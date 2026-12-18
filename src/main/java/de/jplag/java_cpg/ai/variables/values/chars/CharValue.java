package de.jplag.java_cpg.ai.variables.values.chars;

import java.util.Set;

import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Char value representation that can hold a single char value or be unknown.
 * @author ujiqk
 * @version 1.0
 */
public class CharValue extends Value implements ICharValue {

    private char value;
    private boolean information;

    /**
     * an unknown char value.
     */
    public CharValue() {
        super(new Type(Type.TypeEnum.CHAR));
        this.information = false;
    }

    /**
     * an exactly known char value.
     * @param value the known character
     */
    public CharValue(char value) {
        super(new Type(Type.TypeEnum.CHAR));
        this.information = true;
        this.value = value;
    }

    /**
     * a char value that can be one of the given characters.
     * @param values the possible characters
     */
    public CharValue(@NotNull Set<Character> values) {
        super(new Type(Type.TypeEnum.CHAR));
        if (values.size() == 1) {
            this.information = true;
            this.value = values.iterator().next();
        } else {
            this.information = false;
        }
    }

    /**
     * Copy constructor.
     */
    private CharValue(char value, boolean information) {
        super(new Type(Type.TypeEnum.CHAR));
        this.information = information;
        this.value = value;
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        if (other instanceof IStringValue) {    // string concatenation: keep the operand order
            IValue thisString = information ? Value.valueFactory(String.valueOf(value)) : Value.valueFactory(new Type(Type.TypeEnum.STRING));
            return thisString.binaryOperation(operator, other);
        }
        // binary numeric promotion: char op char / char op int are evaluated as int (or double) operations
        IValue otherNumber = other instanceof INumberValue ? Value.convertToPrimitive(other, other instanceof ICharValue ? "int" : null)
                : Value.valueFactory(new Type(Type.TypeEnum.INT));
        return toIntValue().binaryOperation(operator, otherNumber);
    }

    @NotNull
    private IValue toIntValue() {
        return information ? Value.valueFactory((int) value) : Value.valueFactory(new Type(Type.TypeEnum.INT));
    }

    @Override
    public IValue unaryOperation(@NotNull String operator) {
        switch (operator) {
            case "toString" -> {
                return information ? Value.valueFactory(String.valueOf(value)) : Value.valueFactory(new Type(Type.TypeEnum.STRING));
            }
            case "++", "--" -> {    // the result stays a char
                if (!information) {
                    return new CharValue();
                }
                return new CharValue((char) (operator.equals("++") ? value + 1 : value - 1));
            }
            case "-", "+", "~" -> {
                return toIntValue().unaryOperation(operator);
            }
            default -> throw new IllegalArgumentException("Unary operation " + operator + " not supported for " + getType());
        }
    }

    @NotNull
    @Override
    public Value copy() {
        return new CharValue(this.value, this.information);
    }

    @Override
    public void merge(@NotNull IValue other) {
        switch (other) {
            case CharValue otherCharValue -> {
                if (!otherCharValue.information) {
                    this.information = false;
                } else if (this.information) {
                    if (this.value != otherCharValue.value) {
                        this.information = false;
                    }
                }
            }
            case INumberValue otherNumberValue -> {
                if (!otherNumberValue.getInformation()) {
                    this.information = false;
                } else if (this.information) {
                    if (this.value != (char) otherNumberValue.getValue()) {
                        this.information = false;
                    }
                }
            }
            case VoidValue _ -> this.information = false;
            default -> throw new IllegalArgumentException("Cannot merge " + getType() + " with " + other.getType());
        }
    }

    @Override
    public void setToUnknown() {
        this.information = false;
    }

    @Override
    public void setInitialValue() {
        this.information = true;
        this.value = DEFAULT_VALUE;
    }

    @Override
    public boolean getInformation() {
        return this.information;
    }

    @Override
    public double getValue() {
        assert getInformation();
        return this.value;
    }

}
