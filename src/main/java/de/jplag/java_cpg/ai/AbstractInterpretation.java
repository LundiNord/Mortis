package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.fraunhofer.aisec.cpg.graph.AstNode;
import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.fraunhofer.aisec.cpg.graph.declarations.Parameter;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit;
import de.fraunhofer.aisec.cpg.helpers.SubgraphWalker;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.Variable;
import de.jplag.java_cpg.ai.variables.VariableName;
import de.jplag.java_cpg.ai.variables.VariableStore;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;

/**
 * Abstract Interpretation engine for Java programs: the entry point of the analysis. It finds the main method and runs
 * it with an {@link Interpreter}, which executes the abstract syntax tree on sets of possible values.
 * @author ujiqk
 * @version 1.0
 */
public class AbstractInterpretation {

    private static final Logger logger = LoggerFactory.getLogger(AbstractInterpretation.class);
    private static boolean continueOnError = false;
    /**
     * Recorder for visited lines to detect dead methods/classes later.
     */
    private final VisitedLinesRecorder visitedLinesRecorder;
    private final boolean removeDeadCode;
    /**
     * The final values of the fields of the main class and its instances.
     */
    @NotNull
    private final VariableStore variables = new VariableStore();

    /**
     * @param visitedLinesRecorder Recorder for visited lines to detect dead methods/classes later.
     * @param removeDeadCode Whether dead code should be removed after the interpretation.
     */
    public AbstractInterpretation(VisitedLinesRecorder visitedLinesRecorder, boolean removeDeadCode) {
        this.visitedLinesRecorder = visitedLinesRecorder;
        this.removeDeadCode = removeDeadCode;
    }

    /**
     * Analyzes the program that starts in a file. If the file has several main methods, each of them may be started.
     * @param tud TranslationUnit graph node representing the file with the main method.
     * @throws CpgErrorException if the file has no main method, e.g. because it is not valid Java.
     */
    public void runMain(@NotNull TranslationUnit tud) {
        if (!runMains(List.of(tud))) {
            throw new CpgErrorException("No class with a static main method found in " + tud.getName()
                    + (findRecords(tud).isEmpty() ? ": it contains no classes or is not valid Java" : ""));
        }
    }

    /**
     * Analyzes the programs that start in the files. Every main method may be started, so only code that none of them
     * executes is dead. Dead code is removed after all of them were analyzed.
     * @param files the files of the program.
     * @return whether there is a main method. If not, nothing was analyzed.
     */
    public boolean runMains(@NotNull List<TranslationUnit> files) {
        Map<Record, Method> mainMethods = new LinkedHashMap<>();
        for (TranslationUnit file : files) {
            for (Record record : findRecords(file)) {
                findMainMethod(record).ifPresent(main -> mainMethods.put(record, main));
            }
        }
        if (mainMethods.isEmpty()) {
            return false;
        }
        ClassHierarchy classes = new ClassHierarchy(files.getFirst());
        Map<Record, State> ends = new LinkedHashMap<>();
        try {
            mainMethods.forEach((mainClass, main) -> ends.put(mainClass, runProgram(classes, mainClass, main)));
        } catch (RuntimeException | AssertionError | StackOverflowError e) {
            if (!continueOnError) {
                throw e;
            }
            logger.warn("The analysis of the program failed, its methods are analyzed independently", e);
            ends.clear();
            runEveryMethod(classes);
        }
        mainMethods.keySet().forEach(mainClass -> exportFields(mainClass, ends.get(mainClass)));
        // remove the code detected as dead that no execution reached
        visitedLinesRecorder.applyRemovals();
        return true;
    }

    /**
     * @return the state at the end of the program: of the main method, or if it never ends normally where it ends with an
     * exception; null if it never ends.
     */
    @Nullable
    private State runProgram(@NotNull ClassHierarchy classes, @NotNull Record mainClass, @NotNull Method main) {
        Interpreter interpreter = new Interpreter(classes, visitedLinesRecorder, removeDeadCode, false);
        Interpreter.ExceptionHandler uncaught = interpreter.enterExceptionHandler();
        State end = interpreter.run(new State(), () -> {
            interpreter.calls.ensureInitialized(mainClass);
            ReferenceValue arguments = interpreter.allocate(main, "arguments",
                    HeapObject.ofLibrary("java.lang.String[]", Value.getNewArayValue(new Type(Type.TypeEnum.STRING)), ReferenceValue.none()));
            List<IValue> values = main.getParameters().isEmpty() ? List.of() : List.of(arguments);
            interpreter.calls.runMethod(main, main, ReferenceValue.none(), new CallInterpreter.Arguments(values, null));
        });
        interpreter.leaveExceptionHandler(uncaught);
        return end != null ? end : Interpreter.joinStates(uncaught.thrown.values().toArray(State[]::new));
    }

    /**
     * Replaces the analysis of a whole program after an error: every method may be called, with any values.
     */
    private void runEveryMethod(@NotNull ClassHierarchy classes) {
        for (Record record : classes.getRecords()) {
            visitedLinesRecorder.recordFirstLineVisited(record);
            record.getFields().forEach(visitedLinesRecorder::recordCodeVisited);
        }
        // the failed analysis may have found dead code in lambdas, which are not executed when single methods are analyzed
        classes.getLambdas().forEach(visitedLinesRecorder::recordCodeVisited);
        classes.getMethodsWithBody().forEach(method -> runMethod(classes, method));
    }

    /**
     * @return the classes of the file, also nested ones.
     */
    @NotNull
    private static List<Record> findRecords(@NotNull TranslationUnit file) {
        List<Record> records = new ArrayList<>();
        for (AstNode node : SubgraphWalker.INSTANCE.flattenAST(file, _ -> Boolean.FALSE)) {
            if (node instanceof Record record && !record.isInferred() && records.stream().noneMatch(r -> r == record)) {
                records.add(record);
            }
        }
        return records;
    }

    /**
     * @return the method that the java command starts: main(String[]), or if the class does not have it main().
     */
    @NotNull
    private static Optional<Method> findMainMethod(@NotNull Record record) {
        List<Method> candidates = record.getMethods().stream()
                .filter(method -> method.getName().getLocalName().equals("main") && method.isStatic() && method.hasBody()).toList();
        return candidates.stream().filter(AbstractInterpretation::takesArguments).findFirst()
                .or(() -> candidates.stream().filter(method -> method.getParameters().isEmpty()).findFirst());
    }

    private static boolean takesArguments(@NotNull Method main) {
        // not compared with String[]: the type can also be written as "String args[]" or "String... args"
        return main.getParameters().size() == 1 && main.getParameters().getFirst().getType().getName().getLocalName().startsWith("String");
    }

    /**
     * Analyzes one method on its own: its object and parameters are unknown, the methods it calls are not analyzed.
     * @param method a method with a body.
     */
    public void runSingleMethod(@NotNull Method method) {
        runMethod(new ClassHierarchy(method), method);
        visitedLinesRecorder.applyRemovals();
    }

    private void runMethod(@NotNull ClassHierarchy classes, @NotNull Method method) {
        try {
            interpretMethod(classes, method);
        } catch (RuntimeException | AssertionError | StackOverflowError e) {
            if (!continueOnError) {
                throw e;
            }
            logger.warn("The analysis of the method {} failed, all of its code counts as executed", method.getName(), e);
            visitedLinesRecorder.recordMethodEntered(method);
            visitedLinesRecorder.recordCodeVisited(method);
        }
    }

    private void interpretMethod(@NotNull ClassHierarchy classes, @NotNull Method method) {
        Interpreter interpreter = new Interpreter(classes, visitedLinesRecorder, removeDeadCode, true);
        Record owner = method.getRecordDeclaration();
        Interpreter.ExceptionHandler uncaught = interpreter.enterExceptionHandler();
        interpreter.run(new State(), () -> {
            visitedLinesRecorder.recordFirstLineVisited(method);
            visitedLinesRecorder.recordMethodEntered(method);
            // on every path: else a path that does not use a class would not count as one with unknown static fields
            interpreter.classes.getRecords().forEach(interpreter.calls::ensureInitialized);
            IValue self = ReferenceValue.none();
            if (owner != null && !method.isStatic()) {
                self = interpreter.allocate(method, "this", HeapObject.instanceOf(owner));
            }
            State.Frame frame = new State.Frame(owner, self);
            for (Parameter parameter : method.getParameters()) {
                frame.locals.put(parameter.getName().getLocalName(),
                        parameter.isVariadic() ? ReferenceValue.anything() : Types.unknown(parameter.getType()));
            }
            interpreter.runFrame(method, method, frame, () -> interpreter.statements.execute(method.getBody()));
        });
        interpreter.leaveExceptionHandler(uncaught);
    }

    private void exportFields(@NotNull Record mainClass, @Nullable State end) {
        Map<String, IValue> fields = new HashMap<>();
        if (end != null) {
            for (int id : end.objects()) {
                HeapObject object = end.get(id);
                if (object.record == mainClass) {
                    object.fields.forEach((key, value) -> fields.merge(ClassHierarchy.localName(key), value, ValueJoin::join));
                }
            }
        }
        JavaObject main = new JavaObject(new Type(Type.TypeEnum.OBJECT, mainClass.getName().toString()));
        fields.forEach(
                (name, value) -> main.setField(new Variable(new VariableName(name), value instanceof ReferenceValue ? new VoidValue() : value)));
        variables.addVariable(new Variable(new VariableName(mainClass.getName().toString()), main));
    }

    /**
     * @return the final values of the fields of the main class, as fields of one object with the name of the class.
     */
    @NotNull
    @TestOnly
    protected VariableStore getVariables() {
        return variables;
    }

    /**
     * Whether the analysis goes on if it fails with an error. It then analyzes every method on its own, and if this also
     * fails for a method, all code of the method counts as executed. The result is less precise, but live code is still not
     * reported as dead.
     * @param continueOnError whether to continue on error or not
     */
    public static void setContinueOnError(boolean continueOnError) {
        AbstractInterpretation.continueOnError = continueOnError;
    }

}
