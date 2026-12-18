package de.jplag.java_cpg.ai.variables.values.string;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import de.jplag.java_cpg.ai.variables.values.NullValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.regex.RegexChar;
import de.jplag.java_cpg.ai.variables.values.string.regex.RegexChars;
import de.jplag.java_cpg.ai.variables.values.string.regex.RegexItem;

/**
 * String representation using regex-like structures. Strings are objects with added functionality.
 * <p>
 * A string is a sequence of positions; each position is one of several chars and may be absent. The value stands for
 * every string made of the positions in order, leaving out absent ones. Regex items are immutable.
 * @author ujiqk
 * @version 1.0
 */
public class StringRegexValue extends JavaObject implements IStringValue {

    private static final int MAX_LENGTH_SET = 64;

    // String=null <--> contentRegex=null
    @Nullable
    private List<RegexItem> contentRegex;
    private boolean unknown;

    /**
     * A string value with no information.
     */
    public StringRegexValue() {
        super(new Type(Type.TypeEnum.STRING));
        contentRegex = new ArrayList<>();
        unknown = true;
    }

    /**
     * A string value with exact information.
     * @param value The exact string value, null for null.
     */
    public StringRegexValue(@Nullable String value) {
        super(new Type(Type.TypeEnum.STRING));
        unknown = false;
        contentRegex = value == null ? null : toRegex(value);
    }

    /**
     * A string value with possible values.
     * @param possibleValues The possible string values.
     */
    public StringRegexValue(@NotNull Set<String> possibleValues) {
        super(new Type(Type.TypeEnum.STRING));
        if (possibleValues.isEmpty()) {
            contentRegex = new ArrayList<>();
            unknown = true;
            return;
        }
        StringRegexValue result = null;
        for (String possibleValue : possibleValues) {
            StringRegexValue value = new StringRegexValue(possibleValue);
            if (result == null) {
                result = value;
            } else {
                result.merge(value);
            }
        }
        this.contentRegex = result.contentRegex;
        this.unknown = result.unknown;
    }

    private StringRegexValue(@Nullable List<RegexItem> contentRegex, boolean unknown) {
        super(new Type(Type.TypeEnum.STRING));
        this.contentRegex = contentRegex;
        this.unknown = unknown;
    }

    @NotNull
    private static List<RegexItem> toRegex(@NotNull String value) {
        List<RegexItem> regex = new ArrayList<>();
        for (char c : value.toCharArray()) {
            regex.add(new RegexChar(c));
        }
        return regex;
    }

    /**
     * @return whether this is a known, non-null string.
     */
    private boolean known() {
        return !unknown && contentRegex != null;
    }

    /**
     * @return the exact text if this is a known non-null string, null otherwise.
     */
    @Nullable
    private String exactText() {
        return known() && getInformation() ? getValue() : null;
    }

    /**
     * @return the shortest length of the represented strings.
     */
    private int minLength() {
        assert contentRegex != null;
        return (int) contentRegex.stream().filter(item -> !item.canBeEmpty()).count();
    }

    /**
     * @return the number of leading positions that are never absent: their position is their index in the string.
     */
    private int fixedPrefix() {
        assert contentRegex != null;
        int i = 0;
        while (i < contentRegex.size() && !contentRegex.get(i).canBeEmpty()) {
            i++;
        }
        return i;
    }

    /**
     * @return the number of trailing positions that are never absent.
     */
    private int fixedSuffix() {
        assert contentRegex != null;
        int i = 0;
        while (i < contentRegex.size() && !contentRegex.get(contentRegex.size() - 1 - i).canBeEmpty()) {
            i++;
        }
        return i;
    }

    /**
     * @return all chars the represented strings can contain.
     */
    @NotNull
    private Set<Character> allPossibleChars() {
        assert contentRegex != null;
        Set<Character> chars = new HashSet<>();
        contentRegex.forEach(item -> chars.addAll(item.possibleChars()));
        return chars;
    }

    /**
     * @param value an argument.
     * @return the exact text of a known string or char argument, null otherwise.
     */
    @Nullable
    private static String knownText(@Nullable IValue value) {
        if (value instanceof IStringValue string && string.getInformation()) {
            return string.getValue();
        }
        if (value instanceof ICharValue character && character.getInformation()) {
            return String.valueOf((char) (int) character.getValue());
        }
        return null;
    }

    /**
     * @param other another known string.
     * @return whether the two strings certainly have different contents.
     */
    private boolean certainlyDifferent(@NotNull StringRegexValue other) {
        assert this.contentRegex != null && other.contentRegex != null;
        if (this.contentRegex.size() < other.minLength() || other.contentRegex.size() < this.minLength()) {
            return true;    // the lengths never match
        }
        int prefix = Math.min(this.fixedPrefix(), other.fixedPrefix());
        for (int i = 0; i < prefix; i++) {
            if (disjoint(this.contentRegex.get(i), other.contentRegex.get(i))) {
                return true;
            }
        }
        int suffix = Math.min(this.fixedSuffix(), other.fixedSuffix());
        for (int i = 1; i <= suffix; i++) {
            if (disjoint(this.contentRegex.get(this.contentRegex.size() - i), other.contentRegex.get(other.contentRegex.size() - i))) {
                return true;
            }
        }
        return false;
    }

    private static boolean disjoint(@NotNull RegexItem one, @NotNull RegexItem two) {
        return one.possibleChars().stream().noneMatch(two.possibleChars()::contains);
    }

    /**
     * @param text a known text.
     * @param atStart whether to compare the start (startsWith) or the end (endsWith) of this string.
     * @return whether this string starts/ends with the text: TRUE or FALSE if known, null if unknown.
     */
    @Nullable
    private java.lang.Boolean matchesAtEnd(@NotNull String text, boolean atStart) {
        assert contentRegex != null;
        if (contentRegex.size() < text.length()) {
            return false;
        }
        int fixed = atStart ? fixedPrefix() : fixedSuffix();
        boolean certain = text.length() <= fixed;
        for (int i = 0; i < Math.min(fixed, text.length()); i++) {
            RegexItem item = atStart ? contentRegex.get(i) : contentRegex.get(contentRegex.size() - 1 - i);
            char expected = atStart ? text.charAt(i) : text.charAt(text.length() - 1 - i);
            if (!item.possibleChars().contains(expected)) {
                return false;
            }
            if (!(item instanceof RegexChar)) {
                certain = false;
            }
        }
        return certain ? java.lang.Boolean.TRUE : null;
    }

    /**
     * @param result a result of the default string domain.
     * @return the result in this domain.
     */
    @NotNull
    private static IValue fromDefaultDomain(@NotNull IValue result) {
        if (result instanceof StringValue string) {
            return string.getInformation() ? new StringRegexValue(string.getValue()) : new StringRegexValue();
        }
        return result;
    }

    @Override
    public IValue callMethod(@NotNull String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        String exact = exactText();
        String argument = paramVars == null || paramVars.isEmpty() ? null : knownText(paramVars.getFirst());
        switch (methodName) {
            case "parseInt", "parseDouble", "parseBoolean", "valueOf" -> {
                // static methods: the string is the argument; the semantics of the default string domain
                List<IValue> arguments = paramVars == null ? new ArrayList<>() : new ArrayList<>(paramVars);
                StringValue receiver = argument == null ? new StringValue() : new StringValue(argument);
                return fromDefaultDomain(receiver.callMethod(methodName, arguments, method, expectedType));
            }
            default -> {
                // instance methods
            }
        }
        if (exact != null) {
            // exact strings: Java's semantics of the default string domain
            return fromDefaultDomain(new StringValue(exact).callMethod(methodName, paramVars, method, expectedType));
        }
        if (!known()) {
            return Value.valueFactory(expectedType);
        }
        assert contentRegex != null;
        switch (methodName) {
            case "length" -> {
                int min = minLength();
                int max = contentRegex.size();
                if (min == max) {
                    return Value.valueFactory(max);
                }
                if (max - min < MAX_LENGTH_SET) {
                    Set<java.lang.Integer> lengths = new HashSet<>();
                    for (int i = min; i <= max; i++) {
                        lengths.add(i);
                    }
                    return Value.valueFactory(lengths);
                }
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "isEmpty" -> {
                if (contentRegex.isEmpty()) {
                    return Value.valueFactory(true);
                }
                return minLength() > 0 ? Value.valueFactory(false) : Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "isBlank" -> {
                boolean allBlank = true;
                for (RegexItem item : contentRegex) {
                    boolean anyBlank = item.possibleChars().stream().anyMatch(Character::isWhitespace);
                    boolean onlyBlank = item.possibleChars().stream().allMatch(Character::isWhitespace);
                    if (!item.canBeEmpty() && !anyBlank) {
                        return Value.valueFactory(false);   // a char that is never whitespace
                    }
                    allBlank &= onlyBlank;
                }
                return allBlank ? Value.valueFactory(true) : Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "startsWith", "endsWith" -> {
                if (argument == null || paramVars.size() != 1) {
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
                java.lang.Boolean matches = matchesAtEnd(argument, methodName.equals("startsWith"));
                return matches == null ? Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN)) : Value.valueFactory(matches);
            }
            case "contains" -> {
                if (argument != null
                        && (contentRegex.size() < argument.length() || argument.chars().anyMatch(c -> !allPossibleChars().contains((char) c)))) {
                    return Value.valueFactory(false);
                }
                return argument != null && argument.isEmpty() ? Value.valueFactory(true) : Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "indexOf", "lastIndexOf" -> {
                if (argument != null && paramVars.size() == 1 && argument.length() == 1 && !allPossibleChars().contains(argument.charAt(0))) {
                    return Value.valueFactory(-1);
                }
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "equals", "contentEquals" -> {
                IValue other = paramVars.getFirst();
                if (other instanceof StringRegexValue otherString && otherString.known() && certainlyDifferent(otherString)) {
                    return Value.valueFactory(false);
                }
                if (other instanceof NullValue || other instanceof INumberValue || other instanceof BooleanValue
                        || (other instanceof StringRegexValue otherString && !otherString.unknown && otherString.contentRegex == null)) {
                    return Value.valueFactory(false);
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "charAt" -> {
                if (paramVars.getFirst() instanceof INumberValue index && index.getInformation() && index.getValue() >= 0
                        && index.getValue() < fixedPrefix() && contentRegex.get((int) index.getValue()) instanceof RegexChar regexChar) {
                    return Value.valueFactory(regexChar.getContent());
                }
                return Value.valueFactory(new Type(Type.TypeEnum.CHAR));
            }
            case "toUpperCase", "toLowerCase" -> {
                boolean upper = methodName.equals("toUpperCase");
                List<RegexItem> newContentRegex = new ArrayList<>();
                for (RegexItem item : contentRegex) {
                    if (item instanceof RegexChar regexChar) {
                        char c = regexChar.getContent();
                        newContentRegex.add(new RegexChar(upper ? Character.toUpperCase(c) : Character.toLowerCase(c)));
                    } else if (item instanceof RegexChars regexChars) {
                        List<Character> converted = new ArrayList<>();
                        for (Character c : regexChars.getContent()) {
                            converted.add(c == null ? null : upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
                        }
                        newContentRegex.add(new RegexChars(converted));
                    }
                }
                return new StringRegexValue(newContentRegex, false);
            }
            case "toString", "intern" -> {
                return copy();
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public Value accessField(@NotNull String fieldName, @NotNull Type expectedType) {
        throw new UnsupportedOperationException("Access field not supported in StringRegexValue");
    }

    /**
     * @param value an operand of a string concatenation.
     * @return its positions, or null if unknown.
     */
    @Nullable
    private static List<RegexItem> concatenationOperand(@NotNull IValue value) {
        if (value instanceof StringRegexValue string) {
            if (string.unknown) {
                return null;
            }
            return string.contentRegex == null ? toRegex("null") : string.contentRegex;
        }
        if (value instanceof NullValue) {
            return toRegex("null");
        }
        if (value instanceof INumberValue number && !(value instanceof ICharValue)) {
            return number.getInformation() ? toRegex(Value.numberToJavaString(number)) : null;
        }
        if (value instanceof BooleanValue bool) {
            return bool.getInformation() ? toRegex(Boolean.toString(bool.getValue())) : null;
        }
        String text = knownText(value);
        return text == null ? null : toRegex(text);
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        switch (operator) {
            case "+" -> {
                List<RegexItem> left = concatenationOperand(this);
                List<RegexItem> right = concatenationOperand(other);
                if (left == null || right == null) {
                    return new StringRegexValue();
                }
                List<RegexItem> result = new ArrayList<>(left);     // items are immutable: sharing is fine
                result.addAll(right);
                return new StringRegexValue(result, false);
            }
            case "==", "!=" -> {
                boolean otherIsNull = other instanceof NullValue || (other instanceof StringRegexValue s && !s.unknown && s.contentRegex == null);
                java.lang.Boolean equal = null;
                if (!unknown && otherIsNull) {
                    equal = contentRegex == null;
                } else if (known() && other instanceof StringRegexValue otherString && otherString.known() && certainlyDifferent(otherString)) {
                    equal = false;      // reference comparison: different contents are different objects
                } else if (known() && other instanceof StringRegexValue otherString && !otherString.unknown && otherString.contentRegex == null) {
                    equal = false;
                }
                if (equal == null) {
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
                return Value.valueFactory(operator.equals("==") == equal);
            }
            default -> {
                return new VoidValue();
            }
        }
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return new StringRegexValue(contentRegex == null ? null : new ArrayList<>(contentRegex), unknown);
    }

    @NotNull
    @Override
    public JavaObject copy(Map<JavaObject, JavaObject> copiedObjects) {
        // StringValue doesn't have fields that could create cycles,
        // so we can just return a simple copy
        return copy();
    }

    @Override
    public void merge(@NotNull IValue other, Set<JavaObject> visited) {
        // joins of control flow call this variant: without the override the field-only merge of JavaObject was used
        merge(other);
    }

    @Override
    public void merge(@NotNull IValue other) {
        boolean otherIsNull = other instanceof NullValue
                || (other instanceof IJavaObject javaObject && !(other instanceof StringRegexValue) && javaObject.isNull());
        if (unknown) {
            return;
        }
        if (otherIsNull) {
            if (contentRegex != null) {
                setToUnknown();     // null or a string cannot be represented
            }
            return;
        }
        if (!(other instanceof StringRegexValue otherString) || otherString.unknown) {     // e.g. VoidValue: unknown string
            setToUnknown();
            return;
        }
        if (this.contentRegex == null && otherString.contentRegex == null) {
            return;
        }
        if (this.contentRegex == null || otherString.contentRegex == null) {
            setToUnknown();
            return;
        }
        // position-wise: positions only one string has may be absent
        List<RegexItem> merged = new ArrayList<>();
        int maxLength = Math.max(this.contentRegex.size(), otherString.contentRegex.size());
        for (int i = 0; i < maxLength; i++) {
            RegexItem mine = i < this.contentRegex.size() ? this.contentRegex.get(i) : null;
            RegexItem theirs = i < otherString.contentRegex.size() ? otherString.contentRegex.get(i) : null;
            merged.add(mine == null ? theirs.merge(null) : mine.merge(theirs));
        }
        this.contentRegex = merged;
    }

    @Override
    public void setToUnknown() {
        contentRegex = new ArrayList<>();
        unknown = true;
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
        this.contentRegex = null;
        unknown = false;
    }

    @Override
    public boolean isNull() {
        return !unknown && contentRegex == null;
    }

    /**
     * @return true if the string value has definite information (i.e., a known value), false otherwise.
     */
    public boolean getInformation() {
        if (unknown) {
            return false;
        }
        if (contentRegex == null) {
            return true; // null is a definite value
        }
        for (RegexItem item : contentRegex) {
            if (!(item instanceof RegexChar)) {
                return false;
            }
        }
        return true;
    }

    /**
     * @return if known, the string value.
     */
    public String getValue() {
        assert getInformation();
        if (contentRegex == null) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (RegexItem item : contentRegex) {
            sb.append(((RegexChar) item).getContent());
        }
        return sb.toString();
    }

    /**
     * Should only be used in tests!
     * @return the regex representation of the string content. Null if the string is null.
     */
    @Nullable
    @TestOnly
    public List<RegexItem> getContentRegex() {
        return contentRegex;
    }

}
