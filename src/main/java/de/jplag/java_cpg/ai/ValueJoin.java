package de.jplag.java_cpg.ai;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.NotNull;

import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.numbers.FloatSetValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;
import de.jplag.java_cpg.ai.variables.values.string.StringCharInclValue;
import de.jplag.java_cpg.ai.variables.values.string.StringRegexValue;

/**
 * Joins of values where control flow paths meet. Values in a state are never changed in place: the same value object
 * may be part of several states.
 */
final class ValueJoin {

    private ValueJoin() {
    }

    /**
     * @return a value that stands for everything a or b can be.
     */
    @NotNull
    static IValue join(@NotNull IValue a, @NotNull IValue b) {
        if (a == b) {
            return a;
        }
        if (a instanceof ReferenceValue x && b instanceof ReferenceValue y) {
            return x.union(y);
        }
        if (a instanceof VoidValue || b instanceof VoidValue) {
            IValue other = a instanceof VoidValue ? b : a;
            return other instanceof ReferenceValue reference ? reference.union(ReferenceValue.anything()) : ReferenceValue.anything();
        }
        if (a instanceof ReferenceValue reference) {
            return joinWithPlainValue(reference, b);
        }
        if (b instanceof ReferenceValue reference) {
            return joinWithPlainValue(reference, a);
        }
        if (a instanceof IStringValue && b instanceof IStringValue || a instanceof BooleanValue && b instanceof BooleanValue
                || a instanceof INumberValue && b instanceof INumberValue && a.getType().getTypeEnum() == b.getType().getTypeEnum()) {
            if (isSame(a, b)) {
                return a;
            }
            IValue joined = a.copy();
            joined.merge(b);
            return joined;
        }
        return ReferenceValue.plainValueOrNull();    // e.g. an Object variable that holds an Integer or a String
    }

    @NotNull
    private static IValue joinWithPlainValue(@NotNull ReferenceValue reference, @NotNull IValue value) {
        if (reference.isNone()) {
            return value;
        }
        if (reference.isNull() && value instanceof IStringValue) {
            return join(Value.getNewStringValue(null), value);
        }
        ReferenceValue joined = reference.orPlainValue();
        return java.lang.Boolean.FALSE.equals(Value.nullness(value)) ? joined : joined.orNull();
    }

    /**
     * Like {@link #join}, but a plain value that changed becomes unknown: the iterations of a loop end after a few rounds.
     */
    @NotNull
    static IValue widen(@NotNull IValue before, @NotNull IValue after) {
        IValue joined = join(before, after);
        if (joined instanceof ReferenceValue || isSame(before, joined)) {
            return joined;
        }
        return unknownLike(joined);
    }

    /**
     * @return an unknown value of the same kind.
     */
    @NotNull
    static IValue unknownLike(@NotNull IValue value) {
        return switch (value) {
            case ReferenceValue reference -> reference.union(ReferenceValue.anything());
            case VoidValue _ -> ReferenceValue.anything();
            case IStringValue _ -> Value.valueFactory(new Type(Type.TypeEnum.STRING));
            default -> Value.valueFactory(new Type(value.getType().getTypeEnum()));
        };
    }

    /**
     * @return whether both values stand for the same concrete values; false if this is not known.
     */
    static boolean isSame(@NotNull IValue a, @NotNull IValue b) {
        if (a == b) {
            return true;
        }
        if (a instanceof ReferenceValue x && b instanceof ReferenceValue y) {
            return x.sameAs(y);
        }
        if (a.getClass() != b.getClass()) {
            return false;
        }
        if (a instanceof BooleanValue x && b instanceof BooleanValue y) {
            return x.getInformation() == y.getInformation() && (!x.getInformation() || x.getValue() == y.getValue());
        }
        if (a instanceof IStringValue x && b instanceof IStringValue y) {
            if (x.getInformation() || y.getInformation()) {
                return x.getInformation() && y.getInformation() && Objects.equals(x.getValue(), y.getValue());
            }
            if (x instanceof StringCharInclValue charsOfX && y instanceof StringCharInclValue charsOfY) {
                return charsOfX.hasSameCharacters(charsOfY);
            }
            return describe(x).equals(describe(y));
        }
        if (a instanceof FloatSetValue x && b instanceof FloatSetValue y) {
            return x.getIntervals().size() == y.getIntervals().size() && describe(x).equals(describe(y));
        }
        if (a instanceof INumberValue x && b instanceof INumberValue y) {
            if (a.getType().getTypeEnum() != b.getType().getTypeEnum() || x.getInformation() != y.getInformation()) {
                return false;
            }
            if (x.getInformation() && a.getType().getTypeEnum() != Type.TypeEnum.LONG) {
                return Double.compare(x.getValue(), y.getValue()) == 0;
            }
            List<long[]> rangesOfX = Value.longRanges(x);
            List<long[]> rangesOfY = Value.longRanges(y);
            if (rangesOfX == null || rangesOfY == null) {
                return rangesOfX == rangesOfY;
            }
            return Arrays.deepEquals(rangesOfX.toArray(), rangesOfY.toArray());
        }
        return a instanceof VoidValue;
    }

    @NotNull
    private static String describe(@NotNull Object value) {
        return switch (value) {
            case FloatSetValue set -> {
                StringBuilder text = new StringBuilder();
                set.getIntervals()
                        .forEach(interval -> text.append(interval.getLowerBound()).append(':').append(interval.getUpperBound()).append(' '));
                yield text.toString();
            }
            case StringRegexValue regex -> String.valueOf(regex.getContentRegex());
            default -> value.getClass().getName();
        };
    }

}
