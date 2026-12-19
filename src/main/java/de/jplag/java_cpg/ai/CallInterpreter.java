package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.Constructor;
import de.fraunhofer.aisec.cpg.graph.declarations.EnumConstant;
import de.fraunhofer.aisec.cpg.graph.declarations.Enumeration;
import de.fraunhofer.aisec.cpg.graph.declarations.Field;
import de.fraunhofer.aisec.cpg.graph.declarations.Function;
import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.fraunhofer.aisec.cpg.graph.declarations.Parameter;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.expressions.Block;
import de.fraunhofer.aisec.cpg.graph.expressions.Call;
import de.fraunhofer.aisec.cpg.graph.expressions.Construction;
import de.fraunhofer.aisec.cpg.graph.expressions.Expression;
import de.fraunhofer.aisec.cpg.graph.expressions.Lambda;
import de.fraunhofer.aisec.cpg.graph.expressions.Literal;
import de.fraunhofer.aisec.cpg.graph.expressions.MemberAccess;
import de.fraunhofer.aisec.cpg.graph.expressions.MemberCall;
import de.fraunhofer.aisec.cpg.graph.expressions.New;
import de.fraunhofer.aisec.cpg.graph.expressions.ProblemExpression;
import de.fraunhofer.aisec.cpg.graph.expressions.Reference;
import de.fraunhofer.aisec.cpg.graph.expressions.UnaryOperator;
import de.fraunhofer.aisec.cpg.graph.types.PointerType;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.jplag.java_cpg.ai.variables.Type.TypeEnum;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Executes calls of methods, constructors and lambdas of the analyzed program, and the initialization of its classes.
 */
final class CallInterpreter {

    private static final String UNKNOWN_EXCEPTION = Interpreter.UNKNOWN_EXCEPTION;
    /**
     * Keys of hidden fields. They start with a character that no source field starts with here.
     */
    private static final String OUTER = "$outer:";
    private static final String LOCAL = "$local:";
    private static final String THIS = "$this";
    private static final String NAME = "$name";
    private static final String ORDINAL = "$ordinal";
    private static final String BOUND_RECEIVER = "$receiver";
    private static final String ARGUMENT = "$argument";
    /**
     * Static field: whether the static initializer threw an exception.
     */
    private static final String FAILED = "$failed";

    private static final Pattern METHOD_REFERENCE = Pattern.compile("(?s)^(.*)::\\s*(?:<.*>\\s*)?(\\w+)$");
    private static final Pattern WORD = Pattern.compile("\\w+");
    /**
     * Methods of functional interfaces that are not the abstract method.
     */
    private static final Set<String> FUNCTION_COMBINATORS = Set.of("andThen", "compose", "negate", "and", "or", "reversed", "thenComparing",
            "thenComparingInt", "thenComparingLong", "thenComparingDouble", "equals", "hashCode", "toString", "getClass", "notify", "notifyAll",
            "wait");

    private final Interpreter interpreter;
    private final ClassHierarchy classes;

    CallInterpreter(@NotNull Interpreter interpreter) {
        this.interpreter = interpreter;
        this.classes = interpreter.classes;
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

    /**
     * The values of the arguments of a call and, if known, the expressions they come from.
     */
    record Arguments(@NotNull List<IValue> values, @Nullable List<Expression> expressions) {
        static final Arguments NONE = new Arguments(List.of(), List.of());

        @Nullable
        Type typeOf(int index) {
            return expressions == null || index >= expressions.size() ? null : expressions.get(index).getType();
        }
    }

    // ------------------ Calls ------------------//

    /**
     * Evaluates the arguments from left to right.
     */
    @NotNull
    private Arguments evaluateArguments(@NotNull List<Expression> expressions) {
        List<Expression> arguments = new ArrayList<>(expressions);
        if (arguments.size() == 1 && arguments.getFirst() instanceof ProblemExpression problem && problem.getCode() == null
                && isEmptyArgumentList(problem)) {
            arguments.clear();
        }
        for (Expression argument : arguments) {
            push(interpreter.expressions.evaluate(argument));
        }
        return new Arguments(popAll(arguments.size()), arguments);
    }

    private static boolean isEmptyArgumentList(@NotNull ProblemExpression problem) {
        return problem.getAstParent() instanceof Node parent && parent.getCode() != null && parent.getCode().replaceAll("\\s", "").contains("()");
    }

    @NotNull
    private List<IValue> popAll(int count) {
        List<IValue> values = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            values.addFirst(state().pop());
        }
        return values;
    }

    @NotNull
    IValue evaluateCall(@NotNull Call call) {
        String name = call.getName().getLocalName();
        Function declared = call.getInvokes().stream().filter(classes::isKnown).findFirst().orElse(null);
        Expression base = call instanceof MemberCall memberCall ? memberCall.getBase() : null;
        if (base == null) {
            return callUnqualified(call, name, declared);
        }
        if (base instanceof Reference reference && !(base instanceof MemberAccess)) {
            String baseName = reference.getName().getLocalName();
            if (baseName.equals("this")) {
                return callUnqualified(call, name, declared);
            }
            if (baseName.equals("super")) {
                return callSuper(call, name, declared);
            }
        }
        if (isWrittenWithoutBase(call, name) && isMethodInScope(call, name, declared)) {
            return callUnqualified(call, name, declared);
        }
        String className = interpreter.expressions.classNameOf(base);
        if (className != null) {
            return callOnClass(call, className, name, declared);
        }
        if (base.getCode() != null && base.getCode().strip().matches("[\\w.]+\\.super")) {     // Interface.super.method()
            return callSuper(call, name, declared);
        }
        push(interpreter.expressions.evaluate(base));
        Arguments arguments = evaluateArguments(call.getArguments());
        IValue receiver = state().pop();
        return invoke(call, receiver, base.getType(), name, declared, arguments, call.getType());
    }

    /**
     * The CPG adds the class to calls of static methods. If a variable has the same name as the class, the call must not be
     * taken for a call on the variable.
     */
    private static boolean isWrittenWithoutBase(@NotNull Call call, @NotNull String name) {
        return call.getCode() != null && call.getCode().strip().matches("(?s)" + Pattern.quote(name) + "\\s*\\(.*");
    }

    private boolean isMethodInScope(@NotNull Call call, @NotNull String name, @Nullable Function declared) {
        for (Record context = state().frame().context; context != null; context = ClassHierarchy.enclosingRecord(context)) {
            if (!classes.findMethods(context, name, declared, call.getArguments()).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * A call like {@code method()}: a method of the current class or of an enclosing class.
     */
    @NotNull
    private IValue callUnqualified(@NotNull Call call, @NotNull String name, @Nullable Function declared) {
        Record context = state().frame().context;
        IValue instance = state().frame().thisReference;
        while (context != null) {
            List<Method> methods = classes.findMethods(context, name, declared, call.getArguments());
            Record enclosing = ClassHierarchy.enclosingRecord(context);
            if (!methods.isEmpty() || enclosing == null) {
                push(instance);
                Arguments arguments = evaluateArguments(call.getArguments());
                IValue receiver = state().pop();
                boolean hasNoInstance = receiver instanceof ReferenceValue reference && reference.isNone();   // see readStaticField
                if (!methods.isEmpty() && (hasNoInstance || methods.stream().allMatch(Method::isStatic))) {
                    return callStatic(call, methods, arguments);
                }
                return invoke(call, receiver, null, name, declared != null ? declared : single(methods), arguments, call.getType());
            }
            instance = outerInstance(instance, context);
            context = enclosing;
        }
        Arguments arguments = evaluateArguments(call.getArguments());
        return interpreter.library.callUnknown(call, name, arguments, call.getType());
    }

    @Nullable
    private static Method single(@NotNull List<Method> methods) {
        return methods.size() == 1 ? methods.getFirst() : null;
    }

    @NotNull
    private IValue callSuper(@NotNull Call call, @NotNull String name, @Nullable Function declared) {
        Arguments arguments = evaluateArguments(call.getArguments());
        Record context = state().frame().context;
        IValue instance = state().frame().thisReference;
        List<Method> methods = new ArrayList<>();
        if (context != null) {
            Record superclass = classes.superclass(context);
            if (superclass != null) {
                methods.addAll(classes.findMethods(superclass, name, declared, call.getArguments()));
            }
            for (Record supertype : methods.isEmpty() ? classes.directSupertypes(context) : List.<Record>of()) {
                methods.addAll(classes.findMethods(supertype, name, declared, call.getArguments()));
            }
        }
        methods.removeIf(method -> !ClassHierarchy.hasCode(method));
        if (methods.isEmpty()) {
            return interpreter.library.callInherited(call, (ReferenceValue) instance, name, arguments, call.getType());
        }
        return interpreter
                .alternatives(methods.stream().<Supplier<IValue>>map(method -> () -> runMethod(call, method, instance, arguments)).toList());
    }

    @NotNull
    private IValue callOnClass(@NotNull Call call, @NotNull String className, @NotNull String name, @Nullable Function declared) {
        Record record = classes.findRecord(className);
        Arguments arguments = evaluateArguments(call.getArguments());
        return callOnClass(call, className, record, name, declared, arguments, call.getType());
    }

    @NotNull
    private IValue callOnClass(@NotNull Object site, @NotNull String className, @Nullable Record record, @NotNull String name,
            @Nullable Function declared, @NotNull Arguments arguments, @Nullable Type type) {
        if (record == null) {
            return interpreter.library.callStatic(site, className, name, arguments, type);
        }
        List<Method> methods = classes.findMethods(record, name, declared, arguments.expressions());
        if (!methods.isEmpty()) {
            return callStatic(site, methods, arguments);
        }
        if (record instanceof Enumeration enumeration && !interpreter.singleMethod) {
            if (name.equals("values")) {
                return enumValues(site, enumeration);
            }
            if (name.equals("valueOf")) {
                return enumValueOf(enumeration, arguments);
            }
        }
        for (String supertype : classes.librarySupertypes(record)) {
            if (classes.findLibraryClass(supertype) != null) {
                return interpreter.library.callStatic(site, supertype, name, arguments, type);
            }
        }
        return interpreter.library.callUnknown(site, name, arguments, type);
    }

    @NotNull
    private IValue callStatic(@NotNull Object site, @NotNull List<Method> methods, @NotNull Arguments arguments) {
        return interpreter.alternatives(
                methods.stream().<Supplier<IValue>>map(method -> () -> runMethod(site, method, ReferenceValue.none(), arguments)).toList());
    }

    /**
     * Calls a method without arguments, e.g. iterator() of a for-each loop.
     */
    @NotNull
    IValue callWithoutArguments(@NotNull Object site, @NotNull IValue receiver, @NotNull String name) {
        return invoke(site, receiver, null, name, null, Arguments.NONE, null);
    }

    /**
     * Calls an instance method: every object the receiver can point to runs the method of its own class.
     * @param site the calling expression.
     * @param receiverType the static type of the receiver if known.
     * @param declared the method the CPG found.
     * @param type the static type of the result.
     */
    @NotNull
    IValue invoke(@NotNull Object site, @NotNull IValue receiver, @Nullable Type receiverType, @NotNull String name, @Nullable Function declared,
            @NotNull Arguments arguments, @Nullable Type type) {
        if (!(receiver instanceof ReferenceValue possibleReceiver)) {
            return interpreter.library.callOnPlainValue(site, receiver, receiverType, name, arguments, type);
        }
        ReferenceValue reference = interpreter.expressions.dereference(possibleReceiver);
        if (interpreter.singleMethod) {
            return interpreter.library.callUnknown(site, name, arguments, type);
        }
        Set<Integer> targets = new java.util.TreeSet<>(reference.getTargets());
        Record staticRecord = receiverType == null ? null : classes.findRecord(receiverType);
        if (reference.mayBeUnknownObject()) {
            for (int id : state().objects()) {
                HeapObject object = state().get(id);
                if (object.escaped && object.initialization == null && canReceive(object, staticRecord, name, arguments)) {
                    targets.add(id);
                }
            }
        }
        // objects that run the same method are handled together
        Map<Object, List<Integer>> targetsByMethod = new LinkedHashMap<>();
        Map<Object, List<Method>> methodsByKey = new IdentityHashMap<>();
        boolean foundMethod = false;
        for (int id : targets) {
            HeapObject object = state().get(id);
            if (object == null) {
                continue;
            }
            List<Method> methods = object.record == null ? List.of()
                    : classes.findMethods(object.record, name, declared, arguments.expressions()).stream().filter(ClassHierarchy::hasCode).toList();
            boolean overriddenInEnum = object.untranslatedBody != null && object.untranslatedBody.matches("(?s).*\\b" + name + "\\s*\\(.*");
            Object key = methods.isEmpty() || overriddenInEnum ? (Integer) id : methods.getFirst();
            targetsByMethod.computeIfAbsent(key, _ -> new ArrayList<>()).add(id);
            methodsByKey.put(key, methods);
            foundMethod |= !methods.isEmpty() || object.lambda != null;
        }
        List<Supplier<IValue>> alternatives = new ArrayList<>();
        targetsByMethod.forEach((key, ids) -> {
            ReferenceValue self = ReferenceValue.toAny(ids);
            List<Method> methods = methodsByKey.get(key);
            HeapObject object = state().get(ids.getFirst());
            if (object.untranslatedBody != null && key instanceof Integer) {
                alternatives.add(() -> interpreter.library.runUnknownCode(site, object.untranslatedBody, false, type));
            }
            for (Method method : methods) {
                alternatives.add(() -> runMethod(site, method, self, arguments));
            }
            if (!methods.isEmpty()) {
                return;
            }
            if (object.lambda != null) {
                alternatives.add(() -> callLambdaMethod(site, ids.getFirst(), name, declared, arguments, type));
            } else if (object.record != null) {
                alternatives.add(() -> callInheritedMethod(site, self, object, name, arguments, type));
            } else {
                alternatives.add(() -> interpreter.library.callOnObject(site, ids.getFirst(), name, arguments, type));
            }
        });
        if (reference.mayBeUnknownObject() || alternatives.isEmpty()) {
            if (!foundMethod && declared instanceof Method method && !method.isStatic()) {
                // an object that the analysis lost: any implementation can run
                for (Method candidate : classes.withOverrides(method)) {
                    if (ClassHierarchy.hasCode(candidate)) {
                        alternatives.add(() -> runMethod(site, candidate, ReferenceValue.anything().notNull(), arguments));
                    }
                }
            }
            String className = receiverType == null ? "" : Types.name(receiverType);
            alternatives.add(() -> interpreter.library.callOnUnknownObject(site, reference.withTargets(List.of()), className, name, arguments, type));
        } else if (reference.mayBePlainValue()) {
            alternatives.add(() -> interpreter.library.callOnUnknownValue(site, receiverType, name, arguments, type));
        }
        return interpreter.alternatives(alternatives);
    }

    private boolean canReceive(@NotNull HeapObject object, @Nullable Record staticRecord, @NotNull String name, @NotNull Arguments arguments) {
        if (object.lambda != null) {
            return staticRecord == null || ClassHierarchy.isInterface(staticRecord);
        }
        if (object.record == null) {
            return false;
        }
        if (staticRecord != null && !classes.isSubclass(object.record, staticRecord)) {
            return false;
        }
        return classes.findMethods(object.record, name, null, arguments.expressions()).stream().anyMatch(ClassHierarchy::hasCode);
    }

    /**
     * Calls a method that a class of the program inherits from a library class.
     */
    @NotNull
    private IValue callInheritedMethod(@NotNull Object site, @NotNull ReferenceValue self, @NotNull HeapObject object, @NotNull String name,
            @NotNull Arguments arguments, @Nullable Type type) {
        if (object.record instanceof Enumeration) {
            IValue ownOrdinal = object.fields.get(ORDINAL);
            switch (name) {
                case "name", "toString" -> {
                    return nameOf(object);
                }
                case "ordinal" -> {
                    return ownOrdinal == null ? Types.unknownPrimitive("int") : ownOrdinal;
                }
                case "compareTo" -> {
                    if (ownOrdinal != null && arguments.values().size() == 1 && arguments.values().getFirst() instanceof ReferenceValue other
                            && other.singleTarget() != null && state().get(other.singleTarget()) != null
                            && state().get(other.singleTarget()).fields.get(ORDINAL) != null) {
                        IValue otherOrdinal = state().get(other.singleTarget()).fields.get(ORDINAL);
                        return ExpressionInterpreter.withFallback(() -> ownOrdinal.binaryOperation("-", otherOrdinal),
                                () -> Types.unknownPrimitive("int"));
                    }
                    return Types.unknownPrimitive("int");
                }
                default -> {
                    // like the methods of other classes
                }
            }
        }
        if (object.record != null && ClassHierarchy.isRecordClass(object.record) && arguments.values().isEmpty()) {
            Field component = classes.findField(object.record, name);       // the generated accessor
            if (component != null && !ClassHierarchy.isStatic(component)) {
                return interpreter.readField(self, ExpressionInterpreter.fieldKey(component), component.getType());
            }
        }
        if (name.equals("equals") && arguments.values().size() == 1 && object.record != null && !ClassHierarchy.isRecordClass(object.record)
                && classes.librarySupertypes(object.record).stream().allMatch(CallInterpreter::hasIdentityEquals)) {
            if (!(arguments.values().getFirst() instanceof ReferenceValue other)) {
                return Value.valueFactory(false);
            }
            java.lang.Boolean same = interpreter.expressions.isSameObject(self, other);
            return same == null ? Types.unknownPrimitive("boolean") : Value.valueFactory((boolean) same);
        }
        return interpreter.library.callInherited(site, self, name, arguments, type);
    }

    private static boolean hasIdentityEquals(@NotNull String librarySupertype) {
        String name = ClassHierarchy.localName(librarySupertype);
        return Set.of("Object", "Enum", "Comparable", "Runnable", "Cloneable", "Serializable", "Iterable", "Iterator", "Thread").contains(name)
                || name.endsWith("Exception") || name.endsWith("Error");
    }

    @NotNull
    private static IValue nameOf(@NotNull HeapObject object) {
        return object.fields.get(NAME) instanceof IStringValue name ? name : unknownString();
    }

    @NotNull
    private static IValue unknownString() {
        return Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.STRING));
    }

    /**
     * @return the name of the enum constant, null if the object is none or several constants are possible.
     */
    @Nullable
    static String enumConstantName(@NotNull HeapObject object) {
        return object.fields.get(NAME) instanceof IStringValue name && name.getInformation() ? name.getValue() : null;
    }

    /**
     * Converts objects to a string: runs their toString methods.
     */
    @NotNull
    IValue callToString(@NotNull ReferenceValue reference) {
        IValue text = invoke(this, reference, null, "toString", null, Arguments.NONE, null);
        return text instanceof IStringValue ? text : unknownString();
    }

    // ------------------ Methods ------------------//

    /**
     * Runs the body of a method.
     */
    @NotNull
    IValue runMethod(@NotNull Object site, @NotNull Method method, @NotNull IValue self, @NotNull Arguments arguments) {
        Record owner = method.getAstParent() instanceof Record record ? record : method.getRecordDeclaration();
        interpreter.recorder.recordFirstLineVisited(method);
        for (Function overriding : method.getOverriddenBy()) {
            interpreter.recorder.recordFirstLineVisited(overriding);
        }
        if (interpreter.singleMethod || !ClassHierarchy.hasCode(method)) {
            return interpreter.library.callUnknown(site, method.getName().getLocalName(), withReceiver(self, arguments), method.getType());
        }
        boolean isInstance = self instanceof ReferenceValue reference && !reference.isNone();
        if (!method.isStatic() && !isInstance && !arguments.values().isEmpty() && arguments.values().getFirst() instanceof ReferenceValue first
                && arguments.values().size() == method.getParameters().size() + 1) {    // a method reference like Person::getName
            return invoke(site, first, null, method.getName().getLocalName(), method, withoutFirst(arguments), null);
        }
        IValue receiver = isInstance && !method.isStatic() ? self : ReferenceValue.none();
        if (method.isStatic() && owner != null) {
            push(receiver);
            arguments.values().forEach(this::push);
            ensureInitialized(owner);
            arguments = new Arguments(popAll(arguments.values().size()), arguments.expressions());
            receiver = state().pop();
        }
        Type returnType = returnType(method);
        State.Frame frame = bindParameters(site, owner, receiver, method.getParameters(), arguments);
        IValue result = runGuarded(method, () -> interpreter.runFrame(method, site, frame, () -> {
            interpreter.recorder.recordMethodEntered(method);
            interpreter.statements.execute(method.getBody());
        }));
        return Types.isVoid(returnType) ? ReferenceValue.anything() : interpreter.convert(result, returnType);
    }

    @Nullable
    private static Type returnType(@NotNull Function function) {
        return function.getReturnTypes().isEmpty() ? null : function.getReturnTypes().getFirst();
    }

    @NotNull
    private static Arguments withReceiver(@NotNull IValue self, @NotNull Arguments arguments) {
        List<IValue> values = new ArrayList<>(arguments.values());
        values.addFirst(self);
        return new Arguments(values, null);
    }

    @NotNull
    private static Arguments withoutFirst(@NotNull Arguments arguments) {
        return new Arguments(arguments.values().subList(1, arguments.values().size()), null);
    }

    /**
     * Runs a method; if the analysis fails inside of it and should go on, the method has unknown effects.
     */
    @NotNull
    private IValue runGuarded(@NotNull Function function, @NotNull Supplier<IValue> run) {
        if (!interpreter.continueOnError) {
            return run.get();
        }
        State before = state().copy();
        try {
            return run.get();
        } catch (PathEndException e) {
            throw e;
        } catch (RuntimeException | AssertionError | StackOverflowError _) {
            interpreter.state = before;
            interpreter.recorder.recordLinesVisited(function);
            interpreter.forgetHeap();
            interpreter.mayThrow(UNKNOWN_EXCEPTION);
            return ReferenceValue.anything();
        }
    }

    /**
     * Creates the frame of a call: the arguments converted to the parameter types.
     */
    @NotNull
    private State.Frame bindParameters(@NotNull Object site, @Nullable Record owner, @NotNull IValue self, @NotNull List<Parameter> parameters,
            @NotNull Arguments arguments) {
        List<IValue> values = new ArrayList<>(arguments.values());
        IValue receiver = self;
        if (!parameters.isEmpty() && parameters.getLast().isVariadic()) {
            int fixed = parameters.size() - 1;
            boolean passesArray = values.size() == parameters.size() && isArray(values.getLast(), arguments.typeOf(fixed));
            if (!passesArray && values.size() >= fixed) {
                Type arrayType = parameters.getLast().getType();
                Type elementType = arrayType instanceof PointerType pointer ? pointer.getElementType() : arrayType;
                push(receiver);
                values.subList(0, fixed).forEach(this::push);
                List<IValue> elements = values.subList(fixed, values.size()).stream().map(value -> interpreter.convert(value, elementType)).toList();
                ReferenceValue array = interpreter.expressions.newArray(site, elements, elementType);
                values = popAll(fixed);
                values.add(array);
                receiver = state().pop();
            }
        }
        State.Frame frame = new State.Frame(owner, receiver);
        for (int i = 0; i < parameters.size(); i++) {
            Parameter parameter = parameters.get(i);
            Type type = parameter.isVariadic() ? null : parameter.getType();
            IValue value = i < values.size() ? interpreter.convert(values.get(i), type) : Types.unknown(type);
            frame.locals.put(parameter.getName().getLocalName(), value);
            interpreter.visit(parameter);
        }
        return frame;
    }

    private boolean isArray(@NotNull IValue value, @Nullable Type type) {
        if (Types.isArray(type)) {
            return true;
        }
        return value instanceof ReferenceValue reference && (reference.isNull() || !reference.getTargets().isEmpty()
                && reference.getTargets().stream().map(state()::get).allMatch(object -> object != null && object.typeName.endsWith("[]")));
    }

    // ------------------ Lambdas ------------------//

    /**
     * Creates the object of a lambda or method reference with the variables it captures.
     */
    @NotNull
    IValue evaluateLambda(@NotNull Lambda lambda) {
        HeapObject object = HeapObject.ofLambda(lambda);
        Matcher reference = METHOD_REFERENCE.matcher(lambda.getCode() == null ? "" : lambda.getCode().strip());
        if (reference.matches() && boundReceiver(lambda) instanceof Expression receiver) {
            object.fields.put(BOUND_RECEIVER, interpreter.expressions.dereference(interpreter.expressions.evaluate(receiver)));
        }
        object.fields.put(THIS, state().frame().thisReference);
        captureLocals(object, lambda.getCode());
        return interpreter.allocate(lambda, "lambda", object);
    }

    /**
     * @return the object of a method reference like list::add, null if it names a class.
     */
    @Nullable
    private Expression boundReceiver(@NotNull Lambda lambda) {
        Function function = lambda.getFunction();
        if (function == null || !(findCall(function.getBody()) instanceof MemberCall call) || call.getBase() == null) {
            return null;
        }
        Expression base = call.getBase();
        if (base instanceof Reference reference && Set.of("this", "super").contains(reference.getName().getLocalName())) {
            return null;
        }
        return interpreter.expressions.classNameOf(base) == null ? base : null;
    }

    @Nullable
    private static Call findCall(@Nullable Node body) {
        return switch (body) {
            case Call call -> call;
            case Block block when !block.getStatements().isEmpty() -> findCall(block.getStatements().getFirst());
            case de.fraunhofer.aisec.cpg.graph.expressions.Return statement when !statement.getReturnValues().isEmpty() -> findCall(
                    statement.getReturnValue());
            case null, default -> null;
        };
    }

    private void captureLocals(@NotNull HeapObject object, @Nullable String code) {
        Set<String> names = new HashSet<>();
        if (code != null) {
            Matcher matcher = WORD.matcher(code);
            while (matcher.find()) {
                names.add(matcher.group());
            }
        }
        state().frame().locals.forEach((name, value) -> {
            if (code == null || names.contains(name)) {
                object.fields.put(LOCAL + name, value);
            }
        });
    }

    @NotNull
    private IValue callLambdaMethod(@NotNull Object site, int id, @NotNull String name, @Nullable Function declared, @NotNull Arguments arguments,
            @Nullable Type type) {
        if (declared instanceof Method method && ClassHierarchy.hasCode(method)) {      // a default method of the interface
            return runMethod(site, method, ReferenceValue.to(id), arguments);
        }
        if (declared == null && FUNCTION_COMBINATORS.contains(name)) {
            return interpreter.library.callInherited(site, ReferenceValue.to(id), name, arguments, type);
        }
        return runLambda(site, id, arguments);
    }

    /**
     * Runs the body of a lambda.
     */
    @NotNull
    IValue runLambda(@NotNull Object site, int id, @NotNull Arguments arguments) {
        HeapObject object = state().get(id);
        Lambda lambda = object.lambda;
        Function function = lambda.getFunction();
        Matcher reference = METHOD_REFERENCE.matcher(lambda.getCode() == null ? "" : lambda.getCode().strip());
        Record owner = ClassHierarchy.enclosingRecord(lambda);
        if (function == null || interpreter.singleMethod) {
            return interpreter.library.callUnknown(site, "lambda", arguments, null);
        }
        if (reference.matches()) {
            State.Frame frame = new State.Frame(owner, object.fields.getOrDefault(THIS, ReferenceValue.anything()));
            storeArguments(frame, arguments);
            if (object.fields.get(BOUND_RECEIVER) instanceof IValue receiver) {
                frame.locals.put(BOUND_RECEIVER, receiver);
            }
            return interpreter.runFrame(lambda, site, frame, () -> interpreter
                    .returnValue(runMethodReference(lambda, reference.group(1).strip(), reference.group(2), loadArguments(arguments), owner)));
        }
        State.Frame frame = bindParameters(site, owner, object.fields.getOrDefault(THIS, ReferenceValue.anything()), function.getParameters(),
                new Arguments(arguments.values(), null));
        object.fields.forEach((key, value) -> {
            if (key.startsWith(LOCAL)) {
                frame.locals.putIfAbsent(key.substring(LOCAL.length()), value);
            }
        });
        return runGuarded(function, () -> interpreter.runFrame(lambda, site, frame, () -> {
            if (isStatement(function.getBody())) {
                interpreter.statements.execute((Expression) function.getBody());
            } else {
                interpreter.returnValue(interpreter.expressions.evaluate((Expression) function.getBody()));
            }
        }));
    }

    private static boolean isStatement(@Nullable Node body) {
        return body == null || body instanceof Block || body instanceof de.fraunhofer.aisec.cpg.graph.expressions.Return
                || body instanceof de.fraunhofer.aisec.cpg.graph.expressions.Throw;
    }

    @NotNull
    private IValue runMethodReference(@NotNull Lambda lambda, @NotNull String qualifier, @NotNull String name, @NotNull Arguments arguments,
            @Nullable Record owner) {
        interpreter.visit(lambda);
        Call call = findCall(lambda.getFunction().getBody());
        Type type = call == null ? null : call.getType();
        Arguments untyped = new Arguments(arguments.values(), null);
        IValue boundReceiver = state().getLocal(BOUND_RECEIVER);
        if (boundReceiver != null) {
            return invoke(lambda, boundReceiver, null, name, knownFunction(call), untyped, type);
        }
        if (name.equals("new")) {
            if (qualifier.endsWith("]")) {
                return ReferenceValue.anything().notNull();
            }
            return construct(lambda, classes.findRecord(qualifier), ClassHierarchy.withoutGenerics(qualifier), null, untyped, null);
        }
        IValue self = state().frame().thisReference;
        if (qualifier.equals("this")) {
            return invoke(lambda, self, null, name, knownFunction(call), untyped, type);
        }
        if (qualifier.equals("super")) {
            Record superclass = owner == null ? null : classes.superclass(owner);
            List<Method> methods = superclass == null ? List.of() : classes.findMethods(superclass, name, null, null);
            if (!methods.isEmpty()) {
                return interpreter
                        .alternatives(methods.stream().<Supplier<IValue>>map(method -> () -> runMethod(lambda, method, self, untyped)).toList());
            }
            return interpreter.library.callUnknown(lambda, name, untyped, type);
        }
        Record record = classes.findRecord(qualifier);
        if (record == null) {
            return interpreter.library.callMethodReference(lambda, qualifier, name, untyped, type);
        }
        List<Method> methods = classes.findMethods(record, name, null, null).stream()
                .filter(method -> method.isStatic() ? method.getParameters().size() == arguments.values().size()
                        : method.getParameters().size() + 1 == arguments.values().size())
                .toList();
        if (!methods.isEmpty() && methods.stream().allMatch(Method::isStatic)) {
            return callStatic(lambda, methods, untyped);
        }
        if (arguments.values().isEmpty()) {
            return callOnClass(lambda, qualifier, record, name, null, untyped, type);
        }
        return invoke(lambda, arguments.values().getFirst(), null, name, methods.isEmpty() ? null : methods.getFirst(), withoutFirst(untyped), type);
    }

    @Nullable
    private Function knownFunction(@Nullable Call call) {
        return call == null ? null : call.getInvokes().stream().filter(classes::isKnown).findFirst().orElse(null);
    }

    // ------------------ Enclosing instances and captured variables ------------------//

    /**
     * @return the enclosing instance of an instance of an inner class.
     */
    @NotNull
    IValue outerInstance(@NotNull IValue instance, @NotNull Record record) {
        return ClassHierarchy.isStaticClass(record) ? ReferenceValue.none()
                : joinOfField(instance, OUTER + record.getName(), ReferenceValue.anything().notNull());
    }

    /**
     * @return the variable of an enclosing method that the object captured, null if it captured none with this name.
     */
    @Nullable
    IValue capturedVariable(@NotNull IValue instance, @NotNull String name) {
        return joinOfField(instance, LOCAL + name, null);
    }

    private IValue joinOfField(@NotNull IValue instance, @NotNull String key, @Nullable IValue missing) {
        if (!(instance instanceof ReferenceValue reference)) {
            return missing;
        }
        IValue result = null;
        for (int id : reference.getTargets()) {
            HeapObject object = state().get(id);
            IValue value = object == null ? null : object.fields.get(key);
            if (value != null) {
                result = result == null ? value : ValueJoin.join(result, value);
            }
        }
        return result == null ? missing : result;
    }

    /**
     * @return the value of {@code Name.this}.
     */
    @NotNull
    IValue enclosingInstance(@NotNull String className) {
        Record context = state().frame().context;
        IValue instance = state().frame().thisReference;
        while (context != null) {
            if (context.getName().getLocalName().equals(ClassHierarchy.localName(className))) {
                return instance;
            }
            instance = outerInstance(instance, context);
            context = ClassHierarchy.enclosingRecord(context);
        }
        return ReferenceValue.anything().notNull();
    }

    /**
     * @return the instance of the class around {@code record} for a new instance of it that is created here.
     */
    @NotNull
    private IValue enclosingInstanceFor(@NotNull Record record) {
        Record enclosing = ClassHierarchy.enclosingRecord(record);
        Record context = state().frame().context;
        IValue instance = state().frame().thisReference;
        while (context != null && enclosing != null) {
            // during super(...) the new object itself is not the enclosing instance
            if (classes.isSubclass(context, enclosing) && !classes.isSubclass(context, record)) {
                return instance;
            }
            instance = outerInstance(instance, context);
            context = ClassHierarchy.enclosingRecord(context);
        }
        return ReferenceValue.anything().notNull();
    }

    // ------------------ Constructors ------------------//

    @NotNull
    IValue evaluateConstruction(@NotNull Construction construction) {
        Record anonymous = construction.getAnonymousClass();
        Type type = construction.getType();
        Node instantiated = construction.getInstantiates();
        Record record = anonymous;
        if (record == null) {
            record = instantiated instanceof Record known && classes.getRecords().contains(known) ? known : classes.findRecord(type);
        }
        String code = construction.getAstParent() instanceof New parent ? parent.getCode() : construction.getCode();
        if (code != null && code.strip().matches("(?s)[^(]*[\\w)\\]]\\s*\\.\\s*new\\s.*")) {
            // outer.new Inner(): the CPG loses the expression of the outer object
            interpreter.library.runUnknownCode(construction, code.substring(0, code.indexOf("new")), false, null);
        }
        Arguments arguments = evaluateArguments(construction.getArguments());
        Function constructor = construction.getConstructor();
        return construct(construction, record, Types.name(type), classes.isKnown(constructor) ? (Constructor) constructor : null, arguments, type);
    }

    /**
     * Creates an object and runs its constructor.
     * @param record the class, null for a library class.
     * @param typeName the name of the class.
     * @param constructor the constructor the CPG found.
     */
    @NotNull
    IValue construct(@NotNull Object site, @Nullable Record record, @NotNull String typeName, @Nullable Constructor constructor,
            @NotNull Arguments arguments, @Nullable Type type) {
        if (record == null) {
            return interpreter.library.construct(site, typeName, arguments, type);
        }
        interpreter.recorder.recordFirstLineVisited(record);
        arguments.values().forEach(this::push);
        ensureInitialized(record);
        HeapObject object = newInstance(record);
        push(interpreter.allocate(site, record.getName().toString(), object));
        ReferenceValue self = (ReferenceValue) state().pop();
        Arguments current = new Arguments(popAll(arguments.values().size()), arguments.expressions());
        if (interpreter.singleMethod) {
            interpreter.library.callUnknown(site, "new", current, null);
            return self;
        }
        push(self);
        runConstructor(site, record, constructor, self, current);
        return state().pop();
    }

    /**
     * @return an object of the class whose fields have their default values.
     */
    @NotNull
    private HeapObject newInstance(@NotNull Record record) {
        HeapObject object = HeapObject.instanceOf(record);
        if (interpreter.singleMethod) {
            return object;      // the constructor is not analyzed: all fields are unknown
        }
        for (Record current : classes.withSupertypes(record)) {
            for (Field field : current.getFields()) {
                if (!field.isInferred() && !ClassHierarchy.isSyntheticOuter(field) && !ClassHierarchy.isStatic(field)) {
                    object.fields.put(ExpressionInterpreter.fieldKey(field), Types.defaultValue(field.getType()));
                }
            }
        }
        if (record.getAstParent() instanceof Expression || isLocalOrAnonymous(record)) {
            captureLocals(object, record.getCode());
        }
        return object;
    }

    private static boolean isLocalOrAnonymous(@NotNull Record record) {
        Node parent = record.getAstParent();
        return !(parent == null || parent instanceof Record || parent instanceof de.fraunhofer.aisec.cpg.graph.declarations.Namespace
                || parent instanceof de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit);
    }

    /**
     * Runs a constructor on an object: the constructor of the superclass, the initializers of the fields and then the body.
     * @param known the constructor if it is known which one is called.
     */
    private void runConstructor(@NotNull Object site, @NotNull Record record, @Nullable Constructor known, @NotNull IValue self,
            @NotNull Arguments arguments) {
        List<Constructor> constructors = constructorsFor(record, known, arguments);
        if (!ClassHierarchy.isStaticClass(record)) {
            setHiddenField(self, OUTER + record.getName(), enclosingInstanceFor(record));
        }
        if (constructors.isEmpty()) {       // an implicit constructor
            State.Frame frame = new State.Frame(record, self);
            storeArguments(frame, arguments);
            interpreter.runFrame(record, site, frame, () -> {
                Arguments superArguments = loadArguments(arguments);
                if (ClassHierarchy.isRecordClass(record)) {
                    assignComponents(record, superArguments);
                } else {
                    runSuperConstructor(record, record, superArguments, null);
                }
                runFieldInitializers(record, false);
            });
            return;
        }
        interpreter.alternatives(constructors.stream().<Supplier<IValue>>map(constructor -> () -> {
            runConstructorBody(site, record, constructor, self, arguments);
            return ReferenceValue.none();
        }).toList());
    }

    /**
     * Keeps arguments in the frame: the body can be executed again with other values after a recursive call.
     */
    private static void storeArguments(@NotNull State.Frame frame, @NotNull Arguments arguments) {
        for (int i = 0; i < arguments.values().size(); i++) {
            frame.locals.put(ARGUMENT + i, arguments.values().get(i));
        }
    }

    @NotNull
    private Arguments loadArguments(@NotNull Arguments original) {
        List<IValue> values = new ArrayList<>();
        for (int i = 0; i < original.values().size(); i++) {
            values.add(state().getLocal(ARGUMENT + i));
        }
        return new Arguments(values, original.expressions());
    }

    @NotNull
    private List<Constructor> constructorsFor(@NotNull Record record, @Nullable Constructor known, @NotNull Arguments arguments) {
        if (record.getAstParent() instanceof Construction) {
            return List.of();       // anonymous classes have no constructors, the arguments are for the superclass
        }
        List<Constructor> candidates = record.getConstructors().stream()
                .filter(constructor -> !constructor.isInferred() && constructor.getBody() != null).toList();
        boolean isRecord = ClassHierarchy.isRecordClass(record);
        List<Constructor> fitting = candidates.stream()
                .filter(constructor -> isRecord && isCompactConstructor(constructor) ? arguments.values().size() == components(record).size()
                        : acceptsCount(constructor, arguments.values().size()))
                .toList();
        if (fitting.isEmpty()) {
            return isRecord ? List.of() : candidates;       // a record has an implicit canonical constructor
        }
        List<Constructor> matching = classes.selectOverload(fitting, arguments.expressions());
        if (matching.size() != 1 && known != null && fitting.contains(known)) {
            return List.of(known);
        }
        return matching.isEmpty() ? fitting : matching;
    }

    private static boolean acceptsCount(@NotNull Function function, int count) {
        List<Parameter> parameters = function.getParameters();
        return parameters.size() == count || !parameters.isEmpty() && parameters.getLast().isVariadic() && count >= parameters.size() - 1;
    }

    private void setHiddenField(@NotNull IValue self, @NotNull String key, @NotNull IValue value) {
        if (self instanceof ReferenceValue reference) {
            for (int id : reference.getTargets()) {
                if (state().get(id) != null) {
                    state().change(id).fields.merge(key, value, ValueJoin::join);
                }
            }
        }
    }

    private void runConstructorBody(@NotNull Object site, @NotNull Record record, @NotNull Constructor constructor, @NotNull IValue self,
            @NotNull Arguments arguments) {
        interpreter.recorder.recordFirstLineVisited(constructor);
        boolean isRecord = ClassHierarchy.isRecordClass(record);
        boolean compact = isRecord && isCompactConstructor(constructor);
        State.Frame frame = compact ? compactConstructorFrame(record, self, arguments)
                : bindParameters(site, record, self, constructor.getParameters(), arguments);
        runGuarded(constructor, () -> interpreter.runFrame(constructor, site, frame, () -> {
            interpreter.recorder.recordMethodEntered(constructor);
            interpreter.visit(constructor);
            List<Expression> statements = constructor.getBody() instanceof Block block ? new ArrayList<>(block.getStatements())
                    : new ArrayList<>(List.of((Expression) constructor.getBody()));
            statements.removeIf(statement -> isRecord && isGenerated(statement));
            Construction explicit = !statements.isEmpty() && statements.getFirst() instanceof Construction first && isConstructorCall(first) ? first
                    : null;
            if (explicit != null) {
                statements.removeFirst();
                interpreter.visit(explicit);
            }
            if (explicit != null && callsOwnConstructor(explicit, record)) {
                Arguments own = evaluateArguments(explicit.getArguments());
                Function target = explicit.getConstructor();
                runConstructor(explicit, record, target != constructor && classes.isKnown(target) ? (Constructor) target : null,
                        state().frame().thisReference, own);
            } else {
                Arguments superArguments = explicit == null ? Arguments.NONE : evaluateArguments(explicit.getArguments());
                if (!isRecord) {
                    Function target = explicit == null ? null : explicit.getConstructor();
                    runSuperConstructor(explicit == null ? constructor : explicit, record, superArguments,
                            classes.isKnown(target) ? (Constructor) target : null);
                }
                runFieldInitializers(record, false);
            }
            statements.forEach(interpreter.statements::execute);
            interpreter.visit(constructor.getBody());
            if (compact) {
                assignComponents(record, null);
            }
        }));
    }

    private static boolean isConstructorCall(@NotNull Construction construction) {
        return !(construction.getAstParent() instanceof New);
    }

    private static boolean callsOwnConstructor(@NotNull Construction explicit, @NotNull Record record) {
        String code = explicit.getCode();
        return code != null ? code.strip().startsWith("this") : explicit.getInstantiates() == record;
    }

    private void runSuperConstructor(@NotNull Object site, @NotNull Record record, @NotNull Arguments arguments, @Nullable Constructor constructor) {
        IValue self = state().frame().thisReference;
        Record superclass = classes.superclass(record);
        if (superclass != null) {
            runConstructor(site, superclass, constructor, self, arguments);
            return;
        }
        for (Type supertype : record.getSuperClasses()) {
            if (classes.findRecord(supertype) == null) {
                interpreter.library.runLibraryConstructor(site, Types.name(supertype), (ReferenceValue) self, arguments);
            }
        }
    }

    /**
     * Runs the initializers of the fields and the initializer blocks in source order.
     */
    private void runFieldInitializers(@NotNull Record record, boolean isStatic) {
        List<Node> members = new ArrayList<>();
        for (Field field : record.getFields()) {
            if (!field.isInferred() && !ClassHierarchy.isSyntheticOuter(field) && ClassHierarchy.isStatic(field) == isStatic) {
                members.add(field);
            }
        }
        for (Expression statement : record.getStatements()) {
            if (statement instanceof Block block && isStaticBlock(block, record) == isStatic) {
                members.add(block);
            }
        }
        members.sort(java.util.Comparator.comparingLong(CallInterpreter::position));
        for (Node member : members) {
            interpreter.visit(member);
            if (member instanceof Block block) {
                interpreter.statements.execute(block);
            } else if (member instanceof Field field && field.getInitializer() != null) {
                IValue value = interpreter.expressions.evaluateAs(field.getInitializer(), field.getType());
                ReferenceValue owner = isStatic ? ReferenceValue.to(interpreter.staticId(record)) : (ReferenceValue) state().frame().thisReference;
                interpreter.writeField(owner, ExpressionInterpreter.fieldKey(field), value);
            }
        }
    }

    private static long position(@NotNull Node node) {
        return node.getLocation() == null ? Long.MAX_VALUE
                : node.getLocation().getRegion().startLine * 100_000L + node.getLocation().getRegion().startColumn;
    }

    /**
     * The CPG does not distinguish static initializer blocks from instance initializer blocks.
     */
    private static boolean isStaticBlock(@NotNull Block block, @NotNull Record record) {
        if (block.getCode() != null && block.getCode().strip().startsWith("static")) {
            return true;
        }
        if (block.getLocation() == null || record.getLocation() == null || record.getCode() == null) {
            return false;
        }
        // the text in front of the block in the code of the class
        var start = record.getLocation().getRegion();
        var region = block.getLocation().getRegion();
        String[] lines = record.getCode().split("\n", -1);
        int line = region.startLine - start.startLine;
        if (line < 0 || line >= lines.length) {
            return false;
        }
        int column = region.startColumn - 1 - (line == 0 ? start.startColumn - 1 : 0);
        StringBuilder before = new StringBuilder(lines[line].substring(0, Math.clamp(column, 0, lines[line].length())));
        for (int i = line - 1; i >= 0 && before.toString().isBlank(); i--) {
            before.insert(0, lines[i] + " ");
        }
        return before.toString().stripTrailing().endsWith("static");
    }

    // ------------------ Records ------------------//

    /**
     * @return whether the CPG generated the statement.
     */
    private static boolean isGenerated(@NotNull Expression statement) {
        return !(statement instanceof Construction) && (statement.getLocation() == null || statement.isImplicit());
    }

    private static boolean isCompactConstructor(@NotNull Constructor constructor) {
        String code = constructor.getCode();
        if (code == null) {
            return true;
        }
        int parenthesis = code.indexOf('(');
        int brace = code.indexOf('{');
        return parenthesis < 0 || brace >= 0 && brace < parenthesis;
    }

    @NotNull
    private static List<Field> components(@NotNull Record record) {
        return record.getFields().stream()
                .filter(field -> !field.isInferred() && !ClassHierarchy.isStatic(field) && !ClassHierarchy.isSyntheticOuter(field)).toList();
    }

    @NotNull
    private State.Frame compactConstructorFrame(@NotNull Record record, @NotNull IValue self, @NotNull Arguments arguments) {
        State.Frame frame = new State.Frame(record, self);
        List<Field> components = components(record);
        for (int i = 0; i < components.size(); i++) {
            Type type = components.get(i).getType();
            IValue value = i < arguments.values().size() && arguments.values().size() == components.size()
                    ? interpreter.convert(arguments.values().get(i), type)
                    : Types.unknown(type);
            frame.locals.put(components.get(i).getName().getLocalName(), value);
        }
        return frame;
    }

    /**
     * Assigns the components of a record.
     * @param arguments the values, null to take the local variables of a compact constructor.
     */
    private void assignComponents(@NotNull Record record, @Nullable Arguments arguments) {
        List<Field> components = components(record);
        for (int i = 0; i < components.size(); i++) {
            Field component = components.get(i);
            IValue value;
            if (arguments == null) {
                value = state().getLocal(component.getName().getLocalName());
            } else {
                value = arguments.values().size() == components.size() ? interpreter.convert(arguments.values().get(i), component.getType())
                        : Types.unknown(component.getType());
            }
            interpreter.writeField((ReferenceValue) state().frame().thisReference, ExpressionInterpreter.fieldKey(component),
                    value == null ? Types.unknown(component.getType()) : value);
        }
    }

    // ------------------ Static fields ------------------//

    /**
     * Reads a static field. Also used for instance fields in code without an instance: Java does not compile this, but the
     * CPG accepts it.
     */
    @NotNull
    IValue readStaticField(@NotNull Record owner, @NotNull Field field) {
        interpreter.visit(field);
        if (isConstant(field)) {
            return interpreter.expressions.evaluateAs(field.getInitializer(), field.getType());
        }
        ensureInitialized(owner);
        int id = interpreter.staticId(owner);
        String key = ExpressionInterpreter.fieldKey(field);
        if (!ClassHierarchy.isStatic(field) && !interpreter.singleMethod && !state().get(id).fields.containsKey(key)) {
            IValue value = field.getInitializer() == null ? Types.defaultValue(field.getType())
                    : interpreter.expressions.evaluateAs(field.getInitializer(), field.getType());
            state().change(id).fields.put(key, value);
        }
        return interpreter.readField(ReferenceValue.to(id), key, field.getType());
    }

    /**
     * @return whether the compiler replaces the field by its value: reading it does not initialize the class.
     */
    private static boolean isConstant(@NotNull Field field) {
        boolean isFinal = field.getModifiers().contains("final")
                || field.getAstParent() instanceof Record record && ClassHierarchy.isInterface(record);
        if (!isFinal || Types.primitiveName(field.getType()) == null && !Types.isString(field.getType())) {
            return false;
        }
        Expression initializer = field.getInitializer();
        return initializer instanceof Literal<?> literal && literal.getValue() != null || initializer instanceof UnaryOperator operator
                && "-".equals(operator.getOperatorCode()) && operator.getInput() instanceof Literal<?>;
    }

    @NotNull
    IValue readEnumConstant(@NotNull Record owner, @NotNull EnumConstant constant) {
        interpreter.visit(constant);
        if (interpreter.singleMethod) {
            return ReferenceValue.anything().notNull();
        }
        ensureInitialized(owner);
        return interpreter.readField(ReferenceValue.to(interpreter.staticId(owner)), constantKey(owner, constant), null);
    }

    @NotNull
    private static String constantKey(@NotNull Record owner, @NotNull EnumConstant constant) {
        return "$constant:" + owner.getName() + "." + constant.getName().getLocalName();
    }

    /**
     * Runs the static initializer of the class if it did not run before. If this is not known, it runs or not.
     */
    void ensureInitialized(@NotNull Record record) {
        int id = interpreter.staticId(record);
        HeapObject object = state().get(id);
        if (object != null && object.initialization == HeapObject.Initialization.DONE) {
            checkInitializationSucceeded(object);
            return;
        }
        interpreter.recorder.recordFirstLineVisited(record);
        State initialized = null;
        if (object != null) {
            initialized = state().copy();
            State current = initialized;
            interpreter.run(current, () -> state().change(id).initialization = HeapObject.Initialization.DONE);
        }
        State[] failed = new State[1];
        State fresh = interpreter.run(object == null ? state() : state().copy(), () -> failed[0] = runStaticInitializer(record, id));
        raiseInitializationError(id, failed[0]);
        interpreter.continueWith(initialized, fresh);
    }

    private void checkInitializationSucceeded(@NotNull HeapObject statics) {
        if (statics.fields.get(FAILED) instanceof BooleanValue failed) {
            if (failed.getInformation() && failed.getValue()) {
                throw interpreter.throwException("java.lang.NoClassDefFoundError", null);
            }
            if (!failed.getInformation()) {
                interpreter.mayThrow("java.lang.NoClassDefFoundError");
            }
        }
    }

    private void raiseInitializationError(int id, @Nullable State failed) {
        if (failed != null) {
            interpreter.run(failed, () -> state().change(id).fields.put(FAILED, new BooleanValue(true)));
            interpreter.raise("java.lang.ExceptionInInitializerError", null, failed);
        }
    }

    /**
     * @return the state where the initializer threw an exception, null if it does not throw.
     */
    @Nullable
    private State runStaticInitializer(@NotNull Record record, int id) {
        HeapObject statics = HeapObject.instanceOf(record);
        statics.initialization = HeapObject.Initialization.DONE;    // recursive uses see the default values
        statics.escaped = interpreter.singleMethod;
        statics.fields.put(FAILED, new BooleanValue(false));
        if (!interpreter.singleMethod) {
            for (Field field : record.getFields()) {
                if (!field.isInferred() && !ClassHierarchy.isSyntheticOuter(field) && ClassHierarchy.isStatic(field)) {
                    statics.fields.put(ExpressionInterpreter.fieldKey(field), Types.defaultValue(field.getType()));
                }
            }
        }
        state().put(id, statics);
        if (interpreter.singleMethod) {
            return null;
        }
        Record superclass = classes.superclass(record);
        Interpreter.ExceptionHandler handler = interpreter.enterExceptionHandler();
        State end;
        try {
            end = interpreter.run(state(), () -> {
                if (superclass != null) {
                    ensureInitialized(superclass);
                }
                // the class is initialized once: its objects have the same names wherever this happens
                interpreter.inRootContext(() -> interpreter.runFrame(statics(record), record, new State.Frame(record, ReferenceValue.none()), () -> {
                    if (record instanceof Enumeration enumeration) {
                        createEnumConstants(enumeration);
                    }
                    runFieldInitializers(record, true);
                }));
            });
        } finally {
            interpreter.leaveExceptionHandler(handler);
        }
        State failed = Interpreter.joinStates(handler.thrown.values().toArray(State[]::new));
        if (end == null) {
            raiseInitializationError(id, failed);
            throw PathEndException.INSTANCE;
        }
        interpreter.state = end;
        return failed;
    }

    private final Map<Record, Object> staticInitializers = new IdentityHashMap<>();

    @NotNull
    private Object statics(@NotNull Record record) {
        return staticInitializers.computeIfAbsent(record, _ -> new Object());
    }

    // ------------------ Enums ------------------//

    private void createEnumConstants(@NotNull Enumeration enumeration) {
        int ordinal = 0;
        for (EnumConstant constant : enumeration.getEntries()) {
            interpreter.visit(constant);
            HeapObject object = newInstance(enumeration);
            object.fields.put(NAME, Value.valueFactory(constant.getName().getLocalName()));
            object.fields.put(ORDINAL, Value.valueFactory(ordinal++));
            object.untranslatedBody = bodyOf(constant);
            ReferenceValue self = interpreter.allocate(constant, "constant", object);
            interpreter.writeField(ReferenceValue.to(interpreter.staticId(enumeration)), constantKey(enumeration, constant), self);
            Construction construction = constant.getInitializer() instanceof Construction known ? known
                    : constant.getInitializer() instanceof New expression && expression.getInitializer() instanceof Construction inner ? inner : null;
            push(self);
            Arguments arguments = construction == null ? Arguments.NONE : evaluateArguments(construction.getArguments());
            Function constructor = construction == null ? null : construction.getConstructor();
            ReferenceValue current = (ReferenceValue) state().pop();
            runConstructor(constant, enumeration, classes.isKnown(constructor) ? (Constructor) constructor : null, current, arguments);
            if (object.untranslatedBody != null) {
                // initializers in the body run now, its methods later
                interpreter.library.runUnknownCode(constant, object.untranslatedBody, false, null);
            }
        }
    }

    /**
     * @return the source of the class body of the constant, null without body.
     */
    @Nullable
    private static String bodyOf(@NotNull EnumConstant constant) {
        String code = constant.getCode();
        if (code == null) {
            return null;
        }
        int depth = 0;
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (c == '{' && depth == 0) {
                return code.substring(i);
            }
        }
        return null;
    }

    @NotNull
    private List<IValue> constantsOf(@NotNull Enumeration enumeration) {
        ensureInitialized(enumeration);
        ReferenceValue statics = ReferenceValue.to(interpreter.staticId(enumeration));
        return enumeration.getEntries().stream().map(constant -> interpreter.readField(statics, constantKey(enumeration, constant), null)).toList();
    }

    @NotNull
    private IValue enumValues(@NotNull Object site, @NotNull Enumeration enumeration) {
        ReferenceValue array = interpreter.expressions.newArray(site, constantsOf(enumeration), null);
        enumeration.getEntries().forEach(interpreter::visit);
        return array;
    }

    @NotNull
    private IValue enumValueOf(@NotNull Enumeration enumeration, @NotNull Arguments arguments) {
        IValue name = arguments.values().isEmpty() ? unknownString() : arguments.values().getLast();
        List<IValue> constants = constantsOf(enumeration);
        if (name instanceof IStringValue text && text.getInformation() && text.getValue() != null) {
            for (int i = 0; i < constants.size(); i++) {
                if (enumeration.getEntries().get(i).getName().getLocalName().equals(text.getValue())) {
                    return constants.get(i);
                }
            }
            throw interpreter.throwException("java.lang.IllegalArgumentException", null);
        }
        interpreter.mayThrow("java.lang.IllegalArgumentException");
        interpreter.mayThrow("java.lang.NullPointerException");
        IValue any = ReferenceValue.none();
        for (IValue constant : constants) {
            any = ValueJoin.join(any, constant);
        }
        if (constants.isEmpty()) {
            throw PathEndException.INSTANCE;
        }
        return any;
    }

}
