package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;

import de.fraunhofer.aisec.cpg.graph.declarations.Declaration;
import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.fraunhofer.aisec.cpg.graph.declarations.Namespace;
import de.fraunhofer.aisec.cpg.graph.declarations.Parameter;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit;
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
     * Starts the abstract interpretation by running the main method.
     * @param tud TranslationUnit graph node representing the whole program.
     * @throws CpgErrorException if the number of classes or namespaces is unexpected.
     */
    public void runMain(@NotNull TranslationUnit tud) {
        Record mainClass = findMainClass(tud);
        Interpreter interpreter = new Interpreter(new ClassHierarchy(tud), visitedLinesRecorder, removeDeadCode, false, continueOnError);
        Interpreter.ExceptionHandler uncaught = interpreter.enterExceptionHandler();
        State end = interpreter.run(new State(), () -> {
            interpreter.calls.ensureInitialized(mainClass);
            for (Method method : mainClass.getMethods()) {
                if (method.getName().getLocalName().equals("main") && method.isStatic() && method.hasBody()) {
                    ReferenceValue arguments = interpreter.allocate(method, "arguments",
                            HeapObject.ofLibrary("java.lang.String[]", Value.getNewArayValue(new Type(Type.TypeEnum.STRING)), ReferenceValue.none()));
                    List<IValue> values = method.getParameters().isEmpty() ? List.of() : List.of(arguments);
                    interpreter.calls.runMethod(method, method, ReferenceValue.none(), new CallInterpreter.Arguments(values, null));
                }
            }
        });
        interpreter.leaveExceptionHandler(uncaught);
        exportFields(mainClass, end != null ? end : Interpreter.joinStates(uncaught.thrown.values().toArray(State[]::new)));
        // remove the code detected as dead that no execution reached
        visitedLinesRecorder.applyRemovals();
    }

    @NotNull
    private static Record findMainClass(@NotNull TranslationUnit tud) {
        List<Declaration> declarations = new ArrayList<>();
        List<Declaration> workList = new ArrayList<>(tud.getDeclarations());
        while (!workList.isEmpty()) {
            Declaration declaration = workList.removeFirst();
            declarations.add(declaration);
            if (declaration instanceof Namespace namespace) {
                workList.addAll(namespace.getDeclarations());
            }
        }
        declarations = declarations.stream().distinct().toList();
        if (declarations.stream().filter(x -> x.getClass().equals(Namespace.class)).count() == 1) {
            // Code in a package
            return declarations.stream().filter(Namespace.class::isInstance).map(Namespace.class::cast).findFirst()
                    .flatMap(namespace -> namespace.getDeclarations().stream().filter(Record.class::isInstance).map(Record.class::cast)
                            .filter(AbstractInterpretation::hasMainMethod).findFirst())
                    .orElseThrow(() -> new CpgErrorException("No Record with public static main method found in translation unit"));
        }
        List<Record> records = declarations.stream().filter(Record.class::isInstance).map(Record.class::cast).toList();
        if (records.isEmpty()) {
            throw new CpgErrorException("Unexpected number of classes or namespaces in translation unit generated by cpg"
                    + declarations.stream().map(Declaration::getClass).map(Class::getName).toList());
        }
        List<Record> mainClasses = records.stream().filter(AbstractInterpretation::hasMainMethod).toList();
        if (mainClasses.isEmpty()) {
            throw new CpgErrorException("No Record with public static main method found in translation unit");
        }
        if (mainClasses.size() > 1) {
            throw new CpgErrorException("Multiple RecordDeclarations with public static main method found in translation unit");
        }
        return mainClasses.getFirst();
    }

    private static boolean hasMainMethod(@NotNull Record record) {
        return record.getMethods().stream().anyMatch(m -> m.getName().getLocalName().equals("main") && m.isStatic() && m.hasBody());
    }

    /**
     * Analyzes one method on its own: its object and parameters are unknown, the methods it calls are not analyzed.
     * @param method a method with a body.
     */
    public void runSingleMethod(@NotNull Method method) {
        Interpreter interpreter = new Interpreter(new ClassHierarchy(method), visitedLinesRecorder, removeDeadCode, true, continueOnError);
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
        visitedLinesRecorder.applyRemovals();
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
     * If set to true, the abstract interpretation engine will continue execution even if it encounters an error during
     * execution. This can lead to more imprecise results, but can be useful to still get some results even if the cpg is
     * not perfect.
     * @param continueOnError whether to continue on error or not
     */
    public static void setContinueOnError(boolean continueOnError) {
        AbstractInterpretation.continueOnError = continueOnError;
    }

}
