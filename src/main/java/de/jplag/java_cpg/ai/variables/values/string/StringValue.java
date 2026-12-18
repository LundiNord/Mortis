package de.jplag.java_cpg.ai.variables.values.string;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IJavaObject;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.NullValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;

/**
 * String representation. Strings are objects with added functionality.
 * @author ujiqk
 * @version 1.0
 */
public class StringValue extends JavaObject implements IStringValue {

    private boolean information;
    private String value;

    /**
     * A string value with no information.
     */
    public StringValue() {
        super(new Type(Type.TypeEnum.STRING));
        information = false;
    }

    /**
     * A string value with exact information.
     * @param value the string value
     */
    public StringValue(String value) {
        super(new Type(Type.TypeEnum.STRING));
        this.value = value;
        information = true;
    }

    private StringValue(String value, boolean information) {
        super(new Type(Type.TypeEnum.STRING));
        this.value = value;
        this.information = information;
    }

    /**
     * @param value an argument of a string method.
     * @return the exact text of a known string or char argument, null otherwise.
     */
    @Nullable
    private static String knownText(@NotNull IValue value) {
        if (value instanceof IStringValue string && string.getInformation()) {   // any string domain
            return string.getValue();
        }
        if (value instanceof ICharValue character && character.getInformation()) {
            return String.valueOf((char) (int) character.getValue());
        }
        return null;
    }

    @Override
    public IValue callMethod(@NotNull String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        switch (methodName) {
            case "length" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (information) {
                    return Value.valueFactory(value.length());
                } else {
                    return Value.valueFactory(new Type(Type.TypeEnum.INT));
                }
            }
            case "parseInt" -> {
                String text = paramVars.isEmpty() ? null : knownText(paramVars.getFirst());
                try {
                    return text == null ? Value.valueFactory(new Type(Type.TypeEnum.INT)) : Value.valueFactory(Integer.parseInt(text));
                } catch (NumberFormatException e) {     // Java throws: the result is never used
                    return Value.valueFactory(new Type(Type.TypeEnum.INT));
                }
            }
            case "parseDouble" -> {
                String text = paramVars.isEmpty() ? null : knownText(paramVars.getFirst());
                try {
                    return text == null ? Value.valueFactory(new Type(Type.TypeEnum.FLOAT)) : Value.valueFactory(Double.parseDouble(text));
                } catch (NumberFormatException e) {     // Java throws: the result is never used
                    return Value.valueFactory(new Type(Type.TypeEnum.FLOAT));
                }
            }
            case "startsWith", "endsWith", "contains", "equalsIgnoreCase", "contentEquals" -> {
                String text = paramVars.isEmpty() ? null : knownText(paramVars.getFirst());
                if (!information || value == null || text == null || paramVars.size() != 1) {
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
                return Value.valueFactory(switch (methodName) {
                    case "startsWith" -> value.startsWith(text);
                    case "endsWith" -> value.endsWith(text);
                    case "contains" -> value.contains(text);
                    case "equalsIgnoreCase" -> value.equalsIgnoreCase(text);
                    default -> value.contentEquals(text);
                });
            }
            case "equals" -> {
                assert paramVars.size() == 1;
                IValue argument = paramVars.getFirst();
                if (argument instanceof IStringValue other) {
                    if (information && other.getInformation()) {
                        return Value.valueFactory(java.util.Objects.equals(value, other.getValue()));
                    }
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
                if (information && value != null
                        && (argument instanceof NullValue || argument instanceof ICharValue || argument instanceof INumberValue
                                || argument instanceof BooleanValue || (argument instanceof IJavaObject object && object.isNull()))) {
                    return Value.valueFactory(false);   // a string never equals null, a number, a char or a boolean
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "split" -> {   // public String[] split(String regex) || split(String regex, int limit)
                String regex = paramVars.isEmpty() ? null : knownText(paramVars.getFirst());
                if (!information || value == null || regex == null) {
                    return Value.getNewArayValue(new Type(Type.TypeEnum.STRING));
                }
                String[] parts;
                try {
                    if (paramVars.size() == 1) {
                        parts = value.split(regex);
                    } else if (paramVars.get(1) instanceof INumberValue limitValue && limitValue.getInformation()) {
                        parts = value.split(regex, (int) limitValue.getValue());
                    } else {
                        return Value.getNewArayValue(new Type(Type.TypeEnum.STRING));
                    }
                } catch (java.util.regex.PatternSyntaxException e) {
                    return Value.getNewArayValue(new Type(Type.TypeEnum.STRING));
                }
                List<IValue> elements = new java.util.ArrayList<>();
                for (String part : parts) {
                    elements.add(new StringValue(part));
                }
                return Value.getNewArayValue(elements);
            }
            case "charAt" -> {   // public char charAt(int index)
                assert paramVars.size() == 1;
                INumberValue indexValue = (INumberValue) paramVars.getFirst();
                if (!information || !indexValue.getInformation()) {
                    return Value.valueFactory(new Type(Type.TypeEnum.CHAR));
                }
                assert value != null;
                double index = indexValue.getValue();
                if (index < 0 || index >= value.length()) {
                    return new VoidValue();
                }
                return Value.valueFactory(value.charAt((int) index));
            }
            case "toCharArray" -> {   // public char[] toCharArray()
                if (!information || value == null) {
                    return Value.getNewArayValue(new Type(Type.TypeEnum.CHAR));
                }
                List<IValue> elements = new java.util.ArrayList<>();
                for (char c : value.toCharArray()) {
                    elements.add(Value.valueFactory(c));
                }
                return Value.getNewArayValue(elements);
            }
            case "concat" -> {   // public String concat(String str)
                String text = paramVars.isEmpty() ? null : knownText(paramVars.getFirst());
                if (information && value != null && text != null) {
                    return new StringValue(this.value + text);
                }
                return new StringValue();
            }
            case "substring" -> {   // public String substring(int beginIndex, int endIndex) || public String substring(int beginIndex)
                assert paramVars.size() == 2 || paramVars.size() == 1;
                INumberValue beginIndexValue = paramVars.get(0) instanceof INumberValue number ? number : Value.getNewIntValue();
                INumberValue endIndexValue;
                if (paramVars.size() == 1) {
                    if (value == null) {
                        endIndexValue = Value.getNewIntValue();
                    } else {
                        endIndexValue = Value.getNewIntValue(value.length());
                    }
                } else {
                    endIndexValue = paramVars.get(1) instanceof INumberValue number ? number : Value.getNewIntValue();
                }
                if (information && beginIndexValue.getInformation() && endIndexValue.getInformation()) {
                    int beginIndex = (int) beginIndexValue.getValue();
                    int endIndex = (int) endIndexValue.getValue();
                    if (value == null || beginIndex < 0 || endIndex > value.length() || beginIndex > endIndex) {
                        return new StringValue();   // Java throws: the result is never used
                    }
                    return new StringValue(this.value.substring(beginIndex, endIndex));
                } else {
                    return new StringValue();
                }
            }
            case "trim" -> {   // public String trim()
                assert paramVars == null || paramVars.isEmpty();
                if (information) {
                    return new StringValue(this.value.trim());
                } else {
                    return new StringValue();
                }
            }
            case "matches" -> {   // public boolean matches(String regex)
                assert paramVars.size() == 1;
                if (paramVars.getFirst() instanceof VoidValue) {
                    paramVars.set(0, Value.valueFactory(new Type(Type.TypeEnum.STRING)));
                }
                StringValue regexValue = (StringValue) paramVars.getFirst();
                if (information && regexValue.getInformation()) {
                    return Value.valueFactory(this.value.matches(Objects.requireNonNull(regexValue.getValue())));
                } else {
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
            }
            case "repeat" -> {   // public String repeat(int count)
                if (information && value != null && paramVars.size() == 1 && paramVars.getFirst() instanceof INumberValue countValue
                        && countValue.getInformation() && countValue.getValue() >= 0) {
                    return new StringValue(this.value.repeat((int) countValue.getValue()));
                }
                return new StringValue();
            }
            case "toUpperCase" -> {   // public String toUpperCase()
                assert paramVars == null || paramVars.isEmpty();
                if (information) {
                    return new StringValue(this.value.toUpperCase());
                } else {
                    return new StringValue();
                }
            }
            case "stripTrailing" -> {   // public String stripTrailing()
                assert paramVars == null || paramVars.isEmpty();
                if (information) {
                    return new StringValue(this.value.stripTrailing());
                } else {
                    return new StringValue();
                }
            }
            case "replace" -> {   // replace(char, char) || replace(CharSequence, CharSequence)
                String target = paramVars.size() == 2 ? knownText(paramVars.getFirst()) : null;
                String replacement = paramVars.size() == 2 ? knownText(paramVars.getLast()) : null;
                if (information && value != null && target != null && replacement != null) {
                    return new StringValue(this.value.replace(target, replacement));
                }
                return new StringValue();
            }
            case "format", "formatted", "replaceAll" -> {
                assert paramVars.size() >= 1;
                return new StringValue();
            }
            case "isBlank" -> {   // public boolean isBlank()
                assert paramVars == null || paramVars.isEmpty();
                if (information) {
                    return Value.valueFactory(this.value.isBlank());
                } else {
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
            }
            case "isEmpty" -> {   // public boolean isEmpty()
                assert paramVars == null || paramVars.isEmpty();
                if (information) {
                    return Value.valueFactory(this.value.isEmpty());
                } else {
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
            }
            case "indexOf", "lastIndexOf" -> {   // (String|char) str || (String|char) str, int fromIndex
                String text = paramVars.isEmpty() ? null : knownText(paramVars.getFirst());
                boolean fromIndexKnown = paramVars.size() == 1 || (paramVars.get(1) instanceof INumberValue from && from.getInformation());
                if (!information || value == null || text == null || !fromIndexKnown) {
                    return Value.valueFactory(new Type(Type.TypeEnum.INT));
                }
                if (paramVars.size() == 1) {
                    return Value.valueFactory(methodName.equals("indexOf") ? value.indexOf(text) : value.lastIndexOf(text));
                }
                int fromIndex = (int) ((INumberValue) paramVars.get(1)).getValue();
                return Value.valueFactory(methodName.equals("indexOf") ? value.indexOf(text, fromIndex) : value.lastIndexOf(text, fromIndex));
            }
            case "valueOf" -> {   // public static String valueOf(Object obj)
                IValue argument = paramVars.isEmpty() ? new VoidValue() : paramVars.getFirst();
                if (argument instanceof INumberValue number && number.getInformation()) {
                    return new StringValue(Value.numberToJavaString(number));
                } else if (argument instanceof BooleanValue bool && bool.getInformation()) {
                    return new StringValue(Boolean.toString(bool.getValue()));
                } else if (argument instanceof StringValue string) {
                    return string.copy();
                } else if (argument instanceof IStringValue string && string.getInformation()) {
                    return new StringValue(string.getValue() == null ? "null" : string.getValue());
                }
                return new StringValue();
            }
            case "chars" -> {   // public IntStream chars()
                return Value.getNewArayValue(new Type(Type.TypeEnum.INT));
            }
            case "toLowerCase" -> {   // public String toLowerCase()
                assert paramVars == null || paramVars.isEmpty();
                if (information) {
                    return new StringValue(this.value.toLowerCase());
                } else {
                    return new StringValue();
                }
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public Value accessField(@NotNull String fieldName, @NotNull Type expectedType) {
        throw new UnsupportedOperationException("Access field not supported in StringValue (" + fieldName + ")");
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        if (other instanceof VoidValue) {
            return new VoidValue();
        }
        if (operator.equals("+") && other instanceof INumberValue inumbervalue) {    // includes chars
            if (information && inumbervalue.getInformation()) {
                return new StringValue(this.value + Value.numberToJavaString(inumbervalue));
            } else {
                return new StringValue();
            }
        } else if (operator.equals("+") && other instanceof IStringValue stringValue) {
            if (information && stringValue.getInformation()) {
                return new StringValue(this.value + stringValue.getValue());
            } else {
                return new StringValue();
            }
        } else if (operator.equals("+") && other instanceof ICharValue charValue) {
            if (information && charValue.getInformation()) {
                return new StringValue(this.value + charValue.getValue());
            } else {
                return new StringValue();
            }
        } else if (operator.equals("+") && other instanceof BooleanValue boolValue) {
            if (information && boolValue.getInformation()) {
                return new StringValue(this.value + boolValue.getValue());
            } else {
                return new StringValue();
            }
        } else if (operator.equals("==") && other instanceof NullValue) {
            if (information) {
                return Value.valueFactory(this.value == null);
            } else {
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
        } else if (operator.equals("!=") && other instanceof NullValue) {
            if (information) {
                return Value.valueFactory(this.value != null);
            } else {
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
        } else if ((operator.equals("==") || operator.equals("!=")) && other instanceof IStringValue otherString) {
            // == compares references: equal contents do not imply equal references, different contents imply different ones
            if (information && otherString.getInformation() && !java.util.Objects.equals(this.value, otherString.getValue())) {
                return Value.valueFactory(operator.equals("!="));
            } else {
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
        } else if (operator.equals("+") && other instanceof IJavaObject javaObject) {
            // case: JavaObject with toString method
            IValue toStringResult = javaObject.callMethod("toString", List.of(), null, new Type(Type.TypeEnum.STRING));
            if (toStringResult instanceof IStringValue otherStringFromObject && information && otherStringFromObject.getInformation()) {
                return new StringValue(this.value + otherStringFromObject.getValue());
            }
            return new StringValue();
        }
        return new VoidValue();
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return new StringValue(value, information);
    }

    @NotNull
    @Override
    public StringValue copy(Map<JavaObject, JavaObject> copiedObjects) {
        // StringValue doesn't have fields that could create cycles,
        // so we can just return a simple copy
        return new StringValue(value, information);
    }

    @Override
    public void merge(@NotNull IValue other, Set<JavaObject> visited) {
        // joins of control flow call this variant: without the override the field-only merge of JavaObject was used
        merge(other);
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (other instanceof VoidValue || other instanceof NullValue) {
            this.information = false;
            this.value = null;
            return;
        }
        if (other instanceof IJavaObject javaObject && javaObject.isNull()) {
            other = new StringValue(null);
        }
        assert other instanceof StringValue : "Cannot merge " + this.getClass() + " with " + other.getClass();
        StringValue otherString = (StringValue) other;
        if (this.information && otherString.information && java.util.Objects.equals(this.value, otherString.value)) {
            // keep value
        } else {
            this.information = false;
            this.value = null;
        }
    }

    @Override
    public void setToUnknown() {
        this.information = false;
        this.value = null;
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
        information = true;
        value = null;
    }

    @Override
    public boolean isNull() {
        return information && value == null;
    }

    /**
     * @return true if the string value has definite information (i.e., a known value), false otherwise.
     */
    public boolean getInformation() {
        return information;
    }

    /**
     * @return if known, the string value.
     */
    public String getValue() {
        assert information;
        return value;
    }

}
