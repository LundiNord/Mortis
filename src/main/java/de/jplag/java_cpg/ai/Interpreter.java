package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.arrays.IJavaArray;
import de.jplag.java_cpg.ai.variables.values.arrays.JavaArray;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;

/**
 * The core of the abstract interpretation: it executes the abstract syntax tree on a {@link State}. Every path through
 * the program is executed, paths are joined where they meet. The parts for statements, expressions, calls and library
 * code share this object.
 */
final class Interpreter {

    /**
     * The exception type of a path where any exception can be thrown.
     */
    static final String UNKNOWN_EXCEPTION = "";

    /**
     * The state of the current path.
     */
    @NotNull
    State state = new State();

    final ClassHierarchy classes;
    final VisitedLinesRecorder recorder;
    final DeadCodeRemover deadCode;
    final StatementInterpreter statements;
    final ExpressionInterpreter expressions;
    final CallInterpreter calls;
    final LibraryInterpreter library;
    /**
     * Only one method is analyzed, the methods it calls have unknown effects.
     */
    final boolean singleMethod;
    final boolean continueOnError;

    Interpreter(@NotNull ClassHierarchy classes, @NotNull VisitedLinesRecorder recorder, boolean removeDeadCode, boolean singleMethod,
            boolean continueOnError) {
        this.classes = classes;
        this.recorder = recorder;
        this.deadCode = new DeadCodeRemover(recorder, removeDeadCode);
        this.singleMethod = singleMethod;
        this.continueOnError = continueOnError;
        this.statements = new StatementInterpreter(this);
        this.expressions = new ExpressionInterpreter(this);
        this.calls = new CallInterpreter(this);
        this.library = new LibraryInterpreter(this);
    }

    // ------------------ Paths ------------------//

    /**
     * Runs code on another state. The current state stays as it is.
     * @param start the state before the code, null if no path reaches it.
     * @param code the code.
     * @return the state after the code, null if no path reaches its end.
     */
    @Nullable
    State run(@Nullable State start, @NotNull Runnable code) {
        if (start == null) {
            return null;
        }
        State current = state;
        state = start;
        try {
            code.run();
            return state;
        } catch (PathEndException _) {
            return null;
        } finally {
            state = current;
        }
    }

    /**
     * Goes on with the join of the given states.
     * @param ends the states of paths that meet, null for paths that ended.
     */
    void continueWith(State... ends) {
        State joined = joinStates(ends);
        if (joined == null) {
            throw PathEndException.INSTANCE;
        }
        state = joined;
    }

    @Nullable
    static State joinStates(State... ends) {
        State joined = null;
        for (State end : ends) {
            if (end == null) {
                continue;
            }
            if (joined == null) {
                joined = end;
            } else {
                joined.merge(end);
            }
        }
        return joined;
    }

    /**
     * Runs every alternative on its own copy of the state and joins the results.
     * @return the join of the values of the alternatives.
     */
    @NotNull
    IValue alternatives(@NotNull List<java.util.function.Supplier<IValue>> alternatives) {
        if (alternatives.isEmpty()) {
            throw PathEndException.INSTANCE;
        }
        if (alternatives.size() == 1) {
            return alternatives.getFirst().get();
        }
        State[] ends = new State[alternatives.size()];
        for (int i = 0; i < ends.length; i++) {
            var alternative = alternatives.get(i);
            ends[i] = run(state.copy(), () -> {
                IValue value = alternative.get();   // can replace the state
                state.result = value;
            });
        }
        continueWith(ends);
        return takeResult();
    }

    @NotNull
    IValue takeResult() {
        IValue result = state.result;
        state.result = null;
        return result == null ? ReferenceValue.anything() : result;
    }

    // ------------------ Jumps ------------------//

    /**
     * A statement or method that a jump can leave. A finally block catches all jumps that cross it.
     */
    static final class JumpTarget {
        private final boolean isFinally;
        private final int frameCount;
        private final int operandCount;
        private final Set<String> locals;
        /**
         * The states that arrived here by jump.
         */
        final Map<Jump, State> arrived = new LinkedHashMap<>();

        private JumpTarget(boolean isFinally, @NotNull State state) {
            this.isFinally = isFinally;
            this.frameCount = state.frameCount();
            this.operandCount = state.operandCount();
            this.locals = new HashSet<>(state.frame().locals.keySet());
        }
    }

    /**
     * @param target the statement or method the jump leaves.
     * @param kind distinguishes break and continue of the same loop.
     */
    record Jump(@NotNull JumpTarget target, @NotNull String kind) {
    }

    private final List<JumpTarget> jumpTargets = new ArrayList<>();

    @NotNull
    JumpTarget enterJumpTarget(boolean isFinally) {
        JumpTarget target = new JumpTarget(isFinally, state);
        jumpTargets.add(target);
        return target;
    }

    void leaveJumpTarget(@NotNull JumpTarget target) {
        JumpTarget removed = jumpTargets.removeLast();
        assert removed == target;
    }

    /**
     * Ends the current path and hands its state to the target, or to the innermost finally block on the way.
     */
    void jump(@NotNull Jump jump) {
        for (int i = jumpTargets.size() - 1; i >= 0; i--) {
            JumpTarget candidate = jumpTargets.get(i);
            if (candidate == jump.target() || candidate.isFinally) {
                state.truncate(candidate.frameCount, candidate.operandCount);
                state.retainLocals(candidate.locals);
                State arrived = candidate.arrived.get(jump);
                if (arrived == null) {
                    candidate.arrived.put(jump, state);
                } else {
                    arrived.merge(state);
                }
                break;
            }
        }
        throw PathEndException.INSTANCE;
    }

    // ------------------ Exceptions ------------------//

    /**
     * A try statement: collects the states where an exception can be thrown, by exception type.
     */
    static final class ExceptionHandler {
        private final int frameCount;
        private final int operandCount;
        private final Set<String> locals;
        final Map<String, State> thrown = new LinkedHashMap<>();

        private ExceptionHandler(@NotNull State state) {
            this.frameCount = state.frameCount();
            this.operandCount = state.operandCount();
            this.locals = state.frameCount() == 0 ? Set.of() : new HashSet<>(state.frame().locals.keySet());
        }
    }

    private final List<ExceptionHandler> exceptionHandlers = new ArrayList<>();

    @NotNull
    ExceptionHandler enterExceptionHandler() {
        ExceptionHandler handler = new ExceptionHandler(state);
        exceptionHandlers.add(handler);
        return handler;
    }

    void leaveExceptionHandler(@NotNull ExceptionHandler handler) {
        ExceptionHandler removed = exceptionHandlers.removeLast();
        assert removed == handler;
    }

    /**
     * An exception of the type may be thrown here; the current path goes on.
     */
    void mayThrow(@NotNull String exceptionType) {
        raise(exceptionType, null, state);
    }

    /**
     * An exception is certainly thrown here: the current path ends.
     */
    @NotNull
    PathEndException throwException(@NotNull String exceptionType, @Nullable IValue exception) {
        raise(exceptionType, exception, state);
        return PathEndException.INSTANCE;
    }

    /**
     * Hands a copy of the state to the innermost exception handler.
     */
    void raise(@NotNull String exceptionType, @Nullable IValue exception, @NotNull State thrownIn) {
        if (exceptionHandlers.isEmpty()) {
            return;
        }
        ExceptionHandler handler = exceptionHandlers.getLast();
        State thrown = thrownIn.copy();
        thrown.result = exception == null ? ReferenceValue.anything().notNull() : exception;
        thrown.truncate(handler.frameCount, handler.operandCount);
        if (thrown.frameCount() > 0) {
            thrown.retainLocals(handler.locals);
        }
        State before = handler.thrown.get(exceptionType);
        if (before == null) {
            handler.thrown.put(exceptionType, thrown);
        } else {
            before.merge(thrown);
        }
    }

    // ------------------ Names of objects ------------------//

    /**
     * The chain of calls that led to the current code. Objects created by the same expression in different calls are
     * different objects.
     */
    static final class CallContext {
        private final CallContext parent;
        private final Map<Object, CallContext> children = new IdentityHashMap<>();

        private CallContext(@Nullable CallContext parent) {
            this.parent = parent;
        }

        @NotNull
        CallContext child(@NotNull Object key) {
            return children.computeIfAbsent(key, _ -> new CallContext(this));
        }

        private boolean isInside(@NotNull CallContext other) {
            CallContext current = this;
            while (current != null) {
                if (current == other) {
                    return true;
                }
                current = current.parent;
            }
            return false;
        }
    }

    private final CallContext rootContext = new CallContext(null);
    @NotNull
    CallContext context = rootContext;
    /**
     * The contexts of the created objects; the name of the object is twice the index.
     */
    private final List<CallContext> allocationContexts = new ArrayList<>();
    private final Map<CallContext, Map<Object, Map<String, Integer>>> allocationSites = new IdentityHashMap<>();

    private int siteId(@NotNull CallContext allocationContext, @NotNull Object site, @NotNull String role) {
        return allocationSites.computeIfAbsent(allocationContext, _ -> new IdentityHashMap<>()).computeIfAbsent(site, _ -> new HashMap<>())
                .computeIfAbsent(role, _ -> {
                    allocationContexts.add(allocationContext);
                    return 2 * (allocationContexts.size() - 1);
                });
    }

    /**
     * Creates an object.
     * @param site the expression that creates it.
     * @param role distinguishes several objects of one expression.
     */
    @NotNull
    ReferenceValue allocate(@NotNull Object site, @NotNull String role, @NotNull HeapObject object) {
        int id = siteId(context, site, role);
        object.escaped |= singleMethod || asynchronous;
        state.allocate(id, object);
        if (object.escaped) {
            state.escape(object.contents);
        }
        return ReferenceValue.to(id);
    }

    /**
     * @return the name of the object with the static fields of a class.
     */
    int staticId(@NotNull Object record) {
        return siteId(rootContext, record, "static");
    }

    /**
     * Runs code that happens once, whatever call leads to it: the objects it creates always have the same names.
     */
    void inRootContext(@NotNull Runnable code) {
        CallContext current = context;
        context = rootContext;
        try {
            code.run();
        } finally {
            context = current;
        }
    }

    /**
     * @return the only object with the given role in the whole program, e.g. System.out. It is created on the first use.
     */
    @NotNull
    ReferenceValue sharedObject(@NotNull String role, @NotNull java.util.function.Supplier<HeapObject> creation) {
        int id = siteId(rootContext, this, role);
        if (state.get(id) == null) {
            state.put(id, creation.get());
        }
        return ReferenceValue.to(id);
    }

    @NotNull
    private List<Integer> objectsCreatedInside(@NotNull CallContext outer) {
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < allocationContexts.size(); i++) {
            if (allocationContexts.get(i).isInside(outer)) {
                ids.add(2 * i);
            }
        }
        return ids;
    }

    // ------------------ Loops ------------------//

    private record LoopKey(@NotNull CallContext context, @NotNull Object loop) {
        @Override
        public boolean equals(Object other) {
            return other instanceof LoopKey key && key.context == context && key.loop == loop;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(context) + System.identityHashCode(loop);
        }
    }

    private final Map<LoopKey, State> loopStates = new HashMap<>();
    private int loopDepth;

    /**
     * Repeats code until its start state covers the states after every number of repetitions.
     * @param loop identifies the code.
     * @param iteration runs the code once on the given state and returns the state after it, null if its end is never
     * reached. It is called again when the start state grew.
     */
    void repeat(@NotNull Object loop, @NotNull UnaryOperator<State> iteration) {
        LoopKey key = new LoopKey(context, loop);
        State head = state.copy();
        head.removeGarbage();
        // an enclosing loop runs the loop again with a start state that covers the previous one
        State previous = loopStates.get(key);
        if (previous != null && previous.frameCount() == head.frameCount() && previous.operandCount() == head.operandCount()) {
            head.merge(previous.copy());
        }
        loopDepth++;
        try {
            while (true) {
                int unstableBefore = unstableChanges;
                State end = iteration.apply(head.copy());
                boolean changed = false;
                if (end != null) {
                    end.removeGarbage();
                    changed = head.widen(end);
                }
                if (!changed && unstableBefore == unstableChanges) {
                    break;
                }
            }
            loopStates.put(key, head.copy());
        } finally {
            loopDepth--;
            if (loopDepth == 0) {
                loopStates.clear();
            }
        }
        state = head;
    }

    // ------------------ Methods ------------------//

    /**
     * A method that is being executed. Recursive calls use a summary of it: the join of the states at the start of all
     * calls, and the join of the states at their ends. The method is executed again until both cover all calls.
     */
    private static final class Activation {
        private final Object method;
        private final CallContext context;
        private State start;
        private State end;
        private final Map<String, State> exceptions = new LinkedHashMap<>();
        private boolean recursive;
        private boolean changed;

        private Activation(@NotNull Object method, @NotNull CallContext context) {
            this.method = method;
            this.context = context;
        }
    }

    private final List<Activation> activations = new ArrayList<>();
    /**
     * The return targets of the active methods.
     */
    private final List<Jump> returnJumps = new ArrayList<>();

    /**
     * Executes a method body in its own frame.
     * @param method identifies the method.
     * @param call the calling expression.
     * @param frame the parameters and this.
     * @param body the body.
     * @return the returned value.
     */
    @NotNull
    IValue runFrame(@NotNull Object method, @NotNull Object call, @NotNull State.Frame frame, @NotNull Runnable body) {
        for (Activation activation : activations) {
            if (activation.method == method) {
                return callRecursively(activation, frame);
            }
        }
        Activation activation = new Activation(method, context.child(call).child(method));
        CallContext callerContext = context;
        context = activation.context;
        activations.add(activation);
        State end;
        try {
            state.pushFrame(frame);
            activation.start = state.copy();
            end = runBody(body);
            while (activation.recursive) {
                if (end != null) {
                    if (activation.end == null) {
                        activation.end = end.copy();
                        activation.changed = true;
                    } else {
                        activation.changed |= activation.end.widen(end);
                    }
                }
                if (!activation.changed) {
                    end = activation.end;
                    break;
                }
                activation.changed = false;
                state = activation.start.copy();
                ExceptionHandler handler = new ExceptionHandler(callerState(activation.start));
                exceptionHandlers.add(handler);
                try {
                    end = runBody(body);
                } finally {
                    leaveExceptionHandler(handler);
                }
                handler.thrown.forEach((type, thrown) -> {
                    State before = activation.exceptions.get(type);
                    if (before == null) {
                        activation.exceptions.put(type, thrown);
                        activation.changed = true;
                    } else {
                        activation.changed |= before.widen(thrown);
                    }
                });
            }
        } finally {
            activations.removeLast();
            context = callerContext;
        }
        activation.exceptions.forEach((type, thrown) -> raise(type, thrown.result, thrown));
        if (end == null) {
            throw PathEndException.INSTANCE;
        }
        state = end;
        state.popFrame();
        return takeResult();
    }

    @NotNull
    private static State callerState(@NotNull State start) {
        State caller = start.copy();
        caller.popFrame();
        return caller;
    }

    @Nullable
    private State runBody(@NotNull Runnable body) {
        JumpTarget target = enterJumpTarget(false);
        Jump returnJump = new Jump(target, "return");
        returnJumps.add(returnJump);
        State end;
        try {
            end = run(state, () -> {
                body.run();
                state.result = null;
            });
        } finally {
            returnJumps.removeLast();
            leaveJumpTarget(target);
        }
        State returned = target.arrived.get(returnJump);
        // CPG adds a return without value to the end of a method, also if it is not reachable
        return joinStates(end, returned);
    }

    /**
     * Leaves the current method.
     */
    void returnValue(@Nullable IValue value) {
        state.result = value;
        jump(returnJumps.getLast());
    }

    @NotNull
    private IValue callRecursively(@NotNull Activation activation, @NotNull State.Frame frame) {
        boolean firstCall = !activation.recursive;
        activation.recursive = true;
        // objects created in one call must not be mistaken for objects that the same expression creates in another call
        List<Integer> created = objectsCreatedInside(activation.context);
        state.pushFrame(frame);
        state.age(created);
        if (firstCall) {
            activation.start.age(created);
            activation.changed = true;
        }
        State start = state.copy();
        start.result = null;
        start.takeCallerFrom(activation.start);
        activation.changed |= activation.start.widen(start);
        state.popFrame();

        mayThrow("java.lang.StackOverflowError");
        activation.exceptions.forEach((type, thrown) -> {
            State here = thrown.copy();
            here.takeFramesFrom(state);
            here.addMissingObjects(state);
            raise(type, thrown.result, here);
        });
        if (activation.end == null) {
            throw PathEndException.INSTANCE;    // no call that returns is known yet: executed again with the summary
        }
        State end = activation.end.copy();
        end.takeFramesFrom(state);
        end.addMissingObjects(state);
        state = end;
        return takeResult();
    }

    // ------------------ Heap ------------------//

    /**
     * Whether the code that is executed runs at an unknown time, e.g. in another thread: whatever it changes has unknown
     * values from then on.
     */
    boolean asynchronous;
    /**
     * The fields that code at an unknown time changes.
     */
    private final Set<String> unstableFields = new HashSet<>();
    private boolean unstableElements;
    private int unstableChanges;

    void markUnstable(@NotNull String fieldKey) {
        if (unstableFields.add(fieldKey)) {
            unstableChanges++;
        }
    }

    void markElementsUnstable() {
        if (!unstableElements) {
            unstableElements = true;
            unstableChanges++;
        }
    }

    boolean isUnstable(@NotNull HeapObject object) {
        return object.unstable || asynchronous || unstableElements && object.escaped;
    }

    @NotNull
    IValue readField(@NotNull ReferenceValue reference, @NotNull String key, @Nullable Type type) {
        IValue result = null;
        for (int id : reference.getTargets()) {
            HeapObject object = state.get(id);
            if (object == null || object.isLibraryObject() || object.lambda != null) {
                continue;
            }
            IValue value = object.fields.get(key);
            if (value == null) {
                value = Types.unknown(type);
            }
            result = result == null ? value : ValueJoin.join(result, value);
        }
        if (result == null || reference.mayBeUnknownObject() || asynchronous || unstableFields.contains(key)) {
            IValue unknown = Types.unknown(type);
            result = result == null ? unknown : ValueJoin.join(result, unknown);
        }
        return result;
    }

    void writeField(@NotNull ReferenceValue reference, @NotNull String key, @NotNull IValue value) {
        if (asynchronous) {
            markUnstable(key);
        }
        Integer single = reference.singleTarget();
        if (single != null && !State.isSummary(single) && state.get(single) != null && !unstableFields.contains(key)) {
            HeapObject object = state.change(single);
            object.fields.put(key, value);
            escapeInto(object, value);
            return;
        }
        for (int id : reference.getTargets()) {
            addFieldValue(id, key, value);
        }
        if (reference.mayBeUnknownObject()) {
            for (int id : state.objects()) {
                if (state.get(id).escaped && state.get(id).fields.containsKey(key)) {
                    addFieldValue(id, key, value);
                }
            }
            escape(value);
        }
    }

    private void addFieldValue(int id, @NotNull String key, @NotNull IValue value) {
        HeapObject object = state.get(id);
        if (object == null) {
            return;
        }
        IValue before = object.fields.get(key);
        if (before != null) {
            state.change(id).fields.put(key, ValueJoin.join(before, value));
        } else if (value instanceof ReferenceValue) {
            state.change(id).fields.put(key, ValueJoin.join(ReferenceValue.anything(), value));
        }
        escapeInto(object, value);
    }

    private void escapeInto(@NotNull HeapObject object, @NotNull IValue value) {
        if (object.escaped) {
            escape(value);
        }
    }

    void escape(@NotNull IValue value) {
        if (value instanceof ReferenceValue reference) {
            state.escape(reference);
        }
    }

    /**
     * @param index the index, null for any element.
     */
    @NotNull
    IValue readElement(@NotNull ReferenceValue reference, @Nullable INumberValue index, @Nullable Type type) {
        IValue result = null;
        for (int id : reference.getTargets()) {
            HeapObject object = state.get(id);
            if (object == null || !object.isLibraryObject()) {
                continue;
            }
            IValue value = elementOf(object, index, type);
            result = result == null ? value : ValueJoin.join(result, value);
        }
        if (result == null || reference.mayBeUnknownObject()) {
            IValue unknown = Types.unknown(type);
            result = result == null ? unknown : ValueJoin.join(result, unknown);
        }
        return result;
    }

    @NotNull
    private IValue elementOf(@NotNull HeapObject object, @Nullable INumberValue index, @Nullable Type type) {
        if (object.model instanceof JavaArray array && array.getElements() != null && !array.getElements().isEmpty() && !isUnstable(object)) {
            List<IValue> elements = array.getElements();
            if (index != null && index.getInformation()) {
                int position = (int) index.getValue();
                if (position >= 0 && position < elements.size()) {
                    return elements.get(position);
                }
            } else {
                IValue joined = elements.getFirst();
                for (IValue element : elements) {
                    joined = ValueJoin.join(joined, element);
                }
                return joined;
            }
        }
        return unknownContent(object, type);
    }

    /**
     * @return what an array or library object can return: one of the objects it was given, or a value of the type.
     */
    @NotNull
    IValue unknownContent(@NotNull HeapObject object, @Nullable Type type) {
        IValue unknown = Types.unknown(type);
        if (!(unknown instanceof ReferenceValue) || Types.unboxedName(type) != null) {
            return unknown;
        }
        ReferenceValue content = object.contents.orNull().orPlainValue();
        if (object.model instanceof IJavaArray) {
            return isUnstable(object) ? content.orUnknownObject() : content;
        }
        content = content.union(contentClosure(object.contents));
        return object.escaped || asynchronous ? content.orUnknownObject() : content;
    }

    /**
     * @return the references and, for arrays and library objects among them, everything inside them.
     */
    @NotNull
    ReferenceValue contentClosure(@NotNull ReferenceValue reference) {
        ReferenceValue closure = reference;
        Set<Integer> seen = new HashSet<>();
        List<Integer> open = new ArrayList<>(reference.getTargets());
        while (!open.isEmpty()) {
            int id = open.removeLast();
            HeapObject object = state.get(id);
            if (!seen.add(id) || object == null) {
                continue;
            }
            if (object.isLibraryObject() || object.record != null && !object.contents.isNone()) {
                closure = closure.union(object.contents);
                open.addAll(object.contents.getTargets());
            }
        }
        return closure;
    }

    void writeElement(@NotNull ReferenceValue reference, @NotNull INumberValue index, @NotNull IValue value) {
        if (asynchronous) {
            markElementsUnstable();
        }
        Integer single = reference.singleTarget();
        boolean certain = single != null && !State.isSummary(single);
        for (int id : reference.getTargets()) {
            HeapObject existing = state.get(id);
            if (existing == null || !existing.isLibraryObject()) {
                continue;
            }
            HeapObject object = state.change(id);
            if (value instanceof ReferenceValue element) {
                object.contents = object.contents.union(element.withTargets(element.getTargets()).notNull());
            }
            object.unstable |= asynchronous;
            escapeInto(object, value);
            if (!(object.model instanceof JavaArray array) || array.getElements() == null) {
                continue;
            }
            if (!index.getInformation()) {
                array.replaceElements(element -> ValueJoin.join(element, value));
            } else if (certain) {
                array.arrayAssign(index, value);
            } else {
                int position = (int) index.getValue();
                if (position >= 0 && position < array.getElements().size()) {
                    array.arrayAssign(index, ValueJoin.join(array.getElements().get(position), value));
                }
            }
        }
        if (reference.mayBeUnknownObject()) {
            escape(value);
            for (int id : state.objects()) {
                if (state.get(id).escaped && state.get(id).model instanceof IJavaArray) {
                    forgetElements(id);
                }
            }
        }
    }

    /**
     * The elements of the array or collection are not known any more.
     */
    void forgetElements(int id) {
        HeapObject object = state.change(id);
        object.markChanged();
        if (object.model instanceof IJavaArray array) {
            array.setToUnknown();
        }
        if (object.escaped) {
            object.contents = object.contents.orUnknownObject();
        }
    }

    /**
     * All objects and static fields have unknown values: after code that is not analyzed.
     */
    void forgetHeap() {
        for (int id : state.objects()) {
            state.change(id).escaped = true;
        }
        for (int id : state.objects()) {
            HeapObject object = state.change(id);
            if (object.record != null) {
                object.fields.keySet().removeIf(key -> !key.startsWith("$"));
            }
            forgetElements(id);
        }
    }

    // ------------------ Values ------------------//

    /**
     * Converts a value to the static type of the place where it is stored or used.
     */
    @NotNull
    IValue convert(@NotNull IValue value, @Nullable Type type) {
        String primitive = Types.primitiveName(type);
        if (primitive != null) {
            return convertToPrimitive(value, primitive);
        }
        if (value instanceof de.jplag.java_cpg.ai.variables.values.VoidValue) {
            return Types.unknown(type);
        }
        if (Types.isString(type)) {
            if (value instanceof ReferenceValue reference) {
                return reference.isNull() ? Value.getNewStringValue(null) : Types.unknown(type);
            }
            return value;
        }
        String unboxed = Types.unboxedName(type);
        if (unboxed != null) {
            if (value instanceof ReferenceValue reference) {
                return reference.isNull() ? reference : ReferenceValue.plainValueOrNull();
            }
            return value instanceof INumberValue ? Value.convertToPrimitive(value, unboxed) : value;
        }
        if (value instanceof ReferenceValue reference && !reference.getTargets().isEmpty()) {
            return restrictToType(reference, type);
        }
        return value;
    }

    @NotNull
    IValue convertToPrimitive(@NotNull IValue value, @NotNull String primitive) {
        if (value instanceof ReferenceValue reference) {
            if (reference.isNull()) {
                throw throwException("java.lang.NullPointerException", null);
            }
            if (reference.mayBeNull()) {
                mayThrow("java.lang.NullPointerException");
            }
            return Types.unknownPrimitive(primitive);
        }
        if (primitive.equals("boolean") != value instanceof de.jplag.java_cpg.ai.variables.values.BooleanValue
                || !primitive.equals("boolean") && !(value instanceof INumberValue)) {
            return Types.unknownPrimitive(primitive);
        }
        return Value.convertToPrimitive(value, primitive);
    }

    /**
     * Removes the targets that cannot have the type: Java checks this before an object gets there.
     */
    @NotNull
    private ReferenceValue restrictToType(@NotNull ReferenceValue reference, @Nullable Type type) {
        var record = type == null ? null : classes.findRecord(type);
        if (record == null) {
            return reference;
        }
        boolean isInterface = ClassHierarchy.isInterface(record);
        List<Integer> possible = reference.getTargets().stream().filter(id -> {
            HeapObject object = state.get(id);
            if (object == null) {
                return true;
            }
            if (object.record != null) {
                return classes.isSubclass(object.record, record);
            }
            return object.lambda != null && isInterface;
        }).toList();
        if (possible.size() == reference.getTargets().size()) {
            return reference.notPlainValue();
        }
        ReferenceValue restricted = reference.withTargets(possible).notPlainValue();
        return restricted.isNone() ? restricted.orUnknownObject() : restricted;
    }

    void visit(@NotNull Node node) {
        recorder.recordLinesVisited(node);
    }

}
