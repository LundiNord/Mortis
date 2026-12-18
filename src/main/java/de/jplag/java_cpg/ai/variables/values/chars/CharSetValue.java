package de.jplag.java_cpg.ai.variables.values.chars;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;

/**
 * Char value representation that can hold a set of possible char values or be unknown.
 * @author ujiqk
 * @version 1.0
 */
public class CharSetValue extends Value implements ICharValue {

    private static final int MAX_COMBINATIONS = 256;

    private Set<Character> maybeContained;
    private boolean information;

    /**
     * an unknown char value.
     */
    public CharSetValue() {
        super(new Type(Type.TypeEnum.CHAR));
        this.information = false;
    }

    /**
     * an exactly known char value.
     * @param character the known character
     */
    public CharSetValue(char character) {
        super(new Type(Type.TypeEnum.CHAR));
        this.information = true;
        this.maybeContained = new HashSet<>();
        this.maybeContained.add(character);
    }

    /**
     * a char value that can be one of the given characters.
     * @param characters the possible characters
     */
    public CharSetValue(@NotNull Set<Character> characters) {
        super(new Type(Type.TypeEnum.CHAR));
        this.information = !characters.isEmpty();
        this.maybeContained = new HashSet<>(characters);
    }

    /**
     * Copy constructor.
     */
    private CharSetValue(Set<Character> maybeContained, boolean information) {
        super(new Type(Type.TypeEnum.CHAR));
        this.maybeContained = maybeContained;
        this.information = information;
    }

    /**
     * @return the possible chars, or null if unknown.
     */
    @Nullable
    private Set<Character> knownChars() {
        return information && maybeContained != null && !maybeContained.isEmpty() ? maybeContained : null;
    }

    /**
     * @param result a result of an operation of exact {@link CharValue}s.
     * @return the result in the char set domain.
     */
    @NotNull
    private static IValue toSetDomain(@NotNull IValue result) {
        if (result instanceof CharValue charValue) {
            return charValue.getInformation() ? new CharSetValue((char) charValue.getValue()) : new CharSetValue();
        }
        return result;
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        Set<Character> own = knownChars();
        Set<Character> others = other instanceof CharSetValue otherSet ? otherSet.knownChars() : null;
        if ((operator.equals("==") || operator.equals("!=")) && own != null && others != null) {
            boolean disjoint = own.stream().noneMatch(others::contains);
            boolean equal = own.size() == 1 && others.size() == 1 && own.equals(others);
            if (disjoint || equal) {
                return new BooleanValue(operator.equals("==") == equal);
            }
            return new BooleanValue();
        }
        // all combinations of the possible values, with Java's semantics of CharValue (char op char and char op int are int
        // operations, + String is concatenation)
        List<IValue> rightValues = new ArrayList<>();
        if (others != null) {
            others.forEach(c -> rightValues.add(new CharValue(c)));
        } else if (!(other instanceof CharSetValue) && other instanceof INumberValue number && number.getInformation()) {
            rightValues.add(other);
        }
        if (own != null && !rightValues.isEmpty() && own.size() * rightValues.size() <= MAX_COMBINATIONS) {
            List<IValue> results = new ArrayList<>();
            for (char c : own) {
                for (IValue right : rightValues) {
                    results.add(new CharValue(c).binaryOperation(operator, right));
                }
            }
            IValue combined = combine(results);
            if (combined != null) {
                return combined;
            }
        }
        IValue otherValue = other instanceof CharSetValue ? new CharValue() : other;
        CharValue thisValue = getInformation() ? new CharValue((char) getValue()) : new CharValue();
        return toSetDomain(thisValue.binaryOperation(operator, otherValue));
    }

    /**
     * @param results the results of an operation for all combinations of possible operands.
     * @return the combined result, or null if the results cannot be combined.
     */
    @Nullable
    private static IValue combine(@NotNull List<IValue> results) {
        if (results.stream().allMatch(r -> r instanceof BooleanValue b && b.getInformation())) {
            boolean first = ((BooleanValue) results.getFirst()).getValue();
            boolean same = results.stream().allMatch(r -> ((BooleanValue) r).getValue() == first);
            return same ? new BooleanValue(first) : new BooleanValue();
        }
        if (results.stream().allMatch(r -> r instanceof CharValue c && c.getInformation())) {
            Set<Character> chars = new HashSet<>();
            results.forEach(r -> chars.add((char) ((CharValue) r).getValue()));
            return new CharSetValue(chars);
        }
        if (results.stream().allMatch(r -> r instanceof INumberValue n && n.getInformation() && n.getType().getTypeEnum() == Type.TypeEnum.INT)) {
            Set<java.lang.Integer> ints = new HashSet<>();
            results.forEach(r -> ints.add((int) ((INumberValue) r).getValue()));
            return Value.valueFactory(ints);
        }
        return null;
    }

    @Override
    public IValue unaryOperation(@NotNull String operator) {
        Set<Character> own = knownChars();
        if (own != null && own.size() > 1 && (operator.equals("++") || operator.equals("--"))) {
            Set<Character> results = new HashSet<>();
            for (char c : own) {
                results.add((char) (operator.equals("++") ? c + 1 : c - 1));
            }
            return new CharSetValue(results);
        }
        CharValue thisValue = getInformation() ? new CharValue((char) getValue()) : new CharValue();
        return toSetDomain(thisValue.unaryOperation(operator));
    }

    @NotNull
    @Override
    public Value copy() {
        return new CharSetValue(this.maybeContained == null ? null : new HashSet<>(this.maybeContained), this.information);
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (!(other instanceof ICharValue otherChar)) {
            setToUnknown();
            return;
        }
        Set<Character> others = other instanceof CharSetValue otherSet ? otherSet.knownChars()
                : (otherChar.getInformation() ? Set.of((char) otherChar.getValue()) : null);
        if (others == null || knownChars() == null) {
            setToUnknown();
        } else {
            this.maybeContained = new HashSet<>(this.maybeContained);   // the set may be shared
            this.maybeContained.addAll(others);
        }
    }

    @Override
    public void setToUnknown() {
        this.information = false;
    }

    @Override
    public void setInitialValue() {
        this.information = true;
        this.maybeContained = new HashSet<>();
        this.maybeContained.add(DEFAULT_VALUE);
    }

    @Override
    public boolean getInformation() {
        return this.information && this.maybeContained.size() == 1;
    }

    @Override
    public double getValue() {
        assert getInformation();
        return this.maybeContained.iterator().next();
    }

}
