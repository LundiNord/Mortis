package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.Declaration;
import de.fraunhofer.aisec.cpg.graph.declarations.Variable;
import de.fraunhofer.aisec.cpg.graph.expressions.Assert;
import de.fraunhofer.aisec.cpg.graph.expressions.Block;
import de.fraunhofer.aisec.cpg.graph.expressions.Break;
import de.fraunhofer.aisec.cpg.graph.expressions.Case;
import de.fraunhofer.aisec.cpg.graph.expressions.CatchClause;
import de.fraunhofer.aisec.cpg.graph.expressions.Continue;
import de.fraunhofer.aisec.cpg.graph.expressions.DeclarationStatement;
import de.fraunhofer.aisec.cpg.graph.expressions.Default;
import de.fraunhofer.aisec.cpg.graph.expressions.DoWhile;
import de.fraunhofer.aisec.cpg.graph.expressions.Empty;
import de.fraunhofer.aisec.cpg.graph.expressions.Expression;
import de.fraunhofer.aisec.cpg.graph.expressions.ExpressionList;
import de.fraunhofer.aisec.cpg.graph.expressions.For;
import de.fraunhofer.aisec.cpg.graph.expressions.ForEach;
import de.fraunhofer.aisec.cpg.graph.expressions.IfElse;
import de.fraunhofer.aisec.cpg.graph.expressions.Label;
import de.fraunhofer.aisec.cpg.graph.expressions.Literal;
import de.fraunhofer.aisec.cpg.graph.expressions.Reference;
import de.fraunhofer.aisec.cpg.graph.expressions.Return;
import de.fraunhofer.aisec.cpg.graph.expressions.Switch;
import de.fraunhofer.aisec.cpg.graph.expressions.Synchronized;
import de.fraunhofer.aisec.cpg.graph.expressions.Throw;
import de.fraunhofer.aisec.cpg.graph.expressions.Try;
import de.fraunhofer.aisec.cpg.graph.expressions.While;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.jplag.java_cpg.ai.Interpreter.ExceptionHandler;
import de.jplag.java_cpg.ai.Interpreter.Jump;
import de.jplag.java_cpg.ai.Interpreter.JumpTarget;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Executes statements.
 */
final class StatementInterpreter {

    private static final String BREAK = "break";
    private static final String CONTINUE = "continue";

    private final Interpreter interpreter;
    /**
     * The statements that a break or continue can leave.
     */
    private final List<Breakable> breakables = new ArrayList<>();

    /**
     * @param label the label of the statement, null without label.
     * @param isLoop whether continue is possible.
     * @param needsLabel whether only a break with label leaves the statement.
     */
    private record Breakable(@NotNull JumpTarget target, @Nullable String label, boolean isLoop, boolean needsLabel) {
    }

    StatementInterpreter(@NotNull Interpreter interpreter) {
        this.interpreter = interpreter;
    }

    @NotNull
    private State state() {
        return interpreter.state;
    }

    /**
     * Keeps a value while other code runs. Not a call on {@link #state()}: evaluating the value can replace the state.
     */
    private void push(@NotNull IValue value) {
        interpreter.state.push(value);
    }

    private void visit(@NotNull Node node) {
        interpreter.visit(node);
    }

    /**
     * Executes a statement. Returns if the code after it can be reached, else throws a {@link PathEndException}.
     */
    void execute(@Nullable Expression statement) {
        execute(statement, null);
    }

    private void execute(@Nullable Expression statement, @Nullable String label) {
        switch (statement) {
            case null -> {
                // e.g. an if without else
            }
            case Block block -> executeBlock(block);
            case IfElse ifElse -> executeIf(ifElse);
            case Switch switchStatement -> executeSwitch(switchStatement);
            case While loop -> {
                visit(loop);
                executeLoop(loop, label, () -> interpreter.expressions.condition(loop.getCondition()), loop.getStatement(), () -> {
                }, () -> interpreter.deadCode.deadLoop(loop, loop.getCondition()));
            }
            case For loop -> executeFor(loop, label);
            case ForEach loop -> executeForEach(loop, label);
            case DoWhile loop -> executeDoWhile(loop, label);
            case Try tryStatement -> executeTry(tryStatement);
            case DeclarationStatement declaration -> executeDeclaration(declaration);
            case Return returnStatement -> {
                visit(returnStatement);
                Expression value = returnStatement.getReturnValues().isEmpty() ? null : returnStatement.getReturnValue();
                interpreter.returnValue(value == null ? null : interpreter.expressions.evaluate(value));
            }
            case Throw throwStatement -> {
                visit(throwStatement);
                executeThrow(throwStatement);
            }
            case Break breakStatement -> {
                visit(breakStatement);
                jump(breakStatement.getLabel(), BREAK);
            }
            case Continue continueStatement -> {
                visit(continueStatement);
                jump(continueStatement.getLabel(), CONTINUE);
            }
            case Label labelled -> executeLabel(labelled);
            case Synchronized synchronizedStatement -> {
                visit(synchronizedStatement);
                if (synchronizedStatement.getExpression() != null) {
                    interpreter.expressions.dereference(interpreter.expressions.evaluate(synchronizedStatement.getExpression()));
                }
                execute(synchronizedStatement.getBlock());
            }
            case Assert assertion -> executeAssert(assertion);
            case ExpressionList list -> list.getExpressions().forEach(this::execute);
            case Empty empty -> visit(empty);
            default -> interpreter.expressions.evaluate(statement);
        }
    }

    private void jump(@Nullable String label, @NotNull String kind) {
        for (int i = breakables.size() - 1; i >= 0; i--) {
            Breakable breakable = breakables.get(i);
            boolean matches = label == null || label.isEmpty() ? !breakable.needsLabel() : label.equals(breakable.label());
            if (matches && (breakable.isLoop() || kind.equals(BREAK))) {
                interpreter.jump(new Jump(breakable.target(), kind));
            }
        }
        throw new CpgErrorException(kind + " without a statement it leaves");
    }

    private void executeBlock(@NotNull Block block) {
        Set<String> outerVariables = new HashSet<>(state().frame().locals.keySet());
        for (Expression statement : block.getStatements()) {
            execute(statement);
        }
        visit(block);   // its closing brace was reached
        state().retainLocals(outerVariables);
    }

    private void executeLabel(@NotNull Label labelled) {
        visit(labelled);
        JumpTarget target = interpreter.enterJumpTarget(false);
        breakables.add(new Breakable(target, labelled.getLabel(), false, true));
        State end;
        try {
            end = interpreter.run(state(), () -> execute(labelled.getSubStatement(), labelled.getLabel()));
        } finally {
            breakables.removeLast();
            interpreter.leaveJumpTarget(target);
        }
        interpreter.continueWith(end, target.arrived.get(new Jump(target, BREAK)));
    }

    private void executeDeclaration(@NotNull DeclarationStatement statement) {
        visit(statement);
        for (Declaration declaration : statement.getDeclarations()) {
            if (!(declaration instanceof Variable variable)) {
                continue;
            }
            visit(variable);
            String name = variable.getName().getLocalName();
            Expression initializer = variable.getInitializer();
            if (initializer != null) {
                IValue value = interpreter.expressions.evaluateAs(initializer, variable.getType());
                state().setLocal(name, value);
            } else {
                state().setLocal(name, Types.defaultValue(variable.getType()));    // not readable before it is assigned
            }
        }
    }

    private void executeAssert(@NotNull Assert assertion) {
        visit(assertion);
        // assertions are disabled by default: the condition is evaluated or not
        State enabled = interpreter.run(state().copy(), () -> {
            BooleanValue condition = interpreter.expressions.condition(assertion.getCondition());
            if (!condition.getInformation() || !condition.getValue()) {
                State failed = interpreter.run(state().copy(), () -> {
                    if (assertion.getMessage() != null) {
                        interpreter.expressions.evaluate(assertion.getMessage());
                    }
                });
                if (failed != null) {
                    interpreter.raise("java.lang.AssertionError", null, failed);
                }
                if (condition.getInformation()) {
                    throw PathEndException.INSTANCE;
                }
            }
        });
        interpreter.continueWith(state(), enabled);
    }

    private void executeThrow(@NotNull Throw statement) {
        if (statement.getException() == null) {
            throw interpreter.throwException(Interpreter.UNKNOWN_EXCEPTION, null);
        }
        IValue exception = interpreter.expressions.evaluate(statement.getException());
        if (!(exception instanceof ReferenceValue value)) {
            throw interpreter.throwException(Interpreter.UNKNOWN_EXCEPTION, null);
        }
        ReferenceValue reference = interpreter.expressions.dereference(value);
        Set<String> types = new HashSet<>();
        for (int id : reference.getTargets()) {
            HeapObject object = state().get(id);
            types.add(object == null ? Interpreter.UNKNOWN_EXCEPTION : object.record != null ? object.record.getName().toString() : object.typeName);
        }
        if (types.isEmpty() || reference.mayBeUnknownObject() || reference.mayBePlainValue()) {
            types.add(Interpreter.UNKNOWN_EXCEPTION);
        }
        for (String type : types) {
            interpreter.raise(type, reference, state());
        }
        throw PathEndException.INSTANCE;
    }

    // ------------------ Branches ------------------//

    private void executeIf(@NotNull IfElse ifElse) {
        Set<String> outerVariables = new HashSet<>(state().frame().locals.keySet());
        BooleanValue condition = interpreter.expressions.condition(ifElse.getCondition());
        visit(ifElse);
        State thenState = null;
        State elseState = null;
        boolean runThen = !condition.getInformation() || condition.getValue();
        boolean runElse = !condition.getInformation() || !condition.getValue();
        if (!runElse) {
            interpreter.deadCode.deadElse(ifElse);
        }
        if (!runThen) {
            interpreter.deadCode.deadThen(ifElse);
        }
        if (runThen) {
            thenState = interpreter.run(runElse ? state().copy() : state(), () -> execute(ifElse.getThenStatement()));
        }
        if (runElse) {
            elseState = interpreter.run(state(), () -> execute(ifElse.getElseStatement()));
        }
        boolean bothEnd = thenState != null && elseState != null;
        interpreter.continueWith(thenState, elseState);
        if (bothEnd) {
            state().retainLocals(outerVariables);   // else variables of a pattern stay visible: if (!(o instanceof T t)) return;
        }
    }

    private void executeSwitch(@NotNull Switch statement) {
        visit(statement);
        IValue selector = interpreter.expressions.evaluate(statement.getSelector());
        if (selector instanceof ReferenceValue reference) {
            selector = interpreter.expressions.dereference(reference);
        } else if (selector instanceof IStringValue string) {
            interpreter.expressions.dereferenceString(string);
        }
        if (!(statement.getStatement() instanceof Block body)) {
            execute(statement.getStatement());
            return;
        }
        List<Expression> parts = body.getStatements();
        boolean arrows = usesArrows(statement);
        // which labels can match
        Boolean[] matches = new Boolean[parts.size()];
        boolean certainMatch = false;
        for (int i = 0; i < parts.size(); i++) {
            if (parts.get(i) instanceof Case label) {
                matches[i] = matches(selector, label);
                certainMatch |= Boolean.TRUE.equals(matches[i]);
            }
        }
        List<Integer> entries = new ArrayList<>();
        boolean hasDefault = false;
        boolean possibleMatch = false;
        for (int i = 0; i < parts.size(); i++) {
            boolean isDefault = parts.get(i) instanceof Default;
            hasDefault |= isDefault;
            boolean reached = isDefault ? !certainMatch
                    : parts.get(i) instanceof Case && !Boolean.FALSE.equals(matches[i]) && (!certainMatch || Boolean.TRUE.equals(matches[i]));
            possibleMatch |= reached;
            if (reached) {
                entries.add(i);
            } else if (isDefault || parts.get(i) instanceof Case) {
                recordDeadCase(parts, i);
            }
        }
        JumpTarget target = interpreter.enterJumpTarget(false);
        breakables.add(new Breakable(target, null, false, false));
        Set<String> outerVariables = new HashSet<>(state().frame().locals.keySet());
        State end = hasDefault && possibleMatch || certainMatch ? null : state().copy();
        try {
            for (int entry : entries) {
                State caseEnd = interpreter.run(state().copy(), () -> executeCase(parts, entry, arrows));
                end = Interpreter.joinStates(end, caseEnd);
            }
        } finally {
            breakables.removeLast();
            interpreter.leaveJumpTarget(target);
        }
        interpreter.continueWith(end, target.arrived.get(new Jump(target, BREAK)));
        visit(body);
        state().retainLocals(outerVariables);
    }

    private void executeCase(@NotNull List<Expression> parts, int entry, boolean arrow) {
        boolean executed = false;
        for (int i = entry; i < parts.size(); i++) {
            Expression part = parts.get(i);
            if (part instanceof Case || part instanceof Default) {
                if (executed && arrow) {
                    return;     // no fall-through
                }
                visit(part);
                continue;
            }
            execute(part);
            executed = true;
        }
    }

    /**
     * @return whether the cases have the form {@code case 1 -> ...}; the CPG does not keep this.
     */
    private static boolean usesArrows(@NotNull Switch statement) {
        String code = statement.getCode();
        if (code == null) {
            return false;
        }
        String withoutText = code.replaceAll("(?s)/\\*.*?\\*/|//[^\\n]*", " ").replaceAll("\"(\\\\.|[^\"\\\\])*\"|'(\\\\.|[^'\\\\])*'", "0");
        int body = withoutText.indexOf('{');
        java.util.regex.Matcher label = java.util.regex.Pattern.compile("\\b(case|default)\\b[^:{;]*?(->|:)").matcher(withoutText);
        return label.find(Math.max(body, 0)) && label.group(2).equals("->");
    }

    /**
     * @return whether the label equals the selector: TRUE or FALSE if known, null if unknown.
     */
    @Nullable
    private Boolean matches(@NotNull IValue selector, @NotNull Case label) {
        Expression expression = label.getCaseExpression();
        if (expression instanceof Reference reference && selector instanceof ReferenceValue value) {
            return matchesEnumConstant(value, reference.getName().getLocalName());
        }
        if (!(expression instanceof Literal<?> literal) || literal.getValue() == null) {
            return null;    // e.g. a constant or a pattern
        }
        IValue labelValue = Value.valueFactory(literal.getValue());
        if (selector instanceof IStringValue string && labelValue instanceof IStringValue labelString) {
            if (string.getInformation() && labelString.getInformation()) {
                return Objects.equals(string.getValue(), labelString.getValue());
            }
            return null;
        }
        if (selector instanceof INumberValue && labelValue instanceof INumberValue
                && ExpressionInterpreter.binaryOperation(selector, "==", labelValue) instanceof BooleanValue equal && equal.getInformation()) {
            return equal.getValue();
        }
        return null;
    }

    @Nullable
    private Boolean matchesEnumConstant(@NotNull ReferenceValue selector, @NotNull String name) {
        if (selector.mayBeUnknownObject() || selector.mayBePlainValue() || selector.getTargets().isEmpty()) {
            return null;
        }
        int matching = 0;
        for (int id : selector.getTargets()) {
            HeapObject object = state().get(id);
            String constant = object == null ? null : CallInterpreter.enumConstantName(object);
            if (constant == null) {
                return null;
            }
            matching += constant.equals(name) ? 1 : 0;
        }
        return matching == 0 ? Boolean.FALSE : matching == selector.getTargets().size() ? Boolean.TRUE : null;
    }

    /**
     * Records the statements of a case that is never selected as dead. Statements reached by fall-through from a previous
     * case are visited and therefore not reported.
     */
    private void recordDeadCase(@NotNull List<Expression> parts, int label) {
        for (int i = label + 1; i < parts.size() && !(parts.get(i) instanceof Case) && !(parts.get(i) instanceof Default); i++) {
            interpreter.recorder.recordDetectedDeadLines(parts.get(i));
        }
    }

    // ------------------ Loops ------------------//

    private void executeFor(@NotNull For loop, @Nullable String label) {
        visit(loop);
        Set<String> outerVariables = new HashSet<>(state().frame().locals.keySet());
        execute(loop.getInitializerStatement());
        executeLoop(loop, label, () -> loop.getCondition() == null ? new BooleanValue(true) : interpreter.expressions.condition(loop.getCondition()),
                loop.getStatement(), () -> execute(loop.getIterationStatement()),
                () -> interpreter.deadCode.deadLoop(loop, loop.getInitializerStatement(), loop.getCondition()));
        state().retainLocals(outerVariables);
    }

    /**
     * Executes a loop that checks its condition before every iteration.
     * @param condition evaluates the condition.
     * @param update runs after every iteration.
     * @param neverRuns called if the body never runs.
     */
    private void executeLoop(@NotNull Node loop, @Nullable String label, @NotNull java.util.function.Supplier<BooleanValue> condition,
            @Nullable Expression body, @NotNull Runnable update, @NotNull Runnable neverRuns) {
        Iteration iteration = new Iteration(label);
        boolean[] bodyRuns = {false};
        interpreter.repeat(loop, start -> {
            BooleanValue[] value = new BooleanValue[1];
            State checked = interpreter.run(start, () -> value[0] = condition.get());
            iteration.end = null;
            if (checked == null) {
                return null;
            }
            boolean known = value[0].getInformation();
            if (!known || !value[0].getValue()) {
                iteration.end = checked.copy();
            }
            if (known && !value[0].getValue()) {
                return null;
            }
            bodyRuns[0] = true;
            return interpreter.run(iteration.run(checked, () -> execute(body)), update);
        });
        if (!bodyRuns[0]) {
            neverRuns.run();
        }
        interpreter.continueWith(iteration.end, iteration.broken);
    }

    private void executeDoWhile(@NotNull DoWhile loop, @Nullable String label) {
        visit(loop);
        Iteration iteration = new Iteration(label);
        interpreter.repeat(loop, start -> {
            State bodyEnd = iteration.run(start, () -> execute(loop.getStatement()));
            BooleanValue[] value = new BooleanValue[1];
            State checked = interpreter.run(bodyEnd, () -> value[0] = interpreter.expressions.condition(loop.getCondition()));
            iteration.end = null;
            if (checked == null) {
                return null;
            }
            boolean known = value[0].getInformation();
            if (!known || !value[0].getValue()) {
                iteration.end = checked.copy();
            }
            return known && !value[0].getValue() ? null : checked;
        });
        interpreter.continueWith(iteration.end, iteration.broken);
    }

    /**
     * Runs the body of a loop and collects the paths that leave it.
     */
    private final class Iteration {
        @Nullable
        private final String label;
        /**
         * The state when the condition is false.
         */
        @Nullable
        private State end;
        /**
         * The state after a break.
         */
        @Nullable
        private State broken;

        private Iteration(@Nullable String label) {
            this.label = label;
        }

        /**
         * @return the state at the end of the body or after a continue, null if neither is reached.
         */
        @Nullable
        private State run(@NotNull State start, @NotNull Runnable body) {
            State current = interpreter.state;
            interpreter.state = start;
            JumpTarget target = interpreter.enterJumpTarget(false);
            breakables.add(new Breakable(target, label, true, false));
            State bodyEnd;
            try {
                bodyEnd = interpreter.run(start, body);
            } finally {
                breakables.removeLast();
                interpreter.leaveJumpTarget(target);
                interpreter.state = current;
            }
            broken = Interpreter.joinStates(broken, target.arrived.get(new Jump(target, BREAK)));
            return Interpreter.joinStates(bodyEnd, target.arrived.get(new Jump(target, CONTINUE)));
        }
    }

    private void executeForEach(@NotNull ForEach loop, @Nullable String label) {
        visit(loop);
        IValue iterable = interpreter.expressions.evaluate(loop.getIterable());
        ReferenceValue collection = interpreter.expressions
                .dereference(iterable instanceof ReferenceValue reference ? reference : ReferenceValue.anything());
        Variable variable = loopVariable(loop);
        if (variable != null) {
            visit(variable);
        }
        String name = variable != null ? variable.getName().getLocalName() : loop.getVariable().getName().getLocalName();
        Type type = variable != null ? variable.getType() : null;
        Set<String> outerVariables = new HashSet<>(state().frame().locals.keySet());
        Iteration iteration = new Iteration(label);
        boolean[] bodyRuns = {false};
        // iterators of the program are called like any other method
        IterableKind kind = iterableKind(collection);
        push(kind == IterableKind.PROGRAM ? interpreter.calls.callWithoutArguments(loop, collection, "iterator") : collection);
        String watched = HeapObject.WATCHED + System.identityHashCode(loop);
        if (kind == IterableKind.LIBRARY) {
            changesOf(collection).forEach(id -> state().change(id).watch(watched));
        }
        interpreter.repeat(loop, start -> {
            BooleanValue[] hasNext = new BooleanValue[1];
            State next = interpreter.run(start, () -> {
                ReferenceValue source = (ReferenceValue) state().peek(0);
                hasNext[0] = kind == IterableKind.PROGRAM
                        ? interpreter.calls.callWithoutArguments(loop, source, "hasNext") instanceof BooleanValue b ? b : new BooleanValue()
                        : isEmpty(source) ? new BooleanValue(false) : new BooleanValue();
            });
            iteration.end = null;
            if (next == null) {
                return null;
            }
            boolean known = hasNext[0].getInformation();
            if (!known || !hasNext[0].getValue()) {
                iteration.end = next.copy();
            }
            if (known && !hasNext[0].getValue()) {
                return null;
            }
            bodyRuns[0] = true;
            State bound = interpreter.run(next, () -> {
                ReferenceValue source = (ReferenceValue) state().peek(0);
                if (kind == IterableKind.LIBRARY && isChanged(source, watched)) {
                    interpreter.mayThrow("java.util.ConcurrentModificationException");
                }
                IValue element = kind == IterableKind.PROGRAM ? interpreter.calls.callWithoutArguments(loop, source, "next")
                        : interpreter.readElement(source, null, type);
                IValue value = interpreter.convert(element, type);
                state().setLocal(name, value);
            });
            return bound == null ? null : iteration.run(bound, () -> execute(loop.getStatement()));
        });
        if (!bodyRuns[0]) {
            interpreter.deadCode.deadLoop(loop, loop.getIterable());
        }
        interpreter.continueWith(iteration.end, iteration.broken);
        state().pop();
        state().retainLocals(outerVariables);
    }

    /**
     * @return whether the loop body may have changed the collection it iterates over.
     */
    private boolean isChanged(@NotNull ReferenceValue collection, @NotNull String watched) {
        return changesOf(collection).stream().anyMatch(
                id -> !(state().get(id).fields.get(watched) instanceof BooleanValue changed) || !changed.getInformation() || changed.getValue());
    }

    /**
     * @return the collections whose changes make an iteration over the collection fail.
     */
    @NotNull
    private List<Integer> changesOf(@NotNull ReferenceValue collection) {
        return interpreter.library.withViewed(collection).getTargets().stream()
                .filter(id -> state().get(id) != null && !state().get(id).typeName.endsWith("[]")).toList();
    }

    @Nullable
    private static Variable loopVariable(@NotNull ForEach loop) {
        if (loop.getVariable() instanceof DeclarationStatement declaration) {
            return declaration.getDeclarations().stream().filter(Variable.class::isInstance).map(Variable.class::cast).findFirst().orElse(null);
        }
        return null;
    }

    private enum IterableKind {
        LIBRARY,
        PROGRAM
    }

    @NotNull
    private IterableKind iterableKind(@NotNull ReferenceValue collection) {
        boolean program = !collection.getTargets().isEmpty() && collection.getTargets().stream().allMatch(id -> {
            HeapObject object = state().get(id);
            return object != null && object.record != null && !interpreter.classes.findMethods(object.record, "iterator", null, List.of()).isEmpty();
        });
        return program && !collection.mayBeUnknownObject() ? IterableKind.PROGRAM : IterableKind.LIBRARY;
    }

    /**
     * @return whether the array or collection certainly has no elements.
     */
    private boolean isEmpty(@NotNull ReferenceValue collection) {
        if (collection.mayBeUnknownObject() || collection.mayBePlainValue() || collection.getTargets().isEmpty()) {
            return false;
        }
        return collection.getTargets().stream().allMatch(id -> {
            HeapObject object = state().get(id);
            return object != null && interpreter.expressions.lengthOf(object) instanceof INumberValue length && length.getInformation()
                    && length.getValue() == 0;
        });
    }

    // ------------------ Exceptions ------------------//

    private void executeTry(@NotNull Try statement) {
        visit(statement);
        Set<String> outerVariables = new HashSet<>(state().frame().locals.keySet());
        Runnable body = () -> executeResources(statement, 0);
        Runnable withCatches = statement.getCatchClauses().isEmpty() ? body : () -> executeWithCatches(body, statement.getCatchClauses());
        if (statement.getFinallyBlock() == null) {
            withCatches.run();
        } else {
            executeWithFinally(withCatches, () -> execute(statement.getFinallyBlock()));
        }
        state().retainLocals(outerVariables);
    }

    /**
     * Executes the try block inside of its resources, which are closed in reverse order.
     */
    private void executeResources(@NotNull Try statement, int index) {
        if (index >= statement.getResources().size()) {
            execute(statement.getTryBlock());
            return;
        }
        Expression resource = statement.getResources().get(index);
        IValue value;
        if (resource instanceof DeclarationStatement declaration) {
            execute(declaration);
            value = declaration.getDeclarations().isEmpty() ? ReferenceValue.anything()
                    : Objects.requireNonNullElse(state().getLocal(declaration.getDeclarations().getLast().getName().getLocalName()),
                            ReferenceValue.anything());
        } else {
            value = interpreter.expressions.evaluate(resource);
        }
        String name = "$resource" + index;      // every path that leaves the statement needs it
        state().setLocal(name, value);
        executeWithFinally(() -> executeResources(statement, index + 1), () -> {
            if (state().getLocal(name) instanceof ReferenceValue reference && !reference.isNull()) {
                interpreter.calls.callWithoutArguments(resource, reference.notNull(), "close");
            }
        });
    }

    private void executeWithCatches(@NotNull Runnable body, @NotNull List<CatchClause> clauses) {
        State start = state();
        ExceptionHandler handler = interpreter.enterExceptionHandler();
        State end;
        try {
            end = interpreter.run(start, body);
        } finally {
            interpreter.leaveExceptionHandler(handler);
        }
        State[] caught = new State[clauses.size()];
        for (Map.Entry<String, State> thrown : handler.thrown.entrySet()) {
            boolean certainlyCaught = false;
            for (int i = 0; i < clauses.size() && !certainlyCaught; i++) {
                Boolean catches = catches(clauses.get(i), thrown.getKey());
                if (!Boolean.FALSE.equals(catches)) {
                    caught[i] = Interpreter.joinStates(caught[i], thrown.getValue().copy());
                }
                certainlyCaught = Boolean.TRUE.equals(catches);
            }
            if (!certainlyCaught) {
                interpreter.raise(thrown.getKey(), thrown.getValue().result, thrown.getValue());
            }
        }
        for (int i = 0; i < caught.length; i++) {
            if (caught[i] == null) {
                continue;
            }
            CatchClause clause = clauses.get(i);
            State clauseEnd = interpreter.run(caught[i], () -> executeCatch(clause));
            end = Interpreter.joinStates(end, clauseEnd);
        }
        interpreter.continueWith(end);
    }

    private void executeCatch(@NotNull CatchClause clause) {
        visit(clause);
        IValue exception = interpreter.takeResult();
        if (clause.getParameter() != null) {
            state().setLocal(clause.getParameter().getName().getLocalName(), exception);
        }
        execute(clause.getBody());
    }

    /**
     * @return whether the clause catches exceptions of the type, null if this is not known.
     */
    @Nullable
    private Boolean catches(@NotNull CatchClause clause, @NotNull String exceptionType) {
        if (clause.getParameter() == null) {
            return true;
        }
        boolean possible = false;
        // catch (A | B e): the CPG may keep the alternatives only in the code
        for (String caughtType : caughtTypes(clause.getParameter())) {
            String localName = ClassHierarchy.localName(caughtType);
            if (localName.equals("Throwable")) {
                return true;
            }
            if (exceptionType.equals(Interpreter.UNKNOWN_EXCEPTION)) {
                possible = true;
                continue;
            }
            Boolean always = interpreter.classes.isSubtype(exceptionType, caughtType);
            if (Boolean.TRUE.equals(always)) {
                return true;
            }
            if (always == null || !Boolean.FALSE.equals(interpreter.classes.isSubtype(caughtType, exceptionType))) {
                possible = true;
            }
        }
        return possible ? null : Boolean.FALSE;
    }

    @NotNull
    private static List<String> caughtTypes(@NotNull Variable parameter) {
        String code = parameter.getCode();
        if (code != null && code.contains("|")) {
            List<String> types = new ArrayList<>();
            for (String part : code.split("\\|")) {
                types.add(part.trim().replace("final ", "").trim().split("\\s+")[0]);
            }
            return types;
        }
        return List.of(Types.name(parameter.getType()));
    }

    /**
     * Executes a body and then the finally block on every path that leaves it: normally, by an exception or by a jump.
     */
    private void executeWithFinally(@NotNull Runnable body, @NotNull Runnable finallyBlock) {
        ExceptionHandler handler = interpreter.enterExceptionHandler();
        JumpTarget target = interpreter.enterJumpTarget(true);
        State end;
        try {
            end = interpreter.run(state(), body);
        } finally {
            interpreter.leaveJumpTarget(target);
            interpreter.leaveExceptionHandler(handler);
        }
        for (Map.Entry<String, State> thrown : handler.thrown.entrySet()) {
            State after = runKeepingResult(thrown.getValue(), finallyBlock);
            if (after != null) {
                interpreter.raise(thrown.getKey(), after.result, after);
            }
        }
        for (Map.Entry<Jump, State> jump : target.arrived.entrySet()) {
            State after = runKeepingResult(jump.getValue(), finallyBlock);
            if (after != null) {
                interpreter.run(after, () -> interpreter.jump(jump.getKey()));
            }
        }
        interpreter.continueWith(end == null ? null : interpreter.run(end, finallyBlock));
    }

    /**
     * Runs code while the returned value or thrown exception of the path waits.
     */
    @Nullable
    private State runKeepingResult(@NotNull State start, @NotNull Runnable code) {
        boolean hasResult = start.result != null;
        return interpreter.run(start, () -> {
            push(hasResult ? interpreter.takeResult() : ReferenceValue.none());
            code.run();
            IValue result = state().pop();
            state().result = hasResult ? result : null;
        });
    }

}
