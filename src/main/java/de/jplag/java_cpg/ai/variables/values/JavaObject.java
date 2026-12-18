package de.jplag.java_cpg.ai.variables.values;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.AbstractInterpretation;
import de.jplag.java_cpg.ai.variables.ChangeRecorder;
import de.jplag.java_cpg.ai.variables.Scope;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.Variable;
import de.jplag.java_cpg.ai.variables.VariableName;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * A Java object instance in the abstract interpretation. All big data types are also objects (arrays, collections,
 * maps, etc.).
 * @author ujiqk
 * @version 1.0
 */
public class JavaObject extends Value implements IJavaObject {

    // ToDo: save type of the object (class name)
    @Nullable
    private Scope fields;       // fields == null => object null
    @Nullable
    private AbstractInterpretation abstractInterpretation;  // the abstract interpretation engine for this object

    private JavaObject(@Nullable Scope fields, @Nullable AbstractInterpretation abstractInterpretation, @NotNull Type type) {
        super(new Type(Type.TypeEnum.OBJECT));
        this.fields = fields;
        this.abstractInterpretation = abstractInterpretation;
    }

    /**
     * Constructor for a Java object with an abstract interpretation engine and no info.
     * @param abstractInterpretation the abstract interpretation engine where methods will be executed.
     * @param type the type of the object; used for type checking.
     */
    public JavaObject(@NotNull AbstractInterpretation abstractInterpretation, @NotNull Type type) {
        super(new Type(Type.TypeEnum.OBJECT));
        this.fields = new Scope();
        this.abstractInterpretation = abstractInterpretation;
        abstractInterpretation.setRelatedObject(this);
    }

    /**
     * Internal constructor for special classes like arrays.
     * @param type the type of the object.
     */
    public JavaObject(@NotNull Type type) {
        super(type);
        this.fields = new Scope();
    }

    /**
     * @param methodName the name of the method to call.
     * @param paramVars the parameters to pass to the method.
     * @param method the cpg method declaration of the method to call.
     * @param expectedType the expected return type of the method; used for type checking and to determine the return type
     * of this method.
     * @return null if the method is not known.
     */
    public IValue callMethod(@NotNull String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        if (abstractInterpretation == null || abstractInterpretation.isMethodAnalysisMode()) {
            return Value.valueFactory(expectedType);
        }
        return abstractInterpretation.runMethod(methodName, paramVars, method, expectedType);
    }

    /**
     * @param fieldName the name of the field to access.
     * @param expectedType the expected type of the field; used for type checking and to determine the return type of this
     * method.
     * @return the value of the field or VoidValue if the field does not exist.
     */
    public IValue accessField(@NotNull String fieldName, @NotNull Type expectedType) {
        if (fields == null) {
            return Value.valueFactory(expectedType);
        }
        Variable result = fields.getVariable(new VariableName(fieldName));
        if (result == null) {
            return Value.valueFactory(expectedType);
        }
        return result.getValue();
    }

    /**
     * Changes the value of an existing field variable in this object. If the field does not exist, it will be created.
     * @param fieldName the name of the field to change.
     * @param value the new value of the field.
     */
    public void changeField(@NotNull String fieldName, IValue value) {
        if (fields == null) {
            // reset information
            fields = new Scope();
            return;
        }
        Variable variable = fields.getVariable(new VariableName(fieldName));
        if (variable == null) {
            fields.addVariable(new Variable(fieldName, value));
            return;
        }
        variable.setValue(value);
    }

    /**
     * Starts recording changes of the fields of this object (not of objects they refer to).
     * @param changeRecorder the recorder to notify.
     */
    public void addFieldChangeRecorder(@NotNull ChangeRecorder changeRecorder) {
        if (fields != null) {
            fields.addChangeRecorder(changeRecorder);
        }
    }

    /**
     * Stops recording changes of the fields of this object.
     * @param changeRecorder the recorder.
     */
    public void removeFieldChangeRecorder(@NotNull ChangeRecorder changeRecorder) {
        if (fields != null) {
            fields.removeChangeRecorder(changeRecorder);
        }
    }

    /**
     * @param name a field name.
     * @return the variable of the field, null if there is none.
     */
    @Nullable
    public Variable getFieldVariable(@NotNull VariableName name) {
        return fields == null ? null : fields.getVariable(name);
    }

    /**
     * @param field Sets a new field variable in this object.
     */
    public void setField(@NotNull Variable field) {
        assert this.fields != null;
        this.fields.addVariable(field);
    }

    /**
     * Sets the abstract interpretation engine for this object. If you call methods on this object, this engine will be used
     * for execution.
     * @param abstractInterpretation the abstract interpretation engine or null.
     */
    public void setAbstractInterpretation(@Nullable AbstractInterpretation abstractInterpretation) {
        this.abstractInterpretation = abstractInterpretation;
        if (abstractInterpretation != null) {
            abstractInterpretation.setRelatedObject(this);
        }
    }

    @Override
    public boolean hasAbstractInterpretation() {
        return this.abstractInterpretation != null;
    }

    @Override
    public boolean isNull() {
        return fields == null;
    }

    @Override
    public IValue binaryOperation(@NotNull String operator, @NotNull IValue other) {
        switch (operator) {
            case "==", "!=" -> {
                java.lang.Boolean thisNull = Value.nullness(this);
                java.lang.Boolean otherNull = Value.nullness(other);
                java.lang.Boolean equal = null;
                if (this.equals(other) || (java.lang.Boolean.TRUE.equals(thisNull) && java.lang.Boolean.TRUE.equals(otherNull))) {
                    equal = true;
                } else if (thisNull != null && otherNull != null && !thisNull.equals(otherNull)) {
                    equal = false;  // null and an object
                }
                if (equal == null) {
                    return new BooleanValue();
                }
                return new BooleanValue(operator.equals("==") == equal);
            }
            case "+" -> {
                if (other instanceof IStringValue stringValue) {
                    // case: JavaObject with toString method
                    IValue toStringResult = this.callMethod("toString", List.of(), null, new Type(Type.TypeEnum.STRING));
                    if (toStringResult instanceof IStringValue stringFromObject && stringValue.getInformation()
                            && stringFromObject.getInformation()) {
                        return Value.getNewStringValue(stringValue.getValue() + stringFromObject.getValue());
                    }
                    return Value.getNewStringValue();
                } else {
                    throw new UnsupportedOperationException(
                            "Binary operation " + operator + " not supported between " + getType() + " and " + other.getType());
                }
            }
            case "instanceof" -> {
                return new BooleanValue();
            }
            default -> {
                return new VoidValue();
            }
        }
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return copy(new IdentityHashMap<>());
    }

    /**
     * Deep copy of this object.
     * @param copiedObjects map of already copied objects to handle cyclic references.
     * @return the copied object.
     */
    @Override
    @NotNull
    public JavaObject copy(Map<JavaObject, JavaObject> copiedObjects) {
        if (fields == null) {
            return new JavaObject(null, this.abstractInterpretation, this.getType());
        }
        if (copiedObjects.containsKey(this)) {
            return copiedObjects.get(this);
        }
        JavaObject newObject = new JavaObject(new Scope(), this.abstractInterpretation, this.getType());
        copiedObjects.put(this, newObject);
        newObject.fields = new Scope(this.fields, copiedObjects);
        return newObject;
    }

    /**
     * Returns the value that should replace {@code own} when the state of another store is taken over: objects of the other
     * store are mapped to the objects of this store and updated in place, so that their identity is kept.
     * @param own the current value; may be null.
     * @param other the value to take over.
     * @param mapping objects of the other store mapped to the corresponding objects of this store.
     * @return the value to store.
     */
    @NotNull
    public static IValue reconcile(@Nullable IValue own, @NotNull IValue other, @NotNull Map<JavaObject, JavaObject> mapping) {
        if (!(other instanceof JavaObject otherObject)) {
            return other;
        }
        JavaObject mapped = mapping.get(otherObject);
        if (mapped != null) {
            return mapped;
        }
        if (own instanceof JavaObject ownObject && ownObject.getClass() == otherObject.getClass() && ownObject.canAssignFrom()
                && !mapping.containsValue(ownObject)) {
            mapping.put(otherObject, ownObject);
            ownObject.assignFrom(otherObject, mapping);
            return ownObject;
        }
        mapping.put(otherObject, otherObject);
        return otherObject;
    }

    /**
     * @return whether {@link #assignFrom(JavaObject, Map)} can take over the complete state of another object of the same
     * class. Subclasses with own state must override both methods.
     */
    protected boolean canAssignFrom() {
        return getClass() == JavaObject.class;
    }

    /**
     * Takes over the state of another object of the same class in place.
     * @param other the object whose state is taken over.
     * @param mapping objects of the other store mapped to the corresponding objects of this store.
     */
    protected void assignFrom(@NotNull JavaObject other, @NotNull Map<JavaObject, JavaObject> mapping) {
        if (other.fields == null) {
            this.fields = null;
        } else if (this.fields == null) {
            this.fields = other.fields;
        } else {
            this.fields.assignFrom(other.fields, mapping);
        }
    }

    @Override
    public void merge(@NotNull IValue other) {
        merge(other, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    @Override
    public void merge(@NotNull IValue other, Set<JavaObject> visited) {
        if (!(other instanceof JavaObject otherObj)) {
            setToUnknown();
            return;
        }
        if (fields == null && otherObj.fields == null) {
            return;
        }
        if (fields == null || otherObj.fields == null) {
            fields = new Scope();
            return;
        }
        // Cycle detection
        if (visited.contains(this)) {
            return;
        }
        visited.add(this);
        this.fields.merge(otherObj.fields, visited);
    }

    @Override
    public void setToUnknown() {
        setToUnknown(Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    @Override
    public void setToUnknown(Set<IJavaObject> visited) {
        if (visited.contains(this)) {
            return;
        }
        visited.add(this);
        if (fields != null) {
            fields.setEverythingUnknown(visited);
        } else {
            fields = new Scope();
        }
    }

    @Override
    public void setInitialValue() {
        setInitialValue(Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    @Override
    public void setInitialValue(Set<IJavaObject> visited) {
        if (visited.contains(this)) {
            return;
        }
        visited.add(this);
        if (fields != null) {
            fields.setEverythingInitialValue(visited);
        }
        fields = null;
    }

}
