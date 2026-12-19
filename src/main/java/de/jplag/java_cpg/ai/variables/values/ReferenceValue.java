package de.jplag.java_cpg.ai.variables.values;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.Variable;

/**
 * A reference to objects on the abstract heap: the set of the objects it may point to. Two variables with the same
 * target are aliases, the objects themselves are stored once in the state of the analysis. Instances are immutable
 * except for {@link #merge} and the methods that reset the value, which are only used on copies.
 */
public final class ReferenceValue extends Value implements IJavaObject {

    private SortedSet<Integer> targets;
    private boolean mayBeNull;
    /**
     * Whether the reference may point to an object that is not among the targets: one that code outside of the analysis
     * created or got hold of.
     */
    private boolean mayBeUnknownObject;
    /**
     * Whether the value may be an immutable value (a string or a boxed number) instead of an object on the heap.
     */
    private boolean mayBePlainValue;

    private ReferenceValue(@NotNull SortedSet<Integer> targets, boolean mayBeNull, boolean mayBeUnknownObject, boolean mayBePlainValue) {
        super(new Type(Type.TypeEnum.OBJECT));
        this.targets = targets;
        this.mayBeNull = mayBeNull;
        this.mayBeUnknownObject = mayBeUnknownObject;
        this.mayBePlainValue = mayBePlainValue;
    }

    /**
     * @return the null reference.
     */
    @NotNull
    public static ReferenceValue nullReference() {
        return new ReferenceValue(new TreeSet<>(), true, false, false);
    }

    /**
     * @return a reference without any target; the neutral element of {@link #union}.
     */
    @NotNull
    public static ReferenceValue none() {
        return new ReferenceValue(new TreeSet<>(), false, false, false);
    }

    /**
     * @return a reference to one object.
     */
    @NotNull
    public static ReferenceValue to(int target) {
        return new ReferenceValue(new TreeSet<>(Set.of(target)), false, false, false);
    }

    /**
     * @return a reference to one of several objects.
     */
    @NotNull
    public static ReferenceValue toAny(@NotNull Collection<Integer> targets) {
        return new ReferenceValue(new TreeSet<>(targets), false, false, false);
    }

    /**
     * @return a value about which nothing is known: null, any object or any value.
     */
    @NotNull
    public static ReferenceValue anything() {
        return new ReferenceValue(new TreeSet<>(), true, true, true);
    }

    /**
     * @return a string or boxed value, or null.
     */
    @NotNull
    public static ReferenceValue plainValueOrNull() {
        return new ReferenceValue(new TreeSet<>(), true, false, true);
    }

    /**
     * @return the reference that may point to everything this or the other reference points to.
     */
    @NotNull
    public ReferenceValue union(@NotNull ReferenceValue other) {
        if (this == other || covers(other)) {
            return this;
        }
        SortedSet<Integer> all = new TreeSet<>(targets);
        all.addAll(other.targets);
        return new ReferenceValue(all, mayBeNull || other.mayBeNull, mayBeUnknownObject || other.mayBeUnknownObject,
                mayBePlainValue || other.mayBePlainValue);
    }

    private boolean covers(@NotNull ReferenceValue other) {
        return targets.containsAll(other.targets) && (mayBeNull || !other.mayBeNull) && (mayBeUnknownObject || !other.mayBeUnknownObject)
                && (mayBePlainValue || !other.mayBePlainValue);
    }

    @NotNull
    public ReferenceValue orNull() {
        return mayBeNull ? this : new ReferenceValue(targets, true, mayBeUnknownObject, mayBePlainValue);
    }

    @NotNull
    public ReferenceValue orPlainValue() {
        return mayBePlainValue ? this : new ReferenceValue(targets, mayBeNull, mayBeUnknownObject, true);
    }

    @NotNull
    public ReferenceValue orUnknownObject() {
        return mayBeUnknownObject ? this : new ReferenceValue(targets, mayBeNull, true, mayBePlainValue);
    }

    @NotNull
    public ReferenceValue notNull() {
        return mayBeNull ? new ReferenceValue(targets, false, mayBeUnknownObject, mayBePlainValue) : this;
    }

    @NotNull
    public ReferenceValue notPlainValue() {
        return mayBePlainValue ? new ReferenceValue(targets, mayBeNull, mayBeUnknownObject, false) : this;
    }

    /**
     * @return this reference with other targets.
     */
    @NotNull
    public ReferenceValue withTargets(@NotNull Collection<Integer> newTargets) {
        return new ReferenceValue(new TreeSet<>(newTargets), mayBeNull, mayBeUnknownObject, mayBePlainValue);
    }

    @NotNull
    public SortedSet<Integer> getTargets() {
        return targets;
    }

    public boolean mayBeNull() {
        return mayBeNull;
    }

    public boolean mayBeUnknownObject() {
        return mayBeUnknownObject;
    }

    public boolean mayBePlainValue() {
        return mayBePlainValue;
    }

    /**
     * @return whether the reference can have no value at all (see {@link #none}).
     */
    public boolean isNone() {
        return targets.isEmpty() && !mayBeNull && !mayBeUnknownObject && !mayBePlainValue;
    }

    /**
     * @return whether the reference is certainly null.
     */
    @Override
    public boolean isNull() {
        return mayBeNull && targets.isEmpty() && !mayBeUnknownObject && !mayBePlainValue;
    }

    /**
     * @return the only object the reference can point to (it may still be null), null if there are several or it is
     * unknown.
     */
    @Nullable
    public Integer singleTarget() {
        return targets.size() == 1 && !mayBeUnknownObject && !mayBePlainValue ? targets.first() : null;
    }

    /**
     * @return whether both references have the same possible values.
     */
    public boolean sameAs(@NotNull ReferenceValue other) {
        return targets.equals(other.targets) && mayBeNull == other.mayBeNull && mayBeUnknownObject == other.mayBeUnknownObject
                && mayBePlainValue == other.mayBePlainValue;
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        return switch (operator) {
            case "==", "!=" -> {
                // which objects are the same is decided where the heap is known
                java.lang.Boolean thisNull = Value.nullness(this);
                java.lang.Boolean otherNull = Value.nullness(other);
                if (thisNull == null || otherNull == null || !thisNull && !otherNull) {
                    yield new BooleanValue();
                }
                yield new BooleanValue(operator.equals("==") == thisNull.equals(otherNull));
            }
            case "<", "<=", ">", ">=", "&&", "||", "instanceof" -> new BooleanValue();
            case "+" -> other instanceof de.jplag.java_cpg.ai.variables.values.string.IStringValue
                    ? Value.valueFactory(new Type(Type.TypeEnum.STRING))
                    : new VoidValue();
            default -> new VoidValue();
        };
    }

    @NotNull
    @Override
    public ReferenceValue copy() {
        return new ReferenceValue(targets, mayBeNull, mayBeUnknownObject, mayBePlainValue);
    }

    @Override
    public void merge(@NotNull IValue other) {
        ReferenceValue joined = other instanceof ReferenceValue reference ? union(reference) : orPlainValue().orNull();
        this.targets = joined.targets;
        this.mayBeNull = joined.mayBeNull;
        this.mayBeUnknownObject = joined.mayBeUnknownObject;
        this.mayBePlainValue = joined.mayBePlainValue;
    }

    @Override
    public void setToUnknown() {
        mayBeNull = true;
        mayBeUnknownObject = true;
        mayBePlainValue = true;
    }

    @Override
    public void setInitialValue() {
        targets = new TreeSet<>();
        mayBeNull = true;
        mayBeUnknownObject = false;
        mayBePlainValue = false;
    }

    @Override
    public IValue callMethod(@NotNull String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        return Value.valueFactory(expectedType);    // the interpreter resolves calls on the heap
    }

    @Override
    public IValue accessField(@NotNull String fieldName, @NotNull Type expectedType) {
        return Value.valueFactory(expectedType);
    }

    @Override
    public void changeField(@NotNull String fieldName, IValue value) {
        throw new UnsupportedOperationException("The fields of an object are stored on the heap");
    }

    @Override
    public void setField(@NotNull Variable field) {
        throw new UnsupportedOperationException("The fields of an object are stored on the heap");
    }

    @Override
    public String toString() {
        return targets + (mayBeNull ? "|null" : "") + (mayBeUnknownObject ? "|unknown" : "") + (mayBePlainValue ? "|value" : "");
    }

}
