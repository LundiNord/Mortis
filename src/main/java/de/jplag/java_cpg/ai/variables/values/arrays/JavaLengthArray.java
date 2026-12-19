package de.jplag.java_cpg.ai.variables.values.arrays;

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
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;

/**
 * Represents a Java array by its length and inner type.
 * @author ujiqk
 */
public class JavaLengthArray extends JavaObject implements IJavaArray {

    private Type innerType;
    private INumberValue length;        // array == null -> length == null

    /**
     * Creates a new JavaLengthArray with the given inner type and unknown length.
     * @param innerType The inner type of the array.
     */
    public JavaLengthArray(@NotNull Type innerType) {
        super(new Type(Type.TypeEnum.ARRAY, innerType));
        this.innerType = innerType;
        this.length = Value.getNewIntValue();
    }

    /**
     * Creates a new JavaLengthArray with the given inner type and length.
     * @param innerType The inner type of the array.
     * @param length The length of the array.
     */
    public JavaLengthArray(Type innerType, @NotNull INumberValue length) {
        super(new Type(Type.TypeEnum.ARRAY, innerType));
        this.length = (INumberValue) length.copy();
        this.innerType = Objects.requireNonNullElse(innerType, new Type(Type.TypeEnum.UNKNOWN));
    }

    /**
     * Creates a new JavaLengthArray with the inner type and length derived from the given values.
     * @param values The values to derive the inner type and length from.
     */
    public JavaLengthArray(@NotNull List<IValue> values) {
        super(new Type(Type.TypeEnum.ARRAY, values.isEmpty() ? new Type(Type.TypeEnum.UNKNOWN) : values.getFirst().getType()));
        if (values.isEmpty()) {
            this.innerType = new Type(Type.TypeEnum.UNKNOWN);
        } else {
            this.innerType = values.getFirst().getType();
        }
        this.length = (INumberValue) Value.valueFactory(values.size());
    }

    @Override
    public IValue arrayAccess(INumberValue index) {
        // if no information, return an unknown value of the inner type
        if (innerType == null || innerType.getTypeEnum() == Type.TypeEnum.UNKNOWN) {
            return new VoidValue();
        }
        return switch (innerType.getTypeEnum()) {
            case INT, LONG -> Value.valueFactory(new Type(innerType.getTypeEnum()));
            case BOOLEAN -> new BooleanValue();
            case STRING -> Value.valueFactory(new Type(Type.TypeEnum.STRING));
            case OBJECT -> new JavaObject(innerType);
            case ARRAY -> Value.valueFactory(new Type(Type.TypeEnum.ARRAY, innerType.getInnerType()));
            case LIST -> Value.valueFactory(new Type(Type.TypeEnum.LIST, innerType.getInnerType()));
            case FLOAT -> Value.valueFactory(new Type(Type.TypeEnum.FLOAT));
            case CHAR -> Value.valueFactory(new Type(Type.TypeEnum.CHAR));
            default -> throw new UnsupportedOperationException("Array of type " + innerType + " not supported");
        };
    }

    @Override
    public void arrayAssign(INumberValue index, IValue value) {
        // do nothing
    }

    @Override
    public IValue callMethod(@NotNull String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        if (length == null) {   // a null array: Java throws, the state afterwards does not matter
            length = Value.getNewIntValue();
        }
        switch (methodName) {
            case "toString" -> {
                assert paramVars == null || paramVars.isEmpty();
                return Value.getNewStringValue();
            }
            case "add", "addLast", "addFirst", "push", "offer", "offerLast", "offerFirst" -> {
                if (paramVars.size() != 1 && !(methodName.equals("add") && paramVars.size() == 2)) {
                    throw new UnsupportedOperationException(methodName + " with " + paramVars.size() + " parameters is not supported");
                }
                // add(E), add(int index, E) and all stack/queue insertions add one element
                length = (INumberValue) length.unaryOperation("++");
                return switch (methodName) {
                    case "add" -> paramVars.size() == 1 ? Value.valueFactory(true) : new VoidValue();
                    case "offer", "offerLast", "offerFirst" -> Value.valueFactory(true);
                    case "push" -> paramVars.getFirst();
                    default -> new VoidValue();
                };
            }
            case "stream", "toArray", "collect", "toList", "boxed", "sorted" -> {
                // a new array or stream with the same number of elements
                return new JavaLengthArray(innerType, (INumberValue) length.copy());
            }
            case "size", "count" -> {
                assert paramVars == null || paramVars.isEmpty();
                return this.length.copy();
            }
            case "map", "mapToInt", "mapToDouble", "mapToObj" -> {
                return new JavaLengthArray(new Type(Type.TypeEnum.UNKNOWN), (INumberValue) length.copy());
            }
            case "filter", "distinct" -> {
                return new JavaLengthArray(innerType);
            }
            case "max", "min", "getLast", "getFirst", "findFirst", "findAny", "peek", "element", "peekFirst", "peekLast", "get", "elementAt" -> {
                return arrayAccess((INumberValue) Value.valueFactory(new Type(Type.TypeEnum.INT)));
            }
            case "indexOf", "lastIndexOf" -> {
                assert paramVars.size() == 1;
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "contains", "containsAll" -> {
                assert paramVars.size() == 1;
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "removeLast", "removeFirst", "pop", "poll", "pollFirst", "pollLast" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (length.getInformation() && length.getValue() > 0) {
                    this.length = (INumberValue) this.length.unaryOperation("--");
                } else if (!(length.getInformation() && length.getValue() == 0 && methodName.startsWith("poll"))) {
                    this.length = Value.getNewIntValue();   // poll of an empty queue returns null and changes nothing
                }
                return arrayAccess((INumberValue) Value.valueFactory(new Type(Type.TypeEnum.INT)));
            }
            case "clear" -> {
                this.length = (INumberValue) Value.valueFactory(0);
                return new VoidValue();
            }
            case "isEmpty" -> {
                assert paramVars == null || paramVars.isEmpty();
                if (length.getInformation()) {
                    return Value.valueFactory(length.getValue() == 0);
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "set", "sort", "equals", "hashCode", "subList", "iterator", "listIterator", "forEach", "anyMatch", "allMatch", "noneMatch", "sum", "average", "hasNext", "next" -> {
                // the number of elements does not change
                return Value.valueFactory(expectedType);
            }
            default -> {
                // e.g. remove, removeIf, removeAll, retainAll, addAll: the number of elements is not known afterwards
                this.length = Value.getNewIntValue();
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public IValue accessField(@NotNull String fieldName, @NotNull Type expectedType) {
        switch (fieldName) {
            case "length" -> {
                return this.length == null ? Value.getNewIntValue() : this.length.copy();
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @NotNull
    @Override
    public JavaObject copy() {
        if (this.length == null) {
            return new JavaLengthArray(this.innerType);
        }
        INumberValue newLength = (INumberValue) this.length.copy();
        return new JavaLengthArray(this.innerType, newLength);
    }

    @NotNull
    @Override
    public JavaObject copy(Map<JavaObject, JavaObject> copiedObjects) {
        if (copiedObjects.get(this) instanceof JavaLengthArray alreadyCopied) {    // keep aliasing between variables
            return alreadyCopied;
        }
        JavaObject copy = copy();
        copiedObjects.put(this, copy);
        return copy;
    }

    @Override
    public void merge(@NotNull IValue other, Set<JavaObject> visited) {
        // joins of control flow call this variant: without the override the field-only merge of JavaObject was used
        merge(other);
    }

    @Override
    public void merge(@NotNull IValue other) {
        if (!(other instanceof JavaLengthArray otherArray)) {   // e.g. unknown or null
            this.length = Value.getNewIntValue();
            return;
        }
        if (this.innerType.getTypeEnum() == Type.TypeEnum.UNKNOWN) {
            this.innerType = otherArray.innerType;
        }
        if (this.length == null || otherArray.length == null) {
            this.length = Value.getNewIntValue();
        } else {
            INumberValue merged = (INumberValue) this.length.copy();    // the length object may be shared
            merged.merge(otherArray.length);
            this.length = merged;
        }
    }

    @Override
    protected boolean canAssignFrom() {
        return true;
    }

    @Override
    protected void assignFrom(@NotNull JavaObject other, @NotNull Map<JavaObject, JavaObject> mapping) {
        JavaLengthArray otherArray = (JavaLengthArray) other;
        this.innerType = otherArray.innerType;
        this.length = otherArray.length == null ? null : (INumberValue) otherArray.length.copy();
    }

    @Override
    public void setToUnknown() {
        length = Value.getNewIntValue();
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
        length = null;
    }

    @Nullable
    public Type getInnerType() {
        return innerType;
    }

}
