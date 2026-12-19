package de.jplag.java_cpg.ai.variables.values;

import java.util.List;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.jplag.java_cpg.ai.ArrayAiType;
import de.jplag.java_cpg.ai.CharAiType;
import de.jplag.java_cpg.ai.FloatAiType;
import de.jplag.java_cpg.ai.IntAiType;
import de.jplag.java_cpg.ai.JavaLanguageFeatureNotSupportedException;
import de.jplag.java_cpg.ai.StringAiType;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.arrays.IJavaArray;
import de.jplag.java_cpg.ai.variables.values.arrays.JavaArray;
import de.jplag.java_cpg.ai.variables.values.arrays.JavaLengthArray;
import de.jplag.java_cpg.ai.variables.values.chars.CharSetValue;
import de.jplag.java_cpg.ai.variables.values.chars.CharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.FloatSetValue;
import de.jplag.java_cpg.ai.variables.values.numbers.FloatValue;
import de.jplag.java_cpg.ai.variables.values.numbers.ILongNumber;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.numbers.IntIntervalValue;
import de.jplag.java_cpg.ai.variables.values.numbers.IntSetValue;
import de.jplag.java_cpg.ai.variables.values.numbers.IntValue;
import de.jplag.java_cpg.ai.variables.values.numbers.LongIntervalValue;
import de.jplag.java_cpg.ai.variables.values.numbers.LongSetValue;
import de.jplag.java_cpg.ai.variables.values.numbers.LongValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;
import de.jplag.java_cpg.ai.variables.values.string.StringCharInclValue;
import de.jplag.java_cpg.ai.variables.values.string.StringRegexValue;
import de.jplag.java_cpg.ai.variables.values.string.StringValue;

import kotlin.Pair;

/**
 * Abstract super class for all values.
 * <p>
 * Also contains factory methods to create Value instances based on the configured AI types.
 * @author ujiqk
 * @version 1.0
 */
public abstract class Value implements IValue {

    private static IntAiType usedIntAiType = IntAiType.DEFAULT;
    private static FloatAiType usedFloatAiType = FloatAiType.DEFAULT;
    private static StringAiType usedStringAiType = StringAiType.DEFAULT;
    private static CharAiType usedCharAiType = CharAiType.DEFAULT;
    private static ArrayAiType usedArrayAiType = ArrayAiType.DEFAULT;

    @NotNull
    private final Type type;
    @Nullable
    private Pair<IJavaArray, INumberValue> arrayPosition;    // necessary for an array assign to work
    @Nullable
    private IJavaObject parentObject;                        // necessary for some field access

    protected Value(@NotNull Type type) {
        this.type = type;
    }

    /**
     * The default is {@link IntAiType#DEFAULT}.
     * @param intAiType the type to use for integer values.
     */
    public static void setUsedIntAiType(@NotNull IntAiType intAiType) {
        usedIntAiType = intAiType;
    }

    /**
     * The default is {@link FloatAiType#DEFAULT}.
     * @param floatAiType the type to use for float values.
     */
    public static void setUsedFloatAiType(@NotNull FloatAiType floatAiType) {
        usedFloatAiType = floatAiType;
    }

    /**
     * The default is {@link StringAiType#DEFAULT}.
     * @param stringAiType the type to use for string values.
     */
    public static void setUsedStringAiType(@NotNull StringAiType stringAiType) {
        usedStringAiType = stringAiType;
    }

    /**
     * The default is {@link CharAiType#DEFAULT}.
     * @param charAiType the type to use for char values.
     */
    public static void setUsedCharAiType(@NotNull CharAiType charAiType) {
        usedCharAiType = charAiType;
    }

    /**
     * The default is {@link ArrayAiType#DEFAULT}.
     * @param arrayAiType the type to use for array values.
     */
    public static void setUsedArrayAiType(@NotNull ArrayAiType arrayAiType) {
        usedArrayAiType = arrayAiType;
    }

    // ------------------ Value Factories ------------------//

    /**
     * Constructs a Value instance based on the provided type.
     * @param type the type of the value.
     * @return a Value instance corresponding to the specified type.
     * @throws IllegalArgumentException if the type is unsupported.
     */
    @NotNull
    public static IValue valueFactory(@NotNull Type type) {
        return switch (type.getTypeEnum()) {
            case INT -> getNewIntValue();
            case LONG -> getNewLongValue();
            case STRING -> getNewStringValue();
            case BOOLEAN -> new BooleanValue();
            case OBJECT -> new JavaObject(type);
            case VOID, UNKNOWN -> new VoidValue();      // ToDo: split VOID and UNKNOWN
            case ARRAY, LIST -> getNewArayValue(type.getInnerType());
            case NULL -> {
                JavaObject obj = new JavaObject(type);
                obj.setInitialValue();
                yield obj;
            }
            case FLOAT -> getNewFloatValue();
            case FUNCTION -> new FunctionValue();
            case CHAR -> getNewCharValue();
            default -> throw new IllegalArgumentException("Unsupported type: " + type);
        };
    }

    /**
     * @param number a number value with exact information.
     * @return the string Java's string conversion produces for the value, e.g. "5" for an int, "a" for a char and "5.0" for
     * a double.
     */
    @NotNull
    public static String numberToJavaString(@NotNull INumberValue number) {
        double v = number.getValue();
        return switch (((IValue) number).getType().getTypeEnum()) {
            case INT -> Integer.toString((int) v);
            case LONG -> Long.toString(((ILongNumber) number).getLongValue());
            case CHAR -> String.valueOf((char) (int) v);
            default -> java.lang.Double.toString(v);
        };
    }

    /**
     * Converts a numeric value to a Java primitive type, as done by casts and by implicit widening in assignments.
     * @param value the value to convert.
     * @param primitiveName the name of the target type, e.g. "int", "double" or "char". Other names leave the value
     * unchanged.
     * @return the converted value; the value itself if no conversion is necessary.
     */
    @NotNull
    public static IValue convertToPrimitive(@NotNull IValue value, @Nullable String primitiveName) {
        if (primitiveName == null || !(value instanceof INumberValue number)) {
            return value;
        }
        Type.TypeEnum source = value.getType().getTypeEnum();
        boolean known = number.getInformation();
        switch (primitiveName) {
            case "long" -> {
                return source == Type.TypeEnum.LONG ? value : toLongDomain(number);   // widening keeps intervals
            }
            case "int", "short", "byte", "char" -> {
                if ((source == Type.TypeEnum.INT && primitiveName.equals("int")) || (source == Type.TypeEnum.CHAR && primitiveName.equals("char"))) {
                    return value;
                }
                Type.TypeEnum target = primitiveName.equals("char") ? Type.TypeEnum.CHAR : Type.TypeEnum.INT;
                if (!known && source == Type.TypeEnum.LONG && primitiveName.equals("int")) {
                    return longToInt(number);   // the low 32 bits of the possible values
                }
                if (!known) {
                    return valueFactory(new Type(target));
                }
                // a double is converted to int first (saturating), a long is truncated to its low 32 bits (JLS 5.1.3)
                int intValue = source == Type.TypeEnum.FLOAT ? (int) number.getValue()
                        : source == Type.TypeEnum.LONG ? (int) ((ILongNumber) number).getLongValue() : (int) number.getValue();
                return switch (primitiveName) {
                    case "short" -> valueFactory((int) (short) intValue);
                    case "byte" -> valueFactory((int) (byte) intValue);
                    case "char" -> valueFactory((char) intValue);
                    default -> valueFactory(intValue);
                };
            }
            case "double", "float" -> {
                if (source == Type.TypeEnum.FLOAT && primitiveName.equals("double")) {
                    return value;
                }
                if (!known) {
                    return valueFactory(new Type(Type.TypeEnum.FLOAT));
                }
                double v = source == Type.TypeEnum.LONG ? (double) ((ILongNumber) number).getLongValue() : number.getValue();
                return valueFactory(primitiveName.equals("float") ? (double) (float) v : v);
            }
            default -> {
                return value;
            }
        }
    }

    /**
     * Value factory for when a value is known.
     * @param value the known value.
     * @return a {@link Value} instance representing the known value.
     * @throws IllegalStateException if the value type is unsupported.
     * @throws JavaLanguageFeatureNotSupportedException if the value type is not supported by the AI configuration.
     */
    @NotNull
    public static IValue valueFactory(@Nullable Object value) {
        if (value == null) {
            IJavaObject obj = new JavaObject(new Type(Type.TypeEnum.OBJECT));
            obj.setInitialValue();
            return obj;
        }
        switch (value) {
            case String s -> {
                return getNewStringValue(s);
            }
            case Integer i -> {
                return getNewIntValue(i);
            }
            case Boolean b -> {
                return new BooleanValue(b);
            }
            case Double d -> {
                return getNewFloatValue(d);
            }
            case Long l -> {
                return getNewLongValue(l);
            }
            case Float f -> {
                return getNewFloatValue(f.doubleValue());
            }
            case Character c -> {
                return getNewCharValue(c);
            }
            default -> throw new IllegalStateException("Unexpected value: " + value);
        }
    }

    /**
     * Value factory for when a value could have multiple possible values.
     * @param values the possible values.
     * @param <T> The type of the values.
     * @return a {@link Value} instance representing the possible values.
     * @throws IllegalStateException if the set of values contains unsupported types.
     */
    @NotNull
    @SuppressWarnings("unchecked")
    public static <T> IValue valueFactory(@NotNull Set<T> values) {
        assert !values.isEmpty();
        Object first = values.iterator().next();
        return switch (first) {
            case String _ -> getNewStringValue((Set<String>) values);
            case Integer _ -> getNewIntValue((Set<Integer>) values);
            case Double _ -> getNewFloatValue((Set<Double>) values);
            case Character _ -> getNewCharValue((Set<Character>) values);
            case Long _ -> getNewLongValue(((Set<Long>) values).stream().map(v -> new long[] {v, v}).toList());
            default -> throw new IllegalStateException("Unexpected value type in list: " + first.getClass());
        };
    }

    /**
     * Value factory for when a value has lower/upper bounds.
     * @param lowerBound the lower bound.
     * @param upperBound the upper bound.
     * @param <T> The type of the bounds.
     * @return a {@link Value} instance representing the bounded value.
     * @throws IllegalStateException if the bound types are unsupported.
     */
    @NotNull
    public static <T> IValue valueFactory(@NotNull T lowerBound, @NotNull T upperBound) {
        return switch (lowerBound) {
            case String _ -> throw new IllegalStateException("Strings dont have bounds");
            case Integer _ -> getNewIntValue((int) lowerBound, (int) upperBound);
            case Double _ -> getNewFloatValue((double) lowerBound, (double) upperBound);
            default -> throw new IllegalStateException("Unexpected value type in bound : " + lowerBound.getClass());
        };
    }

    /**
     * Creates a new integer value based on the configured AI type.
     * @return a new integer value instance.
     */
    @NotNull
    public static INumberValue getNewIntValue() {
        return switch (usedIntAiType) {
            case INTERVALS -> new IntIntervalValue();
            case DEFAULT -> new IntValue();
            case SET -> new IntSetValue();
        };
    }

    @NotNull
    protected static INumberValue getNewIntValue(int number) {
        return switch (usedIntAiType) {
            case INTERVALS -> new IntIntervalValue(number);
            case DEFAULT -> new IntValue(number);
            case SET -> new IntSetValue(number);
        };
    }

    @NotNull
    private static Value getNewIntValue(@NotNull Set<Integer> possibleNumbers) {
        return switch (usedIntAiType) {
            case INTERVALS -> new IntIntervalValue(possibleNumbers);
            case DEFAULT -> new IntValue(possibleNumbers);
            case SET -> new IntSetValue(possibleNumbers);
        };
    }

    /**
     * @param ranges ranges [lower, upper] of possible values; null or empty for no information.
     * @return an int value of the configured domain that is in one of the ranges.
     */
    @NotNull
    public static INumberValue getNewIntValue(@Nullable List<int[]> ranges) {
        if (ranges == null || ranges.isEmpty()) {
            return getNewIntValue();
        }
        int lo = ranges.stream().mapToInt(range -> range[0]).min().orElseThrow();
        int hi = ranges.stream().mapToInt(range -> range[1]).max().orElseThrow();
        return switch (usedIntAiType) {
            case DEFAULT -> lo == hi ? new IntValue(lo) : new IntValue();
            case INTERVALS -> new IntIntervalValue(lo, hi);
            case SET -> IntSetValue.fromRanges(ranges);
        };
    }

    /**
     * @return a long value of the configured domain (the int domain setting) without information.
     */
    @NotNull
    public static INumberValue getNewLongValue() {
        return getNewLongValue(null);
    }

    /**
     * @param number the value.
     * @return an exact long value of the configured domain.
     */
    @NotNull
    public static INumberValue getNewLongValue(long number) {
        return getNewLongValue(List.of(new long[] {number, number}));
    }

    /**
     * @param ranges ranges [lower, upper] of possible values; null or empty for no information.
     * @return a long value of the configured domain (the int domain setting) that is in one of the ranges.
     */
    @NotNull
    public static INumberValue getNewLongValue(@Nullable List<long[]> ranges) {
        if (ranges == null || ranges.isEmpty()) {
            return switch (usedIntAiType) {
                case DEFAULT -> new LongValue();
                case INTERVALS -> new LongIntervalValue();
                case SET -> new LongSetValue();
            };
        }
        long lo = ranges.stream().mapToLong(range -> range[0]).min().orElseThrow();
        long hi = ranges.stream().mapToLong(range -> range[1]).max().orElseThrow();
        return switch (usedIntAiType) {
            case DEFAULT -> lo == hi ? new LongValue(lo) : new LongValue();
            case INTERVALS -> new LongIntervalValue(lo, hi);
            case SET -> LongSetValue.fromRanges(ranges);
        };
    }

    /**
     * @param number a number of any type and domain.
     * @return the ranges [lower, upper] of the values the number can have as long (ints and chars are widened, doubles are
     * cast like Java does), null if any long is possible.
     */
    @Nullable
    public static List<long[]> longRanges(@NotNull INumberValue number) {
        if (number instanceof LongSetValue set) {
            return set.ranges();
        }
        if (number instanceof LongIntervalValue interval) {
            return List.of(new long[] {interval.getLowerBound(), interval.getUpperBound()});
        }
        if (number instanceof IntSetValue set) {
            return set.ranges().stream().map(range -> new long[] {range[0], range[1]}).toList();
        }
        if (number instanceof IntIntervalValue interval) {
            return List.of(new long[] {interval.getLowerBound(), interval.getUpperBound()});
        }
        if (number instanceof ILongNumber longNumber) {
            return longNumber.getInformation() ? List.of(new long[] {longNumber.getLongValue(), longNumber.getLongValue()}) : null;
        }
        if (number.getInformation()) {
            long value = (long) number.getValue();
            return List.of(new long[] {value, value});
        }
        return switch (((IValue) number).getType().getTypeEnum()) {
            case CHAR -> List.of(new long[] {Character.MIN_VALUE, Character.MAX_VALUE});
            case INT -> List.of(new long[] {Integer.MIN_VALUE, Integer.MAX_VALUE});
            default -> null;
        };
    }

    /**
     * Widening to long (binary numeric promotion, casts) that keeps the possible values.
     * @param number a number.
     * @return the number as long value of the configured domain.
     */
    @NotNull
    public static INumberValue toLongDomain(@NotNull INumberValue number) {
        return getNewLongValue(longRanges(number));
    }

    /**
     * The narrowing (int) cast of a long: the low 32 bits of every possible value.
     * @param number a long number.
     * @return the result as int value of the configured domain.
     */
    @NotNull
    public static INumberValue longToInt(@NotNull INumberValue number) {
        List<long[]> ranges = longRanges(number);
        if (ranges == null) {
            return getNewIntValue();
        }
        List<int[]> intRanges = new java.util.ArrayList<>();
        for (long[] range : ranges) {
            if (Long.compareUnsigned(range[1] - range[0], 1L << 32) >= 0) {
                return getNewIntValue();
            }
            int lo = (int) range[0];
            int hi = (int) range[1];
            if (lo <= hi) {
                intRanges.add(new int[] {lo, hi});
            } else {    // wraps around the end of the int range
                intRanges.add(new int[] {Integer.MIN_VALUE, hi});
                intRanges.add(new int[] {lo, Integer.MAX_VALUE});
            }
        }
        return getNewIntValue(intRanges);
    }

    @NotNull
    private static Value getNewIntValue(int lowerBound, int upperBound) {
        return switch (usedIntAiType) {
            case INTERVALS -> new IntIntervalValue(lowerBound, upperBound);
            case DEFAULT -> new IntValue(lowerBound, upperBound);
            case SET -> new IntSetValue(lowerBound, upperBound);
        };
    }

    /**
     * @param value a result of an operation of exact {@link IntValue}s or {@link FloatValue}s.
     * @return the value in the configured int and float domains.
     */
    @NotNull
    public static IValue inConfiguredDomain(@NotNull IValue value) {
        if (value instanceof IntValue intValue && usedIntAiType != IntAiType.DEFAULT) {
            return intValue.getInformation() ? getNewIntValue((int) intValue.getValue()) : getNewIntValue();
        }
        if (value instanceof LongValue longValue && usedIntAiType != IntAiType.DEFAULT) {
            return getNewLongValue(longRanges(longValue));
        }
        if (value instanceof FloatValue floatValue && usedFloatAiType != FloatAiType.DEFAULT) {
            return floatValue.getInformation() ? getNewFloatValue(floatValue.getValue()) : getNewFloatValue();
        }
        return value;
    }

    @NotNull
    private static Value getNewFloatValue() {
        return switch (usedFloatAiType) {
            case DEFAULT -> new FloatValue();
            case SET -> new FloatSetValue();
        };
    }

    /**
     * Creates a new float value based on the configured AI type.
     * @param number the float number.
     * @return a new float value instance.
     */
    @NotNull
    public static Value getNewFloatValue(double number) {
        return switch (usedFloatAiType) {
            case DEFAULT -> new FloatValue(number);
            case SET -> new FloatSetValue(number);
        };
    }

    @NotNull
    private static Value getNewFloatValue(@NotNull Set<Double> possibleNumbers) {
        return switch (usedFloatAiType) {
            case DEFAULT -> new FloatValue(possibleNumbers);
            case SET -> new FloatSetValue(possibleNumbers);
        };
    }

    @NotNull
    private static Value getNewFloatValue(double lowerBound, double upperBound) {
        return switch (usedFloatAiType) {
            case DEFAULT -> new FloatValue(lowerBound, upperBound);
            case SET -> new FloatSetValue(lowerBound, upperBound);
        };
    }

    /**
     * Creates a new string value based on the configured AI type.
     * @return a new string value instance without information.
     */
    @NotNull
    public static IStringValue getNewStringValue() {
        return switch (usedStringAiType) {
            case DEFAULT -> new StringValue();
            case CHAR_INCLUSION -> new StringCharInclValue();
            case REGEX -> new StringRegexValue();
        };
    }

    /**
     * Creates a new string value based on the configured AI type.
     * @param value the string value.
     * @return a new string value instance.
     */
    @NotNull
    public static Value getNewStringValue(String value) {
        return switch (usedStringAiType) {
            case DEFAULT -> new StringValue(value);
            case CHAR_INCLUSION -> new StringCharInclValue(value);
            case REGEX -> new StringRegexValue(value);
        };
    }

    @NotNull
    private static Value getNewStringValue(@NotNull Set<String> values) {
        return switch (usedStringAiType) {
            case DEFAULT -> new StringValue();
            case CHAR_INCLUSION -> new StringCharInclValue(values);
            case REGEX -> new StringRegexValue(values);
        };
    }

    @NotNull
    private static Value getNewCharValue() {
        return switch (usedCharAiType) {
            case DEFAULT -> new CharValue();
            case SET -> new CharSetValue();
        };
    }

    @NotNull
    private static Value getNewCharValue(char character) {
        return switch (usedCharAiType) {
            case DEFAULT -> new CharValue(character);
            case SET -> new CharSetValue(character);
        };
    }

    @NotNull
    private static Value getNewCharValue(@NotNull Set<Character> characters) {
        return switch (usedCharAiType) {
            case DEFAULT -> new CharValue(characters);
            case SET -> new CharSetValue(characters);
        };
    }

    /**
     * Creates a new array value based on the configured AI type.
     * @return a new array value instance.
     */
    @NotNull
    public static IJavaArray getNewArayValue() {
        return switch (usedArrayAiType) {
            case DEFAULT -> new JavaArray(new Type(Type.TypeEnum.UNKNOWN));
            case LENGTH -> new JavaLengthArray(new Type(Type.TypeEnum.UNKNOWN));
        };
    }

    /**
     * Creates a new array value with the specified inner type.
     * @param innerType the type of the elements in the array.
     * @return a new array value instance.
     */
    @NotNull
    public static IJavaArray getNewArayValue(Type innerType) {
        if (innerType == null) {
            innerType = new Type(Type.TypeEnum.UNKNOWN);
        }
        return switch (usedArrayAiType) {
            case DEFAULT -> new JavaArray(innerType);
            case LENGTH -> new JavaLengthArray(innerType);
        };
    }

    /**
     * Creates a new array value with the specified values.
     * @param values the values to initialize the array with.
     * @return a new array value instance.
     */
    @NotNull
    public static IJavaArray getNewArayValue(List<IValue> values) {
        return switch (usedArrayAiType) {
            case DEFAULT -> new JavaArray(values);
            case LENGTH -> new JavaLengthArray(values);
        };
    }

    /**
     * Creates a new array value with the specified inner type and length.
     * @param innerType the type of the elements in the array.
     * @param length the length of the array.
     * @return a new array value instance.
     */
    @NotNull
    public static IJavaArray getNewArayValue(Type innerType, INumberValue length) {
        return switch (usedArrayAiType) {
            case DEFAULT -> new JavaArray(length, innerType);
            case LENGTH -> new JavaLengthArray(innerType, length);
        };
    }

    // ------------------ End of Value Factories ------------------//

    /**
     * @param value a value.
     * @return TRUE if the value is certainly null, FALSE if it is certainly not null, null if unknown.
     */
    @Nullable
    public static java.lang.Boolean nullness(@NotNull IValue value) {
        if (value instanceof NullValue) {
            return java.lang.Boolean.TRUE;
        }
        if (value instanceof INumberValue || value instanceof BooleanValue) {
            return java.lang.Boolean.FALSE;     // primitives (chars are numbers)
        }
        if (value instanceof ReferenceValue reference) {
            return reference.isNull() ? java.lang.Boolean.TRUE : reference.mayBeNull() ? null : java.lang.Boolean.FALSE;
        }
        if (value instanceof de.jplag.java_cpg.ai.variables.objects.ISpecialObject) {
            return null;
        }
        if (value instanceof IStringValue string && string.getInformation()) {
            return string.getValue() == null;
        }
        if (value instanceof IJavaObject object && object.isNull()) {
            return java.lang.Boolean.TRUE;
        }
        return null;
    }

    /**
     * @return the type of this value.
     */
    @NotNull
    public Type getType() {
        return type;
    }

    /**
     * Performs a binary operation between this value and another value.
     * @param operator the operator.
     * @param other the other value.
     * @return the result value. VoidValue if the operation does not return a value.
     * @throws UnsupportedOperationException if the operation is not supported between the two value types.
     */
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        throw new UnsupportedOperationException("Binary operation " + operator + " not supported between " + getType() + " and " + other.getType());
    }

    /**
     * Performs a unary operation on this value.
     * @param operator the operator.
     * @return the result value. VoidValue if the operation does not return a value.
     * @throws IllegalArgumentException if the operation is not supported for this value type.
     */
    public IValue unaryOperation(@NotNull String operator) {
        switch (operator) {
            case "throw" -> {
                return new VoidValue();
            }
            default -> throw new IllegalArgumentException("Unary operation " + operator + " not supported for " + getType());
        }
    }

    /**
     * {@link #setParentObject(IJavaObject)} must be called before to use this method.
     * @return the parent object of this value. Can be null.
     */
    @Nullable
    public IJavaObject getParentObject() {
        return parentObject;
    }

    /**
     * Sets the parent object of this value. Must be called before some filed accesses.
     * @param parentObject the parent object. Can be null.
     */
    public void setParentObject(@Nullable IJavaObject parentObject) {
        this.parentObject = parentObject;
    }

    /**
     * {@link #setArrayPosition(IJavaArray, INumberValue)} must be called before to use this method.
     * @return the position of this value in the array that contains it.
     */
    public Pair<IJavaArray, INumberValue> getArrayPosition() {
        assert arrayPosition != null;
        return arrayPosition;
    }

    /**
     * Sets the position of this value in the array that contains it. Necessary to set before array assignments.
     * @param array the array that contains this value.
     * @param index the index of this value in the array.
     */
    public void setArrayPosition(@NotNull IJavaArray array, @NotNull INumberValue index) {
        this.arrayPosition = new Pair<>(array, index);
    }

}
