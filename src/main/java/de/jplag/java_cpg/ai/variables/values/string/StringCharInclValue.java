package de.jplag.java_cpg.ai.variables.values.string;

import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IJavaObject;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;

/**
 * String representation using character inclusion sets. Uses BitSet for efficient character set representation and
 * copying.
 * @author ujiqk
 * @version 1.0
 */
public class StringCharInclValue extends JavaObject implements IStringValue {

    // String=null <--> certainContained=null
    /**
     * Characters that are definitely contained in the string. Null if string is null.
     */
    @Nullable
    private BitSet certainContained;
    /**
     * Characters that may be contained in the string.
     */
    private BitSet maybeContained;
    /**
     * The exact string value when known (e.g. from a literal); null when only char-inclusion info is available.
     */
    @Nullable
    private String exactValue;

    /**
     * A string value with no information.
     */
    public StringCharInclValue() {
        super(new Type(Type.TypeEnum.STRING));
        certainContained = new BitSet();
        maybeContained = allCharactersBitSet();
    }

    /**
     * Constructor for StringCharInclValue with exact information.
     * @param value the string value.
     */
    public StringCharInclValue(@Nullable String value) {
        super(new Type(Type.TypeEnum.STRING));
        maybeContained = new BitSet();
        if (value == null) {
            certainContained = null;
            return;
        }
        certainContained = new BitSet();
        for (char c : value.toCharArray()) {
            certainContained.set(c);
        }
        exactValue = value;
    }

    /**
     * Constructor for StringCharInclValue with possible values.
     * @param possibleValues the set of possible string values.
     */
    public StringCharInclValue(@NotNull Set<String> possibleValues) {
        super(new Type(Type.TypeEnum.STRING));
        // certain: the chars contained in every value; maybe: the chars of any value
        certainContained = null;
        maybeContained = new BitSet();
        for (String value : possibleValues) {
            BitSet chars = charsOf(value);
            maybeContained.or(chars);
            if (certainContained == null) {
                certainContained = chars;
            } else {
                certainContained.and(chars);
            }
        }
        if (certainContained == null) {
            certainContained = new BitSet();
        }
        if (possibleValues.size() == 1) {
            exactValue = possibleValues.iterator().next();
        }
    }

    /**
     * @return whether both strings have the same certain and the same possible characters.
     */
    public boolean hasSameCharacters(@NotNull StringCharInclValue other) {
        return Objects.equals(certainContained, other.certainContained) && maybeContained.equals(other.maybeContained);
    }

    @NotNull
    private static BitSet charsOf(@NotNull String value) {
        BitSet chars = new BitSet();
        for (char c : value.toCharArray()) {
            chars.set(c);
        }
        return chars;
    }

    /**
     * @return the chars this string may contain.
     */
    @NotNull
    private BitSet possibleChars() {
        BitSet possible = (BitSet) maybeContained.clone();
        if (certainContained != null) {
            possible.or(certainContained);
        }
        return possible;
    }

    /**
     * @param other another string.
     * @return whether the two strings certainly have different contents: one contains a char the other cannot contain.
     */
    private boolean certainlyDifferent(@NotNull StringCharInclValue other) {
        if (this.exactValue != null && other.exactValue != null) {
            return !this.exactValue.equals(other.exactValue);
        }
        if (this.certainContained == null || other.certainContained == null) {
            return false;
        }
        BitSet onlyHere = (BitSet) this.certainContained.clone();
        onlyHere.andNot(other.possibleChars());
        BitSet onlyThere = (BitSet) other.certainContained.clone();
        onlyThere.andNot(this.possibleChars());
        return !onlyHere.isEmpty() || !onlyThere.isEmpty();
    }

    /**
     * @param value an argument.
     * @return the exact text of a known string or char argument, null otherwise.
     */
    @Nullable
    private static String exactText(@Nullable IValue value) {
        if (value instanceof IStringValue string && string.getInformation()) {
            return string.getValue();
        }
        if (value instanceof ICharValue character && character.getInformation()) {
            return String.valueOf((char) (int) character.getValue());
        }
        return null;
    }

    private StringCharInclValue(@Nullable BitSet certainContained, BitSet maybeContained) {
        super(new Type(Type.TypeEnum.STRING));
        this.certainContained = certainContained;
        this.maybeContained = maybeContained;
    }

    private StringCharInclValue(@Nullable BitSet certainContained, BitSet maybeContained, @Nullable String exactValue) {
        super(new Type(Type.TypeEnum.STRING));
        this.certainContained = certainContained;
        this.maybeContained = maybeContained;
        this.exactValue = exactValue;
    }

    @Override
    public IValue callMethod(@NotNull String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        String argument = paramVars == null || paramVars.isEmpty() ? null : exactText(paramVars.getFirst());
        switch (methodName) {
            case "length" -> {
                if (exactValue != null) {
                    return Value.valueFactory(exactValue.length());
                }
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "isEmpty" -> {
                if (exactValue != null) {
                    return Value.valueFactory(exactValue.isEmpty());
                }
                if (certainContained != null && !certainContained.isEmpty()) {
                    return Value.valueFactory(false);
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "parseInt", "parseDouble" -> {     // static Integer.parseInt(String) / Double.parseDouble(String)
                Type.TypeEnum resultType = methodName.equals("parseInt") ? Type.TypeEnum.INT : Type.TypeEnum.FLOAT;
                if (argument != null) {
                    try {
                        return methodName.equals("parseInt") ? Value.valueFactory(Integer.parseInt(argument))
                                : Value.valueFactory(Double.parseDouble(argument));
                    } catch (NumberFormatException e) {
                        // Java throws: the result is never used
                    }
                }
                return Value.valueFactory(new Type(resultType));
            }
            case "startsWith", "endsWith", "contains", "equalsIgnoreCase" -> {
                if (exactValue != null && argument != null) {
                    return Value.valueFactory(switch (methodName) {
                        case "startsWith" -> exactValue.startsWith(argument);
                        case "endsWith" -> exactValue.endsWith(argument);
                        case "contains" -> exactValue.contains(argument);
                        default -> exactValue.equalsIgnoreCase(argument);
                    });
                }
                if (argument != null && !methodName.equals("equalsIgnoreCase") && certainContained != null) {
                    BitSet needed = charsOf(argument);
                    needed.andNot(possibleChars());
                    if (!needed.isEmpty()) {
                        return Value.valueFactory(false);   // the argument has a char this string cannot contain
                    }
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "equals", "contentEquals" -> {
                if (paramVars.getFirst() instanceof StringCharInclValue other && certainContained != null) {
                    if (exactValue != null && other.exactValue != null) {
                        return Value.valueFactory(exactValue.equals(other.exactValue));
                    }
                    if (other.certainContained == null || certainlyDifferent(other)) {
                        return Value.valueFactory(false);
                    }
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "toUpperCase", "toLowerCase" -> {
                boolean upper = methodName.equals("toUpperCase");
                if (exactValue != null) {
                    return new StringCharInclValue(upper ? exactValue.toUpperCase() : exactValue.toLowerCase());
                }
                BitSet newCertain = new BitSet();
                if (this.certainContained != null) {
                    for (int c = certainContained.nextSetBit(0); c >= 0; c = certainContained.nextSetBit(c + 1)) {
                        newCertain.set(upper ? Character.toUpperCase((char) c) : Character.toLowerCase((char) c));
                    }
                }
                BitSet newMaybe = new BitSet();
                for (int c = maybeContained.nextSetBit(0); c >= 0; c = maybeContained.nextSetBit(c + 1)) {
                    newMaybe.set(upper ? Character.toUpperCase((char) c) : Character.toLowerCase((char) c));
                }
                return new StringCharInclValue(newCertain, newMaybe);
            }
            case "charAt" -> {
                if (exactValue != null && paramVars.getFirst() instanceof INumberValue index && index.getInformation() && index.getValue() >= 0
                        && index.getValue() < exactValue.length()) {
                    return Value.valueFactory(exactValue.charAt((int) index.getValue()));
                }
                return Value.valueFactory(new Type(Type.TypeEnum.CHAR));
            }
            case "trim", "strip", "concat", "repeat", "substring", "replace", "replaceAll", "intern", "toString" -> {
                if (exactValue != null) {
                    // exact strings: Java's semantics of the default string domain
                    IValue result = new StringValue(exactValue).callMethod(methodName, paramVars, method, expectedType);
                    if (result instanceof IStringValue string && string.getInformation()) {
                        return new StringCharInclValue(string.getValue());
                    }
                }
                return Value.valueFactory(expectedType);
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public Value accessField(@NotNull String fieldName, @NotNull Type expectedType) {
        throw new UnsupportedOperationException("Access field not supported in StringValue");
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        if (operator.equals("==") || operator.equals("!=")) {
            // reference comparison: only certainly different contents give a result
            if (other instanceof StringCharInclValue otherString && certainContained != null && otherString.certainContained != null
                    && certainlyDifferent(otherString)) {
                return new BooleanValue(operator.equals("!="));
            }
            return new BooleanValue();
        }
        if (!operator.equals("+")) {
            return new VoidValue();
        }
        // string concatenation: a null string is converted to "null"
        StringCharInclValue left = this.certainContained == null ? new StringCharInclValue("null") : this;
        StringCharInclValue right;
        if (other instanceof StringCharInclValue stringValue) {
            right = stringValue.certainContained == null ? new StringCharInclValue("null") : stringValue;
        } else if (other instanceof INumberValue number && number.getInformation()) {
            right = new StringCharInclValue(Value.numberToJavaString(number));
        } else if (other instanceof BooleanValue bool && bool.getInformation()) {
            right = new StringCharInclValue(Boolean.toString(bool.getValue()));
        } else if (exactText(other) != null) {
            right = new StringCharInclValue(exactText(other));
        } else {
            right = new StringCharInclValue();  // unknown
        }
        BitSet newCertain = (BitSet) left.certainContained.clone();
        newCertain.or(right.certainContained);
        BitSet newMaybe = (BitSet) left.maybeContained.clone();
        newMaybe.or(right.maybeContained);
        String newExact = (left.exactValue != null && right.exactValue != null) ? left.exactValue + right.exactValue : null;
        return new StringCharInclValue(newCertain, newMaybe, newExact);
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return new StringCharInclValue(certainContained == null ? null : (BitSet) certainContained.clone(), (BitSet) maybeContained.clone(),
                exactValue);
    }

    @NotNull
    @Override
    public JavaObject copy(Map<JavaObject, JavaObject> copiedObjects) {
        return copy();
    }

    @Override
    public void merge(@NotNull IValue other, Set<JavaObject> visited) {
        merge(other);
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (other instanceof VoidValue) {
            this.certainContained = new BitSet();
            this.maybeContained = allCharactersBitSet();
            this.exactValue = null;
            return;
        }
        if (!(other instanceof StringCharInclValue otherString)) {
            setToUnknown();
            return;
        }
        if (!Objects.equals(this.exactValue, otherString.exactValue)) {
            this.exactValue = null;
        }
        if (this.certainContained == null && otherString.certainContained == null) {
            return;     // both null
        } else if (this.certainContained == null || otherString.certainContained == null) {
            // null or a string: no char is certain (the null case cannot be represented besides)
            BitSet possible = this.certainContained == null ? otherString.possibleChars() : this.possibleChars();
            this.certainContained = new BitSet();
            this.maybeContained = possible;
        } else {
            // Characters that were certain in this but not in both -> move to maybe
            BitSet removed = (BitSet) this.certainContained.clone();
            this.certainContained.and(otherString.certainContained); // Keep only common certain
            removed.andNot(this.certainContained); // Characters removed from certain
            this.maybeContained.or(removed);
            // Characters certain in other but not in this -> add to maybe
            BitSet otherCertainNotInThis = (BitSet) otherString.certainContained.clone();
            otherCertainNotInThis.andNot(this.certainContained);
            this.maybeContained.or(otherCertainNotInThis);
            this.maybeContained.or(otherString.maybeContained);
        }
    }

    @Override
    public void setToUnknown() {
        this.certainContained = new BitSet();
        this.maybeContained = allCharactersBitSet();
        this.exactValue = null;
    }

    @Override
    public void setToUnknown(Set<IJavaObject> visited) {
        setToUnknown();
    }

    @Override
    public void setInitialValue(Set<IJavaObject> visited) {
        setInitialValue();
    }

    @Override
    public void setInitialValue() {
        this.certainContained = null;
        this.maybeContained = new BitSet();
        this.exactValue = null;
    }

    @NotNull
    private BitSet allCharactersBitSet() {
        BitSet allChars = new BitSet(Character.MAX_VALUE + 1);
        allChars.set(0, Character.MAX_VALUE + 1);
        return allChars;
    }

    /**
     * @return true if the string value has definite information (i.e., a known value), false otherwise.
     */
    public boolean getInformation() {
        // the order of the chars is only known for exact values
        return exactValue != null;
    }

    /**
     * @return if known, the string value.
     */
    public String getValue() {
        assert getInformation();
        return exactValue;
    }

    /**
     * Only for testing purposes.
     * @return set of certainly contained characters.
     */
    @Nullable
    @TestOnly
    public Set<Character> getCertainContained() {
        if (this.certainContained == null) {
            return null;
        }
        return bitSetToCharSet(this.certainContained);
    }

    /**
     * Only for testing purposes.
     * @return set of maybe contained characters.
     */
    @TestOnly
    public Set<Character> getMaybeContained() {
        return bitSetToCharSet(this.maybeContained);
    }

    @NotNull
    @TestOnly
    private Set<Character> bitSetToCharSet(@NotNull BitSet bitSet) {
        Set<Character> charSet = new HashSet<>();
        for (int c = bitSet.nextSetBit(0); c >= 0; c = bitSet.nextSetBit(c + 1)) {
            charSet.add((char) c);
        }
        return charSet;
    }

    @Override
    public boolean isNull() {
        return certainContained == null;
    }

}
