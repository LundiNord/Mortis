package de.jplag.java_cpg.ai.variables;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.jplag.java_cpg.ai.variables.values.IJavaObject;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;

/**
 * Stores variables in different scopes.
 * @author ujiqk
 * @version 1.0
 */
public class VariableStore {

    /**
     * The name used for the "this" object in anonymous classes.
     */
    public static final VariableName ANONYMOUS_THIS_NAME = new VariableName("$this");
    private final ArrayList<Scope> scopes = new ArrayList<>();
    private int currentScopeIndex = 0;
    private int frameStart = 1;     // lowest scope of the running method; scope 0 holds the globals
    private VariableName thisObject;
    private List<ChangeRecorder> changeRecorders = new ArrayList<>();
    /**
     * Recorders of the fields of the this object, parallel to changeRecorders.
     */
    private List<ChangeRecorder> fieldChangeRecorders = new ArrayList<>();
    /**
     * The fields of the this object changed while the last recording ran.
     */
    private Set<VariableName> lastChangedFields = new HashSet<>();

    /**
     * Copy constructor. Performs deep copy down the values.
     * @param variableStore the variable store to copy.
     */
    public VariableStore(@NotNull VariableStore variableStore) {
        this.currentScopeIndex = variableStore.currentScopeIndex;
        this.frameStart = variableStore.frameStart;
        // one map for all scopes: objects referenced by several variables stay shared in the copy
        Map<JavaObject, JavaObject> copiedObjects = new IdentityHashMap<>();
        for (Scope p : variableStore.scopes) {
            this.scopes.add(new Scope(p, copiedObjects));
        }
        thisObject = variableStore.thisObject;
        assert thisObject != null;
        this.changeRecorders = variableStore.changeRecorders; // no deep copy
        this.fieldChangeRecorders = variableStore.fieldChangeRecorders;
    }

    /**
     * Overwrites the state of this store with the state of another store (e.g. the result of the only branch that reaches a
     * join). Objects of this store are kept and updated in place, so that references to them from outside the store stay
     * valid.
     * @param other the store whose state is taken over; must not be used afterward.
     */
    public void assignFrom(@NotNull VariableStore other) {
        if (other == this) {
            return;
        }
        Map<JavaObject, JavaObject> mapping = new IdentityHashMap<>();
        int targetIndex = Math.min(this.currentScopeIndex, other.currentScopeIndex);
        while (this.currentScopeIndex > targetIndex) {
            scopes.remove(this.currentScopeIndex);
            this.currentScopeIndex--;
        }
        for (int i = 0; i <= targetIndex; i++) {
            this.scopes.get(i).assignFrom(other.scopes.get(i), mapping);
        }
    }

    /**
     * Default constructor. Initializes with one {@link Scope}.
     */
    public VariableStore() {
        scopes.add(new Scope());
    }

    /**
     * @param variable the variable to add to the current scope.
     */
    public void addVariable(@NotNull Variable variable) {
        scopes.get(currentScopeIndex).addVariable(variable);
    }

    /**
     * @param thisName the name of the {@link JavaObject} this variable store is associated with.
     */
    public void setThisName(@NotNull VariableName thisName) {
        this.thisObject = thisName;
    }

    /**
     * @return the {@link IJavaObject} this variable store is associated with, or null if not set.
     */
    @NotNull
    public IJavaObject getThisObject() {
        assert thisObject != null;
        Variable variable = getVariable(thisObject);
        if (variable == null) {     // does not exist yet -> create it
            assert thisObject == ANONYMOUS_THIS_NAME;
            Variable thisClassVar = new Variable(thisObject, new JavaObject(new Type(Type.TypeEnum.OBJECT)));
            for (ChangeRecorder recorder : changeRecorders) {
                thisClassVar.addChangeRecorder(recorder);
            }
            scopes.getFirst().addVariable(thisClassVar);
            variable = getVariable(thisObject);
            assert variable != null;
        }
        // bookkeeping: reading the this object is no change; its fields record their changes themselves
        IValue value = variable.peekValue();
        assert value instanceof IJavaObject;
        return (JavaObject) value;
    }

    /**
     * @param name the name of the variable to retrieve.
     * @return the variable with the given name or null if it does not exist.
     */
    @Nullable
    public Variable getVariable(@NotNull VariableName name) {
        // only the scopes of the running method and the global scope are visible (lexical scoping)
        for (int i = currentScopeIndex; i >= Math.min(frameStart, currentScopeIndex); i--) {
            Variable variable = scopes.get(i).getVariable(name);
            if (variable != null) {
                return variable;
            }
        }
        return frameStart > 0 && currentScopeIndex > 0 ? scopes.getFirst().getVariable(name) : null;
    }

    /**
     * Starts the scope of a called method or constructor: the variables of the calling methods are not visible until
     * {@link #exitFrame(int)}.
     * @return the previous frame start, to pass to {@link #exitFrame(int)}.
     */
    public int enterFrame() {
        newScope();
        int previousFrameStart = frameStart;
        frameStart = currentScopeIndex;
        return previousFrameStart;
    }

    /**
     * Ends the scope of a called method or constructor started with {@link #enterFrame()}.
     * @param previousFrameStart the value {@link #enterFrame()} returned.
     */
    public void exitFrame(int previousFrameStart) {
        removeScope();
        frameStart = previousFrameStart;
    }

    /**
     * @param name the name of the variable to retrieve.
     * @return the variable with the given name or null if it does not exist.
     */
    @Nullable
    public Variable getVariable(String name) {
        return getVariable(new VariableName(name));
    }

    /**
     * @return the index of the current scope, to pass to {@link #snapshotAt(int, int)}.
     */
    public int getCurrentScopeIndex() {
        return currentScopeIndex;
    }

    /**
     * @return the lowest scope of the running method, to pass to {@link #snapshotAt(int, int)}.
     */
    public int getFrameStart() {
        return frameStart;
    }

    /**
     * @param scopeIndex the deepest scope to keep.
     * @param frameStart the frame start of the copy.
     * @return a copy of this store without the scopes deeper than the given one (of blocks and called methods).
     */
    @NotNull
    public VariableStore snapshotAt(int scopeIndex, int frameStart) {
        VariableStore snapshot = new VariableStore(this);
        while (snapshot.currentScopeIndex > scopeIndex) {
            snapshot.removeScope();
        }
        snapshot.frameStart = frameStart;
        return snapshot;
    }

    /**
     * Creates a new scope on top of the current one.
     */
    public void newScope() {
        scopes.add(new Scope());
        currentScopeIndex++;
    }

    /**
     * Removes the current scope.
     */
    public void removeScope() {
        if (currentScopeIndex > 0) {
            scopes.remove(currentScopeIndex);
            currentScopeIndex--;
        }
        assert currentScopeIndex >= 0;
    }

    /**
     * Merges the information from another variable store into this one. Used for merging variable states after control-flow
     * joins. Merges scopes up to the minimum scope depth of both stores.
     * @param other the other variable store to merge.
     */
    public void merge(@NotNull VariableStore other) {
        // In complex control-flow, the scope depth can differ.
        int targetIndex = Math.min(this.currentScopeIndex, other.currentScopeIndex);
        if (this.currentScopeIndex > targetIndex) {
            // remove scopes from the end until we match the target index
            for (int i = this.currentScopeIndex; i > targetIndex; i--) {
                // scopes are always appended at the end; safe to remove by index
                scopes.remove(i);
            }
            this.currentScopeIndex = targetIndex;
        }
        for (int i = 0; i <= targetIndex; i++) {
            Scope thisScope = this.scopes.get(i);
            Scope otherScope = other.scopes.get(i);
            thisScope.merge(otherScope);
        }
    }

    /**
     * Sets all variables in all scopes to completely unknown.
     */
    public void setEverythingUnknown() {
        for (Scope scope : scopes) {
            scope.setEverythingUnknown();
        }
    }

    /**
     * Starts recording changes to variables in all scopes.
     */
    public void recordChanges() {
        ChangeRecorder changeRecorder = new ChangeRecorder();
        for (Scope scope : scopes) {
            scope.addChangeRecorder(changeRecorder);
        }
        this.changeRecorders.add(changeRecorder);
        // the fields of the this object: changes are recorded per field, not as a change of the whole object
        ChangeRecorder fieldRecorder = new ChangeRecorder();
        JavaObject thisObj = thisObjectOrNull();
        if (thisObj != null) {
            thisObj.addFieldChangeRecorder(fieldRecorder);
        }
        this.fieldChangeRecorders.add(fieldRecorder);
    }

    @Nullable
    private JavaObject thisObjectOrNull() {
        Variable variable = thisObject == null ? null : getVariable(thisObject);
        return variable != null && variable.peekValue() instanceof JavaObject javaObject ? javaObject : null;
    }

    /**
     * @return the fields of the this object that changed while the last recording ran (see
     * {@link #stopRecordingChanges()}).
     */
    @NotNull
    public Set<VariableName> getLastChangedFields() {
        return lastChangedFields;
    }

    /**
     * Forgets the values of fields of the this object.
     * @param fieldNames the fields.
     */
    public void setFieldsOfThisUnknown(@NotNull Set<VariableName> fieldNames) {
        JavaObject thisObj = thisObjectOrNull();
        if (thisObj == null) {
            return;
        }
        for (VariableName fieldName : fieldNames) {
            Variable field = thisObj.getFieldVariable(fieldName);
            if (field != null) {
                field.setToUnknown();
            }
        }
    }

    /**
     * Stops recording changes to variables in all scopes and returns the set of changed variables. Method assumes that
     * recordChanges() was called before.
     * @return the set of changed variables.
     */
    @NotNull
    public Set<Variable> stopRecordingChanges() {
        this.changeRecorders.removeLast();
        ChangeRecorder fieldRecorder = this.fieldChangeRecorders.removeLast();
        JavaObject thisObj = thisObjectOrNull();
        if (thisObj != null) {
            thisObj.removeFieldChangeRecorder(fieldRecorder);
        }
        lastChangedFields = new HashSet<>();
        fieldRecorder.getChangedVariables().forEach(variable -> lastChangedFields.add(variable.getName()));
        List<ChangeRecorder> recorders = new ArrayList<>();
        for (Scope scope : scopes) {
            recorders.add(scope.removeLastChangeRecorder());
        }
        ChangeRecorder first = recorders.stream().filter(Objects::nonNull).findFirst().orElse(null);
        assert recorders.stream().allMatch(r -> (r == first) || (r == null));
        if (first == null) {
            return new HashSet<>();
        }
        // the this object itself never changes: changes of its state are changes of its fields, recorded per field
        Set<Variable> changed = new HashSet<>(first.getChangedVariables());
        changed.removeIf(variable -> thisObject != null && variable.getName().equals(thisObject));
        return changed;
    }

}
