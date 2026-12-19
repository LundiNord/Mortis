package de.jplag.java_cpg.ai;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.expressions.Lambda;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IJavaObject;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.arrays.JavaArray;

/**
 * An object on the abstract heap: an instance of an analyzed class, the static fields of a class, a lambda, an array or
 * an object of a library class.
 */
final class HeapObject {

    /**
     * Whether the static initializer of a class ran. Only used for the objects that hold static fields.
     */
    enum Initialization {
        MAYBE,
        DONE
    }

    /**
     * Start of the hidden fields that tell a loop over the collection whether its body changed the collection.
     */
    static final String WATCHED = "$watched:";

    /**
     * The exact class of the object, null for arrays, lambdas and library objects.
     */
    @Nullable
    final Record record;
    /**
     * The name of the class for library objects and arrays.
     */
    @NotNull
    final String typeName;
    @Nullable
    final Lambda lambda;
    /**
     * The fields by class and name: a subclass can hide a field of its superclass. A missing field has an unknown value.
     */
    final Map<String, IValue> fields;
    /**
     * The state of arrays and modelled library objects.
     */
    @Nullable
    IJavaObject model;
    /**
     * All objects an array or library object was ever given: what it returns when its elements are not known.
     */
    @NotNull
    ReferenceValue contents;
    /**
     * Whether code outside of the analysis may hold a reference to the object.
     */
    boolean escaped;
    /**
     * Whether code outside of the analysis may change the elements at any time.
     */
    boolean unstable;
    @Nullable
    Initialization initialization;
    /**
     * The source code of the class body of an enum constant, which the CPG does not translate.
     */
    @Nullable
    String untranslatedBody;

    private HeapObject(@Nullable Record record, @NotNull String typeName, @Nullable Lambda lambda, @NotNull Map<String, IValue> fields,
            @Nullable IJavaObject model, @NotNull ReferenceValue contents) {
        this.record = record;
        this.typeName = typeName;
        this.lambda = lambda;
        this.fields = fields;
        this.model = model;
        this.contents = contents;
    }

    @NotNull
    static HeapObject instanceOf(@NotNull Record record) {
        return new HeapObject(record, record.getName().toString(), null, new HashMap<>(), null, ReferenceValue.none());
    }

    @NotNull
    static HeapObject ofLambda(@NotNull Lambda lambda) {
        return new HeapObject(null, "lambda", lambda, new HashMap<>(), null, ReferenceValue.none());
    }

    @NotNull
    static HeapObject ofLibrary(@NotNull String typeName, @Nullable IJavaObject model, @NotNull ReferenceValue contents) {
        return new HeapObject(null, typeName, null, new HashMap<>(), model, contents);
    }

    /**
     * @return a copy of this array with another type.
     */
    @NotNull
    HeapObject withTypeName(@NotNull String name) {
        HeapObject copy = new HeapObject(record, name, lambda, new HashMap<>(fields), model == null ? null : (IJavaObject) model.copy(), contents);
        copy.escaped = escaped;
        copy.unstable = unstable;
        return copy;
    }

    /**
     * Starts to watch a collection for changes.
     */
    void watch(@NotNull String key) {
        fields.put(key, new BooleanValue(false));
    }

    /**
     * Remembers that the elements of the collection were added or removed.
     */
    void markChanged() {
        fields.replaceAll((key, value) -> key.startsWith(WATCHED) ? new BooleanValue(true) : value);
    }

    boolean isLibraryObject() {
        return record == null && lambda == null;
    }

    @NotNull
    HeapObject copy() {
        HeapObject copy = new HeapObject(record, typeName, lambda, new HashMap<>(fields), model == null ? null : (IJavaObject) model.copy(),
                contents);
        copy.escaped = escaped;
        copy.unstable = unstable;
        copy.initialization = initialization;
        copy.untranslatedBody = untranslatedBody;
        return copy;
    }

    /**
     * Joins another state of the same object into this one.
     * @param other the other state.
     * @param joinValues the join of two values.
     * @return whether this object changed.
     */
    boolean merge(@NotNull HeapObject other, @NotNull BinaryOperator<IValue> joinValues) {
        boolean changed = false;
        // A missing static field: the class is not initialized on that path. But if a single method is analyzed (only then the
        // static fields are escaped), and for all other objects, a missing field has an unknown value
        boolean missingIsUnknown = initialization == null || escaped || other.escaped;
        for (Map.Entry<String, IValue> field : other.fields.entrySet()) {
            IValue own = fields.get(field.getKey());
            if (own != null) {
                IValue joined = joinValues.apply(own, field.getValue());
                if (!ValueJoin.isSame(own, joined)) {
                    fields.put(field.getKey(), joined);
                    changed = true;
                }
            } else {
                fields.put(field.getKey(), missingIsUnknown ? ValueJoin.join(field.getValue(), ReferenceValue.anything()) : field.getValue());
                changed = true;
            }
        }
        if (missingIsUnknown) {
            for (Map.Entry<String, IValue> field : fields.entrySet()) {
                if (!other.fields.containsKey(field.getKey())) {
                    IValue joined = ValueJoin.join(field.getValue(), ReferenceValue.anything());
                    changed |= !ValueJoin.isSame(joined, field.getValue());
                    field.setValue(joined);
                }
            }
        }
        ReferenceValue joinedContents = contents.union(other.contents);
        if (!joinedContents.sameAs(contents)) {
            contents = joinedContents;
            changed = true;
        }
        changed |= mergeModel(other, joinValues);
        if (other.escaped && !escaped || other.unstable && !unstable) {
            escaped |= other.escaped;
            unstable |= other.unstable;
            changed = true;
        }
        if (initialization == Initialization.DONE && other.initialization == Initialization.MAYBE) {
            initialization = Initialization.MAYBE;
            changed = true;
        }
        return changed;
    }

    private boolean mergeModel(@NotNull HeapObject other, @NotNull BinaryOperator<IValue> joinValues) {
        if (model == null) {
            return false;
        }
        if (other.model == null || other.model.getClass() != model.getClass()) {
            model = null;
            return true;
        }
        if (model instanceof JavaArray own) {
            JavaArray joined = own.join((JavaArray) other.model, joinValues);
            boolean changed = own.getElements() == null ? !sameLength(own, joined) : joined.getElements() == null || !sameElements(own, joined);
            model = joined;
            return changed;
        }
        if (model instanceof de.jplag.java_cpg.ai.variables.values.arrays.JavaLengthArray own) {
            IValue before = lengthOf(own);
            IValue joined = joinValues.apply(before, lengthOf(other.model));
            if (ValueJoin.isSame(before, joined)) {
                return false;
            }
            own.setToUnknown();
            if (joined instanceof de.jplag.java_cpg.ai.variables.values.numbers.INumberValue length) {
                model = new de.jplag.java_cpg.ai.variables.values.arrays.JavaLengthArray(own.getInnerType(), length);
            }
            return true;
        }
        return false;   // the other models have no state
    }

    private static boolean sameElements(@NotNull JavaArray a, @NotNull JavaArray b) {
        var elementsOfA = a.getElements();
        var elementsOfB = b.getElements();
        for (int i = 0; i < elementsOfA.size(); i++) {
            if (!ValueJoin.isSame(elementsOfA.get(i), elementsOfB.get(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean sameLength(@NotNull JavaArray a, @NotNull JavaArray b) {
        return ValueJoin.isSame(lengthOf(a), lengthOf(b));
    }

    @NotNull
    private static IValue lengthOf(@NotNull IJavaObject array) {
        return array.accessField("length", new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.INT));
    }

    /**
     * Replaces every reference in the object.
     */
    void replaceReferences(@NotNull UnaryOperator<IValue> replacement) {
        fields.replaceAll((_, value) -> replacement.apply(value));
        contents = (ReferenceValue) replacement.apply(contents);
        if (model instanceof JavaArray array) {
            array.replaceElements(replacement);
        }
    }

    /**
     * @return the objects this object refers to directly.
     */
    @NotNull
    Set<Integer> references() {
        Set<Integer> references = new HashSet<>(contents.getTargets());
        for (IValue value : fields.values()) {
            if (value instanceof ReferenceValue reference) {
                references.addAll(reference.getTargets());
            }
        }
        if (model instanceof JavaArray array && array.getElements() != null) {
            for (IValue value : array.getElements()) {
                if (value instanceof ReferenceValue reference) {
                    references.addAll(reference.getTargets());
                }
            }
        }
        return references;
    }

}
