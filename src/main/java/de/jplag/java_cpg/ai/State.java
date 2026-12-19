package de.jplag.java_cpg.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BinaryOperator;
import java.util.function.UnaryOperator;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;

/**
 * The state of the analyzed program at one point: the heap, the local variables of all active methods and the values of
 * the expressions that are being evaluated. Every path has its own state, so whatever a path changes is joined, dropped
 * or restored as a whole.
 * <p>
 * Objects are named by the place that creates them. The newest object of a place has its own name, all older ones share
 * a second name, the summary: writes to it can only add values (recency abstraction).
 */
final class State {

    /**
     * The variables of one active method.
     */
    static final class Frame {
        final Map<String, IValue> locals;
        @NotNull
        IValue thisReference;
        /**
         * The class that contains the code, null for code outside of a class.
         */
        @Nullable
        final Record context;

        Frame(@Nullable Record context, @NotNull IValue thisReference) {
            this(context, thisReference, new HashMap<>());
        }

        private Frame(@Nullable Record context, @NotNull IValue thisReference, @NotNull Map<String, IValue> locals) {
            this.context = context;
            this.thisReference = thisReference;
            this.locals = locals;
        }

        @NotNull
        private Frame copy() {
            return new Frame(context, thisReference, new HashMap<>(locals));
        }
    }

    private final Map<Integer, HeapObject> heap;
    private final List<Frame> frames;
    private final List<IValue> operands;
    /**
     * The objects and frames that only this state uses; others are copied before they are changed.
     */
    private Set<Object> owned = Collections.newSetFromMap(new IdentityHashMap<>());
    /**
     * The value that a path leaves behind: a returned value, the value of a branch of an expression, a thrown object.
     */
    @Nullable
    IValue result;

    State() {
        this(new HashMap<>(), new ArrayList<>(), new ArrayList<>());
    }

    private State(@NotNull Map<Integer, HeapObject> heap, @NotNull List<Frame> frames, @NotNull List<IValue> operands) {
        this.heap = heap;
        this.frames = frames;
        this.operands = operands;
    }

    @NotNull
    State copy() {
        State copy = new State(new HashMap<>(heap), new ArrayList<>(frames), new ArrayList<>(operands));
        copy.result = result;
        owned = Collections.newSetFromMap(new IdentityHashMap<>());     // now shared
        return copy;
    }

    // ------------------ Frames and operands ------------------//

    void pushFrame(@NotNull Frame frame) {
        frames.add(frame);
        owned.add(frame);
    }

    void popFrame() {
        frames.removeLast();
    }

    int frameCount() {
        return frames.size();
    }

    @NotNull
    Frame frame() {
        return frames.getLast();
    }

    @Nullable
    IValue getLocal(@NotNull String name) {
        return frames.getLast().locals.get(name);
    }

    void setLocal(@NotNull String name, @NotNull IValue value) {
        ownedFrame(frames.size() - 1).locals.put(name, value);
    }

    /**
     * Removes the local variables that are not in the given set: the variables of a block that ends.
     */
    void retainLocals(@NotNull Set<String> names) {
        if (!names.containsAll(frames.getLast().locals.keySet())) {
            ownedFrame(frames.size() - 1).locals.keySet().retainAll(names);
        }
    }

    @NotNull
    private Frame ownedFrame(int index) {
        Frame frame = frames.get(index);
        if (!owned.contains(frame)) {
            frame = frame.copy();
            frames.set(index, frame);
            owned.add(frame);
        }
        return frame;
    }

    void push(@NotNull IValue value) {
        operands.add(value);
    }

    @NotNull
    IValue pop() {
        return operands.removeLast();
    }

    /**
     * @param depth 0 for the operand pushed last.
     */
    @NotNull
    IValue peek(int depth) {
        return operands.get(operands.size() - 1 - depth);
    }

    int operandCount() {
        return operands.size();
    }

    /**
     * Drops frames and operands, e.g. those of the methods that an exception leaves.
     */
    void truncate(int frameCount, int operandCount) {
        while (frames.size() > frameCount) {
            frames.removeLast();
        }
        while (operands.size() > operandCount) {
            operands.removeLast();
        }
    }

    /**
     * Replaces the frames and operands by those of another state.
     */
    void takeFramesFrom(@NotNull State other) {
        frames.clear();
        frames.addAll(other.frames);
        operands.clear();
        operands.addAll(other.operands);
        owned.removeIf(Frame.class::isInstance);
        other.owned.removeIf(Frame.class::isInstance);
    }

    /**
     * Replaces everything except the innermost frame by the frames and operands of another call of the same method.
     */
    void takeCallerFrom(@NotNull State other) {
        Frame top = frames.getLast();
        takeFramesFrom(other);
        frames.set(frames.size() - 1, top);
    }

    // ------------------ Heap ------------------//

    /**
     * @return the object, null if the state has no object with this name.
     */
    @Nullable
    HeapObject get(int id) {
        return heap.get(id);
    }

    /**
     * @return the object for changes.
     */
    @NotNull
    HeapObject change(int id) {
        HeapObject object = heap.get(id);
        if (!owned.contains(object)) {
            object = object.copy();
            heap.put(id, object);
            owned.add(object);
        }
        return object;
    }

    void put(int id, @NotNull HeapObject object) {
        heap.put(id, object);
        owned.add(object);
    }

    @NotNull
    Set<Integer> objects() {
        return new HashSet<>(heap.keySet());
    }

    static boolean isSummary(int id) {
        return (id & 1) == 1;
    }

    private static int summaryOf(int id) {
        return id | 1;
    }

    /**
     * Adds a new object. An existing object with the same name becomes part of the summary.
     * @param id the name of the newest object of a place, an even number.
     */
    void allocate(int id, @NotNull HeapObject object) {
        age(Set.of(id));
        put(id, object);
    }

    /**
     * Moves the newest objects of the given places to their summaries.
     */
    void age(@NotNull Collection<Integer> ids) {
        Set<Integer> aged = new HashSet<>();
        for (int id : ids) {
            if (!isSummary(id) && heap.containsKey(id)) {
                aged.add(id);
            }
        }
        if (aged.isEmpty()) {
            return;
        }
        for (int id : aged) {
            HeapObject object = heap.remove(id);
            HeapObject summary = heap.get(summaryOf(id));
            if (summary == null) {
                put(summaryOf(id), owned.contains(object) ? object : object.copy());
            } else {
                change(summaryOf(id)).merge(object, ValueJoin::join);
            }
        }
        replaceReferences(value -> {
            if (!(value instanceof ReferenceValue reference) || Collections.disjoint(reference.getTargets(), aged)) {
                return value;
            }
            return reference.withTargets(reference.getTargets().stream().map(id -> aged.contains(id) ? summaryOf(id) : id).toList());
        }, aged);
    }

    private void replaceReferences(@NotNull UnaryOperator<IValue> replacement, @NotNull Set<Integer> replaced) {
        for (int i = 0; i < frames.size(); i++) {
            Frame frame = frames.get(i);
            boolean affected = refersTo(frame.thisReference, replaced) || frame.locals.values().stream().anyMatch(v -> refersTo(v, replaced));
            if (affected) {
                Frame changed = ownedFrame(i);
                changed.thisReference = replacement.apply(changed.thisReference);
                changed.locals.replaceAll((_, value) -> replacement.apply(value));
            }
        }
        operands.replaceAll(replacement);
        if (result != null) {
            result = replacement.apply(result);
        }
        for (int id : List.copyOf(heap.keySet())) {
            if (!Collections.disjoint(heap.get(id).references(), replaced)) {
                change(id).replaceReferences(replacement);
            }
        }
    }

    private static boolean refersTo(@NotNull IValue value, @NotNull Set<Integer> ids) {
        return value instanceof ReferenceValue reference && !Collections.disjoint(reference.getTargets(), ids);
    }

    /**
     * Marks the objects and everything they refer to as known to code outside of the analysis.
     */
    void escape(@NotNull ReferenceValue reference) {
        Deque<Integer> open = new ArrayDeque<>(reference.getTargets());
        while (!open.isEmpty()) {
            int id = open.removeFirst();
            HeapObject object = heap.get(id);
            if (object == null || object.escaped) {
                continue;
            }
            change(id).escaped = true;
            open.addAll(heap.get(id).references());
        }
    }

    /**
     * Removes the objects that nothing refers to.
     */
    void removeGarbage() {
        Set<Integer> reachable = new HashSet<>();
        Deque<Integer> open = new ArrayDeque<>();
        List<IValue> roots = new ArrayList<>(operands);
        if (result != null) {
            roots.add(result);
        }
        for (Frame frame : frames) {
            roots.add(frame.thisReference);
            roots.addAll(frame.locals.values());
        }
        for (IValue root : roots) {
            if (root instanceof ReferenceValue reference) {
                open.addAll(reference.getTargets());
            }
        }
        for (Map.Entry<Integer, HeapObject> entry : heap.entrySet()) {
            if (entry.getValue().initialization != null || entry.getValue().escaped) {
                open.add(entry.getKey());
            }
        }
        while (!open.isEmpty()) {
            int id = open.removeFirst();
            if (heap.containsKey(id) && reachable.add(id)) {
                open.addAll(heap.get(id).references());
            }
        }
        heap.keySet().retainAll(reachable);
    }

    // ------------------ Joins ------------------//

    /**
     * Joins the state of another path that reaches the same point into this state.
     * @param other the other state, with the same frames.
     * @return whether this state changed.
     */
    boolean merge(@NotNull State other) {
        return merge(other, ValueJoin::join);
    }

    /**
     * Like {@link #merge(State)}, but plain values that differ become unknown.
     */
    boolean widen(@NotNull State other) {
        return merge(other, ValueJoin::widen);
    }

    private boolean merge(@NotNull State other, @NotNull BinaryOperator<IValue> joinValues) {
        if (other == this) {
            return false;
        }
        assert frames.size() == other.frames.size() : "states with different frames: " + frames.size() + " and " + other.frames.size();
        assert operands.size() == other.operands.size() : "states with different operands: " + operands.size() + " and " + other.operands.size();
        boolean changed = false;
        for (int i = 0; i < frames.size(); i++) {
            changed |= mergeFrame(i, other.frames.get(i), joinValues);
        }
        for (int i = 0; i < operands.size(); i++) {
            IValue joined = joinValues.apply(operands.get(i), other.operands.get(i));
            changed |= !ValueJoin.isSame(joined, operands.get(i));
            operands.set(i, joined);
        }
        if (result == null) {
            changed |= other.result != null;
            result = other.result;
        } else if (other.result != null) {
            IValue joined = joinValues.apply(result, other.result);
            changed |= !ValueJoin.isSame(joined, result);
            result = joined;
        }
        for (Map.Entry<Integer, HeapObject> entry : other.heap.entrySet()) {
            int id = entry.getKey();
            HeapObject otherObject = entry.getValue();
            HeapObject own = heap.get(id);
            if (own == otherObject) {
                continue;
            }
            if (own == null) {
                other.owned.remove(otherObject);
                heap.put(id, otherObject);
                if (otherObject.initialization == HeapObject.Initialization.DONE) {
                    change(id).initialization = HeapObject.Initialization.MAYBE;
                }
                changed = true;
            } else {
                HeapObject candidate = own.copy();
                if (candidate.merge(otherObject, joinValues)) {
                    put(id, candidate);
                    changed = true;
                }
            }
        }
        for (Map.Entry<Integer, HeapObject> entry : List.copyOf(heap.entrySet())) {
            if (entry.getValue().initialization == HeapObject.Initialization.DONE && !other.heap.containsKey(entry.getKey())) {
                change(entry.getKey()).initialization = HeapObject.Initialization.MAYBE;
                changed = true;
            }
        }
        return changed;
    }

    private boolean mergeFrame(int index, @NotNull Frame other, @NotNull BinaryOperator<IValue> joinValues) {
        Frame own = frames.get(index);
        if (own == other) {
            return false;
        }
        boolean changed = false;
        IValue joinedThis = joinValues.apply(own.thisReference, other.thisReference);
        if (!ValueJoin.isSame(joinedThis, own.thisReference)) {
            ownedFrame(index).thisReference = joinedThis;
            changed = true;
        }
        for (Map.Entry<String, IValue> local : other.locals.entrySet()) {
            IValue before = frames.get(index).locals.get(local.getKey());
            // a variable that only one path has is not used after the join, or not assigned on the other path
            IValue joined = before == null ? local.getValue() : joinValues.apply(before, local.getValue());
            if (before == null || !ValueJoin.isSame(before, joined)) {
                ownedFrame(index).locals.put(local.getKey(), joined);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Adds the objects of another state that this state does not have, and the values of shared summaries.
     */
    void addMissingObjects(@NotNull State other) {
        for (Map.Entry<Integer, HeapObject> entry : other.heap.entrySet()) {
            HeapObject own = heap.get(entry.getKey());
            if (own == null) {
                other.owned.remove(entry.getValue());
                heap.put(entry.getKey(), entry.getValue());
            } else if (isSummary(entry.getKey()) && own != entry.getValue()) {
                change(entry.getKey()).merge(entry.getValue(), ValueJoin::join);
            }
        }
    }

}
