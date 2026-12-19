package de.jplag.java_cpg.ai.variables.values.arrays;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.JavaLanguageFeatureNotSupportedException;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IJavaObject;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * A Java Array representation. Java arrays are objects. Lists are modeled as Java arrays.
 * @author ujiqk
 * @version 1.0
 */
public class JavaArray extends JavaObject implements IJavaArray {

    private Type innerType;
    @Nullable
    private List<IValue> values;     // values = null: no information about the array
    /**
     * The length of an array created with {@code new T[n]} whose elements are not tracked because it is too large; null
     * otherwise. Only valid while values is null: every write of values resets it.
     */
    @Nullable
    private java.lang.Integer untrackedLength;
    private boolean fixedLength;     // an array and not a collection
    /**
     * Arrays with more elements do not track them: every element would be copied at every branch.
     */
    public static final int MAX_TRACKED_ELEMENTS = 10_000;
    @NotNull
    private CollectionKind kind = CollectionKind.LIST;

    /**
     * The Java collection class an array value models; determines the order of stack and queue operations.
     */
    public enum CollectionKind {
        /** Arrays, ArrayList and other lists: push/pop/peek are not available. */
        LIST,
        /** java.util.Stack and Vector: push/pop/peek work at the end. */
        STACK,
        /** ArrayDeque and LinkedList: push/pop/peek work at the head, offer/add at the tail. */
        DEQUE,
        /** PriorityQueue with natural ordering: peek/poll return the smallest element. */
        PRIORITY_QUEUE,
        /** PriorityQueue with a comparator: the order of the elements is unknown. */
        PRIORITY_QUEUE_CUSTOM_ORDER
    }

    /**
     * @param kind the Java collection class this value models.
     */
    public void setCollectionKind(@NotNull CollectionKind kind) {
        this.kind = kind;
    }

    /**
     * @param a a value.
     * @param b another value.
     * @return whether {@code a.equals(b)} holds in Java: TRUE or FALSE if known, null if unknown.
     */
    @Nullable
    public static java.lang.Boolean knownEquals(@NotNull IValue a, @NotNull IValue b) {
        if (a instanceof ReferenceValue || b instanceof ReferenceValue) {
            // a reference can stand for several objects, and their classes can override equals
            return a instanceof ReferenceValue x && b instanceof ReferenceValue y && x.isNull() && y.isNull() ? java.lang.Boolean.TRUE : null;
        }
        // an unknown value stands for different numbers, also if both sides are the same analysis object
        if (a instanceof INumberValue x && b instanceof INumberValue y) {
            if (x.getInformation() && y.getInformation() && x.getType().getTypeEnum() == y.getType().getTypeEnum()) {
                return Double.compare(x.getValue(), y.getValue()) == 0;     // boxed equals: NaN equals NaN, 0.0 differs from -0.0
            }
            return null;
        }
        if (a instanceof ICharValue x && b instanceof ICharValue y) {
            return x.getInformation() && y.getInformation() ? (java.lang.Boolean) (x.getValue() == y.getValue()) : null;
        }
        if (a instanceof BooleanValue x && b instanceof BooleanValue y) {
            return x.getInformation() && y.getInformation() ? (java.lang.Boolean) (x.getValue() == y.getValue()) : null;
        }
        if (a instanceof IStringValue x && b instanceof IStringValue y) {
            return x.getInformation() && y.getInformation() ? (java.lang.Boolean) Objects.equals(x.getValue(), y.getValue()) : null;
        }
        boolean aKnownPrimitive = a instanceof INumberValue || a instanceof ICharValue || a instanceof BooleanValue || a instanceof IStringValue;
        boolean bKnownPrimitive = b instanceof INumberValue || b instanceof ICharValue || b instanceof BooleanValue || b instanceof IStringValue;
        if (aKnownPrimitive && bKnownPrimitive) {
            return java.lang.Boolean.FALSE;     // different boxed classes are never equal
        }
        return null;
    }

    /**
     * @param from the first index to look at.
     * @param backwards whether to search from the end.
     * @param element the element to search.
     * @return the index of the first element that equals the given element, -1 if no element is equal, null if unknown.
     */
    @Nullable
    private java.lang.Integer knownIndexOf(@NotNull IValue element, boolean backwards) {
        if (values == null) {
            return null;
        }
        for (int n = 0; n < values.size(); n++) {
            int i = backwards ? values.size() - 1 - n : n;
            java.lang.Boolean equal = knownEquals(values.get(i), element);
            if (equal == null) {
                return null;
            }
            if (equal) {
                return i;
            }
        }
        return -1;
    }

    /**
     * @return the index of the smallest element of a priority queue, or null if unknown.
     */
    @Nullable
    private java.lang.Integer knownMinimumIndex() {
        if (values == null || values.isEmpty() || kind != CollectionKind.PRIORITY_QUEUE) {
            return null;
        }
        int minimum = 0;
        for (int i = 0; i < values.size(); i++) {
            IValue value = values.get(i);
            IValue current = values.get(minimum);
            if (value instanceof INumberValue x && x.getInformation() && current instanceof INumberValue y && y.getInformation()) {
                if (x.getValue() < y.getValue()) {
                    minimum = i;
                }
            } else if (value instanceof IStringValue x && x.getInformation() && current instanceof IStringValue y && y.getInformation()
                    && x.getValue() != null && y.getValue() != null) {
                if (x.getValue().compareTo(y.getValue()) < 0) {
                    minimum = i;
                }
            } else {
                return null;
            }
        }
        return minimum;
    }

    /**
     * @return the index of the head of this collection used by peek, poll, pop and element, or null if unknown.
     */
    @Nullable
    private java.lang.Integer headIndex() {
        if (values == null || values.isEmpty()) {
            return null;
        }
        return switch (kind) {
            case STACK -> values.size() - 1;
            case LIST, DEQUE -> 0;
            case PRIORITY_QUEUE -> knownMinimumIndex();
            case PRIORITY_QUEUE_CUSTOM_ORDER -> null;
        };
    }

    @NotNull
    private IValue unknownElement() {
        if (innerType == null) {
            return new VoidValue();
        }
        return arrayAccess((INumberValue) Value.valueFactory(new Type(Type.TypeEnum.INT)));
    }

    /**
     * @return a list with the same elements; changes to the structure of one do not change the other.
     */
    @NotNull
    private JavaArray shallowCopy() {
        JavaArray copy = values == null ? new JavaArray(innerType) : new JavaArray(innerType, new ArrayList<>(values));
        copy.kind = CollectionKind.LIST;
        return copy;
    }

    /**
     * @return the elements, null if they are not known.
     */
    @Nullable
    public List<IValue> getElements() {
        return values == null ? null : Collections.unmodifiableList(values);
    }

    /**
     * Replaces every known element.
     */
    public void replaceElements(@NotNull java.util.function.UnaryOperator<IValue> replacement) {
        if (values != null) {
            values.replaceAll(replacement);
        }
    }

    /**
     * Joins the elements of two versions of the same array or collection.
     * @param other the other version.
     * @param joinElements the join of two elements.
     * @return an array that stands for both.
     */
    @NotNull
    public JavaArray join(@NotNull JavaArray other, @NotNull java.util.function.BinaryOperator<IValue> joinElements) {
        JavaArray joined = new JavaArray(innerType != null ? innerType : other.innerType, null);
        joined.kind = kind;
        if (values != null && other.values != null && values.size() == other.values.size()) {
            List<IValue> elements = new ArrayList<>(values.size());
            for (int i = 0; i < values.size(); i++) {
                elements.add(joinElements.apply(values.get(i), other.values.get(i)));
            }
            joined.setValues(elements);
        } else if (fixedLength && other.fixedLength && Objects.equals(knownLength(), other.knownLength())) {
            joined.untrackedLength = knownLength();     // the length of an array never changes
        }
        joined.fixedLength = fixedLength && other.fixedLength;
        return joined;
    }

    /**
     * Marks this object as an array, whose length never changes, instead of a collection.
     */
    public void setFixedLength() {
        this.fixedLength = true;
    }

    // ToDo: add explicit information boolean

    /**
     * a Java Array with no information and undefined size.
     * @param innerType the type of the array elements.
     */
    public JavaArray(Type innerType) {
        super(new Type(Type.TypeEnum.ARRAY, innerType));
        this.innerType = innerType;
    }

    /**
     * a Java Array with exact information.
     * @param values the values of the array in the correct order.
     * @throws UnsupportedOperationException if the inner type is not supported.
     */
    public JavaArray(@NotNull List<IValue> values) {
        super(new Type(Type.TypeEnum.ARRAY, new Type(Type.TypeEnum.UNKNOWN)));
        if (values.isEmpty()) {
            this.innerType = null;
            setValues(values);
            return;
        }
        this.innerType = new Type(Type.TypeEnum.VOID);
        for (IValue value : values) {
            if (this.innerType.getTypeEnum() != Type.TypeEnum.VOID) {
                if (value.getType().getTypeEnum() != Type.TypeEnum.VOID && value.getType().getTypeEnum() != this.innerType.getTypeEnum()) {
                    this.innerType = new Type(Type.TypeEnum.UNKNOWN);   // e.g. objects and strings
                    break;
                }
                continue;
            }
            if (value.getType().getTypeEnum() != Type.TypeEnum.VOID) {
                this.innerType = value.getType();
            }
        }
        List<IValue> newValues = new ArrayList<>();
        for (IValue value : values) {   // exchange void values with unknown values of the inner type
            if (value.getType().getTypeEnum() == Type.TypeEnum.VOID) {
                switch (this.innerType.getTypeEnum()) {
                    case INT, LONG -> newValues.add(Value.valueFactory(new Type(this.innerType.getTypeEnum())));
                    case BOOLEAN -> newValues.add(new BooleanValue());
                    case STRING -> newValues.add(Value.valueFactory(new Type(Type.TypeEnum.STRING)));
                    case OBJECT -> newValues.add(new JavaObject(innerType));
                    case ARRAY, LIST -> newValues.add(new JavaArray(innerType.getInnerType()));
                    case FLOAT -> newValues.add(Value.valueFactory(new Type(Type.TypeEnum.FLOAT)));
                    case CHAR -> newValues.add(Value.valueFactory(new Type(Type.TypeEnum.CHAR)));
                    default -> newValues.add(value);
                }
            } else {
                newValues.add(value);
            }

        }
        setValues(newValues);
    }

    /**
     * a Java Array with exact length and type information.
     * @param length the length of the array; must contain information.
     * @param innerType the type of the array elements.
     */
    public JavaArray(@NotNull INumberValue length, Type innerType) {
        super(new Type(Type.TypeEnum.ARRAY, innerType));
        this.innerType = innerType;
        if (length.getInformation()) {
            int len = Math.max(0, (int) length.getValue());
            if (len > MAX_TRACKED_ELEMENTS) {
                untrackedLength = len;  // the length of an array never changes
                return;
            }
            setValues(new ArrayList<>(len));
            for (int i = 0; i < len; i++) {
                values.add(defaultElement(innerType));
            }
        }
    }

    private void setValues(@Nullable List<IValue> values) {
        this.values = values;
        this.untrackedLength = null;
    }

    /**
     * @return the length if known.
     */
    @Nullable
    private java.lang.Integer knownLength() {
        return values != null ? java.lang.Integer.valueOf(values.size()) : untrackedLength;
    }

    /**
     * @param innerType the element type.
     * @return the value Java gives the elements of a new array: 0, false, '\0' or null; unknown for nested arrays (a null
     * array cannot be represented).
     */
    @NotNull
    private static IValue defaultElement(@Nullable Type innerType) {
        if (innerType == null) {
            return new VoidValue();
        }
        return switch (innerType.getTypeEnum()) {
            case INT, LONG, FLOAT, CHAR, BOOLEAN, STRING -> {
                IValue value = Value.valueFactory(innerType);
                value.setInitialValue();
                yield value;
            }
            case OBJECT, ARRAY, LIST -> ReferenceValue.nullReference();
            default -> new VoidValue();
        };
    }

    private JavaArray(@Nullable Type innerType, @Nullable List<IValue> values) {
        super(new Type(Type.TypeEnum.ARRAY, innerType));
        this.innerType = innerType;
        setValues(values);
    }

    /**
     * Access an element of the array.
     * @param index the index to access; does not have to contain information.
     * @return the superset of possible values at the given indexes.
     * @throws UnsupportedOperationException if the inner type is not supported.
     */
    public IValue arrayAccess(INumberValue index) {
        if (values != null && index.getInformation()) {
            int idx = (int) index.getValue();
            if (idx >= 0 && idx < values.size()) {
                return values.get(idx);
            }
        }
        // if no information, return an unknown value of the inner type
        if (innerType == null) {
            return new VoidValue();
        }
        return switch (innerType.getTypeEnum()) {
            case INT, LONG -> Value.valueFactory(new Type(innerType.getTypeEnum()));
            case BOOLEAN -> new BooleanValue();
            case STRING -> Value.valueFactory(new Type(Type.TypeEnum.STRING));
            case OBJECT -> new JavaObject(innerType);
            case ARRAY, LIST -> new JavaArray(innerType.getInnerType());
            case FLOAT -> Value.valueFactory(new Type(Type.TypeEnum.FLOAT));
            case CHAR -> Value.valueFactory(new Type(Type.TypeEnum.CHAR));
            case VOID, UNKNOWN -> new VoidValue();
            default -> throw new UnsupportedOperationException("Array of type " + innerType + " not supported");
        };
    }

    @Override
    public IValue elementJoin() {
        if (values == null || values.isEmpty()) {
            return arrayAccess((INumberValue) Value.valueFactory(new Type(Type.TypeEnum.INT)));
        }
        IValue first = values.getFirst();
        if (values.stream().allMatch(value -> value == first)) {
            return first;   // keep the identity of a single element: changes to it are changes to the array
        }
        IValue joined = first.copy();
        for (int i = 1; i < values.size(); i++) {
            joined.merge(values.get(i));
        }
        return joined;
    }

    /**
     * Assign a value to a position in the array.
     * @param index the index to assign to; does not have to contain information.
     * @param value the value to assign.
     */
    public void arrayAssign(INumberValue index, IValue value) {
        if (values != null && index.getInformation()) {
            int idx = (int) index.getValue();
            if (idx >= 0 && idx < values.size()) {
                values.set(idx, value);
            }
        } else {
            // no information about the elements; writing an element does not change the length
            java.lang.Integer length = knownLength();
            setValues(null);
            untrackedLength = length;
        }
    }

    @Override
    public IValue callMethod(@NotNull String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        switch (methodName) {
            case "toString" -> {
                assert paramVars == null || paramVars.isEmpty();
                return Value.getNewStringValue();
            }
            case "add" -> {
                if (paramVars.size() == 1) {
                    if (values != null) {
                        values.add(paramVars.getFirst());
                    }
                    return Value.valueFactory(true);    // boolean Collection.add(E)
                } else if (paramVars.size() == 2) { // void List.add(int index, E element)
                    if (values != null) {
                        if (paramVars.getFirst() instanceof INumberValue index && index.getInformation() && index.getValue() >= 0
                                && index.getValue() <= values.size()) {
                            values.add((int) index.getValue(), paramVars.getLast());
                        } else {
                            setValues(null); // no information
                        }
                    }
                    return new VoidValue();
                } else {
                    throw new UnsupportedOperationException("add with " + paramVars.size() + " parameters is not supported");
                }
            }
            case "stream", "toArray", "boxed", "sorted", "distinct" -> {
                // a new array or stream with the same elements: later changes of one do not change the other
                JavaArray copy = shallowCopy();
                if (methodName.equals("sorted")) {
                    copy.callMethod("sort", List.of(), method, expectedType);
                } else if (methodName.equals("distinct")) {
                    copy.setValues(null);
                }
                return copy;
            }
            case "size" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (values != null) {
                    return Value.valueFactory(values.size());
                }
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "map", "mapToInt", "mapToDouble", "mapToObj", "filter" -> {
                // the lambda is not executed: the result has unknown elements, this collection is unchanged
                Type resultInner = methodName.equals("filter") ? innerType : new Type(Type.TypeEnum.UNKNOWN);
                return new JavaArray(resultInner);
            }
            case "max" -> {
                // ToDo
                if (innerType.getTypeEnum() == Type.TypeEnum.INT) {
                    return Value.valueFactory(new Type(Type.TypeEnum.INT));
                } else if (innerType.getTypeEnum() == Type.TypeEnum.FLOAT) {
                    return Value.valueFactory(new Type(Type.TypeEnum.FLOAT));
                } else {
                    return new VoidValue();
                }
            }
            case "indexOf", "lastIndexOf" -> {
                assert paramVars.size() == 1;
                java.lang.Integer index = knownIndexOf(paramVars.getFirst(), methodName.equals("lastIndexOf"));
                return index != null ? Value.valueFactory(index) : Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "remove" -> {
                if (paramVars == null || paramVars.isEmpty()) {    // Queue.remove(): remove head
                    return this.callMethod("poll", null, method, expectedType);
                }
                assert paramVars.size() == 1;
                // either remove(int index) or remove(Object o) -> ToDo: cannot distinguish with Integer parameter
                if (paramVars.getFirst() instanceof INumberValue number && number.getType().getTypeEnum() == Type.TypeEnum.INT
                        && kind == CollectionKind.LIST) {
                    if (values != null && number.getInformation() && number.getValue() >= 0 && number.getValue() < values.size()) {
                        return values.remove((int) number.getValue());
                    }
                    setValues(null);
                    return unknownElement();
                }
                return this.callMethod("removeFirstOccurrence", paramVars, method, expectedType);
            }
            case "get", "elementAt" -> {
                assert paramVars.size() == 1;
                if (paramVars.getFirst() instanceof VoidValue) {
                    paramVars.set(0, Value.valueFactory(new Type(Type.TypeEnum.INT)));
                }
                assert paramVars.getFirst() instanceof INumberValue : "Method " + methodName + " requires a number as parameter but "
                        + paramVars.getFirst().getType() + " was given";
                return arrayAccess((INumberValue) paramVars.getFirst());
            }
            case "contains" -> {
                assert paramVars.size() == 1;
                java.lang.Integer index = knownIndexOf(paramVars.getFirst(), false);
                return index != null ? Value.valueFactory(index >= 0) : Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "getLast", "peekLast" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (values != null && !values.isEmpty()) {
                    return values.getLast();
                }
                return unknownElement();
            }
            case "peek", "element" -> {
                assert paramVars == null || paramVars.isEmpty();
                java.lang.Integer head = headIndex();
                if (head != null) {
                    return values.get(head);
                }
                return unknownElement();
            }
            case "removeLast", "pollLast" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (values != null && !values.isEmpty()) {
                    return values.removeLast();
                }
                // no information
                setValues(null);
                return unknownElement();
            }
            case "pop", "poll" -> {
                assert paramVars == null || paramVars.isEmpty();
                java.lang.Integer head = headIndex();
                if (head != null) {
                    return values.remove((int) head);
                }
                // no information
                setValues(null);
                return unknownElement();
            }
            case "addLast", "offerLast" -> {
                assert paramVars.size() == 1;
                if (values != null) {
                    values.add(paramVars.getFirst());
                }
                return methodName.equals("offerLast") ? Value.valueFactory(true) : new VoidValue();
            }
            case "push" -> {        // Stack: at the end; Deque: at the head
                assert paramVars.size() == 1;
                if (values != null) {
                    if (kind == CollectionKind.DEQUE) {
                        values.addFirst(paramVars.getFirst());
                    } else {
                        values.add(paramVars.getFirst());
                    }
                }
                return kind == CollectionKind.DEQUE ? new VoidValue() : paramVars.getFirst();
            }
            case "removeFirst", "pollFirst" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (values != null && !values.isEmpty()) {
                    return values.removeFirst();
                }
                // no information
                setValues(null);
                return unknownElement();
            }
            case "isEmpty" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (values != null) {
                    return Value.valueFactory(values.isEmpty());
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "fill" -> {        // void fill(int[] a, int val) or void fill(int[] a, int fromIndex, int toIndex, int val)
                assert paramVars.size() == 1 || paramVars.size() == 3;
                if (values != null) {
                    if (paramVars.size() == 1) {
                        IValue val = paramVars.getFirst();
                        for (int i = 0; i < values.size(); i++) {
                            values.set(i, val);
                        }
                    } else {
                        assert paramVars.getFirst() instanceof INumberValue;
                        assert paramVars.get(1) instanceof INumberValue;
                        INumberValue fromIndex = (INumberValue) paramVars.getFirst();
                        INumberValue toIndex = (INumberValue) paramVars.get(1);
                        if (fromIndex.getInformation() && toIndex.getInformation()) {
                            int fromIdx = (int) fromIndex.getValue();
                            int toIdx = (int) toIndex.getValue();
                            if (fromIdx >= 0 && toIdx <= values.size() && fromIdx <= toIdx) {
                                IValue val = paramVars.get(2);
                                for (int i = fromIdx; i < toIdx; i++) {
                                    values.set(i, val);
                                }
                            } else {
                                setValues(null); // no information
                            }
                        } else {
                            setValues(null); // no information
                        }
                    }
                }
                return new VoidValue();
            }
            case "sort" -> {        // void sort(Comparator) or Arrays.sort(a) or Arrays.sort(a, fromIndex, toIndex)
                if (paramVars != null && !paramVars.isEmpty() || values == null) {    // comparator or range
                    setValues(null);
                    return new VoidValue();
                }
                if (values.stream().allMatch(v -> v instanceof INumberValue n && n.getInformation())) {
                    values.sort(java.util.Comparator.comparingDouble(v -> ((INumberValue) v).getValue()));
                } else if (values.stream().allMatch(v -> v instanceof IStringValue str && str.getInformation() && str.getValue() != null)) {
                    values.sort(java.util.Comparator.comparing(v -> ((IStringValue) v).getValue()));
                } else {
                    setValues(null);
                }
                return new VoidValue();
            }
            case "copyOfRange" -> { // int[] copyOfRange(int[] original, int from, int to)
                assert paramVars.size() == 2;
                if (values != null) {
                    assert paramVars.getFirst() instanceof INumberValue;
                    assert paramVars.get(1) instanceof INumberValue;
                    INumberValue fromIndex = (INumberValue) paramVars.getFirst();
                    INumberValue toIndex = (INumberValue) paramVars.get(1);
                    if (fromIndex.getInformation() && toIndex.getInformation()) {
                        int fromIdx = (int) fromIndex.getValue();
                        int toIdx = (int) toIndex.getValue();
                        if (fromIdx >= 0 && toIdx <= values.size() && fromIdx <= toIdx) {
                            List<IValue> sublist = new ArrayList<>(values.subList(fromIdx, toIdx));
                            return new JavaArray(sublist);
                        }
                    }
                }
                return new JavaArray(innerType);
            }
            case "clear" -> {
                setValues(new ArrayList<>());     // known to be empty
                return new VoidValue();
            }
            case "getFirst", "peekFirst" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (values != null && !values.isEmpty()) {
                    return values.getFirst();
                }
                // no information
                if (innerType == null) {
                    return new VoidValue();
                }
                return arrayAccess((INumberValue) Value.valueFactory(0));
            }
            case "removeFirstOccurrence" -> {   // also remove(Object)
                assert paramVars.size() == 1;
                java.lang.Integer index = knownIndexOf(paramVars.getFirst(), false);
                if (index == null) {
                    setValues(null);
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
                if (index >= 0) {
                    values.remove((int) index);
                }
                return Value.valueFactory(index >= 0);
            }
            case "addAll" -> {
                assert paramVars.size() == 1;
                if (paramVars.getFirst() instanceof JavaArray otherArray && this.values != null && otherArray.values != null) {
                    this.values.addAll(otherArray.values);
                    return Value.valueFactory(!otherArray.values.isEmpty());
                }
                setValues(null);
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "addFirst", "offerFirst" -> {
                assert paramVars.size() == 1;
                if (values != null) {
                    values.addFirst(paramVars.getFirst());
                }
                return methodName.equals("offerFirst") ? Value.valueFactory(true) : new VoidValue();
            }
            case "iterator" -> {
                throw new JavaLanguageFeatureNotSupportedException("Iterators are not supported");
            }
            case "clone" -> {
                assert paramVars == null || paramVars.isEmpty();
                return this.copy();
            }
            case "collect", "toList" -> {
                return shallowCopy();
            }
            case "forEach" -> {
                // the lambda is not executed: it may change the elements
                setValues(null);
                return new VoidValue();
            }
            case "set" -> {
                assert paramVars.size() == 2;
                if (values != null) {
                    assert paramVars.getFirst() instanceof INumberValue;
                    INumberValue index = (INumberValue) paramVars.getFirst();
                    if (index.getInformation()) {
                        int idx = (int) index.getValue();
                        if (idx >= 0 && idx < values.size()) {
                            return values.set(idx, paramVars.getLast());
                        } else {
                            setValues(null); // no information
                        }
                    } else {
                        setValues(null); // no information
                    }
                }
                return unknownElement();    // the previous element
            }
            case "offer" -> {
                assert paramVars.size() == 1;
                if (values != null) {
                    values.add(paramVars.getFirst());
                }
                return Value.valueFactory(true);
            }
            case "containsAll" -> {
                assert paramVars.size() == 1;
                if (paramVars.getFirst() instanceof JavaArray otherArray && otherArray.values != null) {
                    boolean all = true;
                    for (IValue element : otherArray.values) {
                        java.lang.Integer index = knownIndexOf(element, false);
                        if (index == null) {
                            return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                        }
                        all &= index >= 0;
                    }
                    return Value.valueFactory(all);
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "removeAll", "retainAll" -> {
                assert paramVars.size() == 1;
                setToUnknown();
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "hasNext", "hasPrevious" -> {
                assert paramVars == null || paramVars.isEmpty();
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "next", "previous" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (innerType == null) {
                    return new VoidValue();
                }
                return Value.valueFactory(innerType);
            }
            case "equals", "hashCode", "subList", "listIterator", "spliterator", "count", "anyMatch", "allMatch", "noneMatch", "sum", "average", "min", "reduce", "getClass", "length" -> {
                return Value.valueFactory(expectedType);    // does not change this collection
            }
            default -> {
                // e.g. removeIf, replaceAll: the elements are not known afterwards
                setValues(null);
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public IValue accessField(@NotNull String fieldName, @NotNull Type expectedType) {
        switch (fieldName) {
            case "length" -> {
                if (knownLength() != null) {
                    return Value.valueFactory(knownLength());
                }
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            default -> throw new UnsupportedOperationException("Field " + fieldName + " is not supported for JavaArray");
        }
    }

    @NotNull
    @Override
    public JavaArray copy() {
        return copy(new IdentityHashMap<>());
    }

    @Override
    protected boolean canAssignFrom() {
        return true;
    }

    @Override
    protected void assignFrom(@NotNull JavaObject other, @NotNull Map<JavaObject, JavaObject> mapping) {
        JavaArray otherArray = (JavaArray) other;
        this.innerType = otherArray.innerType;
        this.kind = otherArray.kind;
        if (otherArray.values == null) {
            setValues(null);
            this.untrackedLength = otherArray.untrackedLength;
            return;
        }
        List<IValue> newValues = new ArrayList<>();
        for (int i = 0; i < otherArray.values.size(); i++) {
            IValue own = this.values != null && i < this.values.size() ? this.values.get(i) : null;
            newValues.add(JavaObject.reconcile(own, otherArray.values.get(i), mapping));
        }
        setValues(newValues);
    }

    @NotNull
    @Override
    public JavaArray copy(Map<JavaObject, JavaObject> copiedObjects) {
        if (copiedObjects.get(this) instanceof JavaArray alreadyCopied) {   // keep aliasing between variables
            return alreadyCopied;
        }
        if (values == null) {
            JavaArray copy = new JavaArray(innerType);
            copy.kind = kind;
            copy.untrackedLength = untrackedLength;
            copy.fixedLength = fixedLength;
            copiedObjects.put(this, copy);
            return copy;
        }
        List<IValue> newValues = new ArrayList<>();
        JavaArray copy = new JavaArray(innerType, newValues);
        copy.kind = kind;
        copy.fixedLength = fixedLength;
        copiedObjects.put(this, copy);
        for (IValue value : values) {
            newValues.add(value.copy(copiedObjects));
        }
        return copy;
    }

    @Override
    public void merge(@NotNull IValue other, Set<JavaObject> visited) {
        // joins of control flow call this variant: without the override the field-only merge of JavaObject was used
        if (visited.contains(this)) {
            return;
        }
        visited.add(this);
        if (!(other instanceof JavaArray otherArray)) {     // cannot merge different types
            setValues(null);
            return;
        }
        if (this.innerType == null && otherArray.innerType != null) {
            this.innerType = otherArray.innerType;
        }
        if (!(Objects.equals(this.innerType, otherArray.innerType)) || this.values == null || otherArray.values == null
                || this.values.size() != otherArray.values.size()) {
            java.lang.Integer length = Objects.equals(knownLength(), otherArray.knownLength()) ? knownLength() : null;
            boolean fixedSize = this.untrackedLength != null || otherArray.untrackedLength != null;
            setValues(null);
            if (fixedSize) {
                this.untrackedLength = length;  // arrays of the same length keep it
            }
            return;
        }
        for (int i = 0; i < this.values.size(); i++) {
            this.values.get(i).merge(otherArray.values.get(i), visited);
        }
    }

    @Override
    public void merge(@NotNull IValue other) {
        merge(other, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    @Override
    public void setToUnknown() {
        java.lang.Integer length = fixedLength ? knownLength() : null;
        setValues(null);
        untrackedLength = length;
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
        setValues(null);
    }

}
