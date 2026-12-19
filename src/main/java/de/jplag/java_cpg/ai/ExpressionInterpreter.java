package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.EnumConstant;
import de.fraunhofer.aisec.cpg.graph.declarations.Field;
import de.fraunhofer.aisec.cpg.graph.declarations.Parameter;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.declarations.Variable;
import de.fraunhofer.aisec.cpg.graph.expressions.ArrayConstruction;
import de.fraunhofer.aisec.cpg.graph.expressions.Assign;
import de.fraunhofer.aisec.cpg.graph.expressions.BinaryOperator;
import de.fraunhofer.aisec.cpg.graph.expressions.Call;
import de.fraunhofer.aisec.cpg.graph.expressions.Cast;
import de.fraunhofer.aisec.cpg.graph.expressions.Conditional;
import de.fraunhofer.aisec.cpg.graph.expressions.Construction;
import de.fraunhofer.aisec.cpg.graph.expressions.Expression;
import de.fraunhofer.aisec.cpg.graph.expressions.ExpressionList;
import de.fraunhofer.aisec.cpg.graph.expressions.InitializerList;
import de.fraunhofer.aisec.cpg.graph.expressions.Lambda;
import de.fraunhofer.aisec.cpg.graph.expressions.Literal;
import de.fraunhofer.aisec.cpg.graph.expressions.MemberAccess;
import de.fraunhofer.aisec.cpg.graph.expressions.New;
import de.fraunhofer.aisec.cpg.graph.expressions.ProblemExpression;
import de.fraunhofer.aisec.cpg.graph.expressions.Reference;
import de.fraunhofer.aisec.cpg.graph.expressions.ShortCircuitOperator;
import de.fraunhofer.aisec.cpg.graph.expressions.Subscription;
import de.fraunhofer.aisec.cpg.graph.expressions.UnaryOperator;
import de.fraunhofer.aisec.cpg.graph.types.HasType;
import de.fraunhofer.aisec.cpg.graph.types.PointerType;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.jplag.java_cpg.ai.variables.Type.TypeEnum;
import de.jplag.java_cpg.ai.variables.objects.ISpecialObject;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IJavaObject;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.arrays.IJavaArray;
import de.jplag.java_cpg.ai.variables.values.arrays.JavaArray;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Evaluates expressions. While a part of an expression is evaluated, the values of the parts before it are stored on
 * the operand stack of the {@link State}: the evaluation can rename objects and split or join paths.
 */
final class ExpressionInterpreter {

    private static final String NULL_POINTER_EXCEPTION = "java.lang.NullPointerException";
    private static final Set<String> COMPARISONS = Set.of("<", "<=", ">", ">=", "==", "!=");
    private static final Pattern TYPE_PATTERN = Pattern
            .compile("(?s)\\binstanceof\\s+(?:final\\s+)?([\\w.]+(?:\\s*<.*>)?(?:\\s*\\[\\s*])*)\\s*(\\w+)?\\s*\\)*\\s*$");

    private final Interpreter interpreter;

    ExpressionInterpreter(@NotNull Interpreter interpreter) {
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

    /**
     * Evaluates an expression and converts the value to a type, e.g. of the variable it is assigned to.
     */
    @NotNull
    IValue evaluateAs(@NotNull Expression expression, @Nullable Type type) {
        if (expression instanceof InitializerList list) {
            return evaluateArrayInitializer(list, type);
        }
        if (expression instanceof ArrayConstruction construction) {
            return evaluateArrayConstruction(construction, type);
        }
        return interpreter.convert(evaluate(expression), type);
    }

    @NotNull
    IValue evaluate(@Nullable Expression expression) {
        if (expression == null) {
            return ReferenceValue.anything();
        }
        interpreter.visit(expression);
        return switch (expression) {
            case Literal<?> literal -> evaluateLiteral(literal);
            case MemberAccess _,Reference _,Subscription _ -> evaluatePlace(expression);
            case Assign assign -> evaluateAssign(assign);
            case ShortCircuitOperator operator -> evaluateShortCircuit(operator);
            case BinaryOperator operator -> evaluateBinary(operator);
            case UnaryOperator operator -> evaluateUnary(operator);
            case Conditional conditional -> evaluateConditional(conditional);
            case Cast cast -> evaluateCast(cast);
            case Construction construction -> interpreter.calls.evaluateConstruction(construction);
            case New newExpression -> evaluateNew(newExpression);
            case ArrayConstruction construction -> evaluateArrayConstruction(construction, null);
            case InitializerList list -> evaluateArrayInitializer(list, list.getType());
            case Lambda lambda -> interpreter.calls.evaluateLambda(lambda);
            case ProblemExpression problem -> {
                interpreter.library.runUntranslatedCode(problem);
                yield ReferenceValue.anything();
            }
            case Call call -> interpreter.calls.evaluateCall(call);
            case ExpressionList list -> {
                IValue last = ReferenceValue.anything();
                for (Expression part : list.getExpressions()) {
                    last = evaluate(part);
                }
                yield last;
            }
            default -> ReferenceValue.anything();   // e.g. a class literal
        };
    }

    @NotNull
    private static IValue evaluateLiteral(@NotNull Literal<?> literal) {
        Object value = literal.getValue();
        if (value == null) {
            return ReferenceValue.nullReference();
        }
        if (!(value instanceof String || value instanceof Number || value instanceof Boolean || value instanceof Character)) {
            return Types.unknown(literal.getType());
        }
        if (value instanceof Short || value instanceof Byte) {
            value = ((Number) value).intValue();
        }
        IValue result = value instanceof Integer || value instanceof Long || value instanceof Double || value instanceof Float
                || value instanceof String || value instanceof Boolean || value instanceof Character ? Value.valueFactory(value)
                        : Types.unknown(literal.getType());
        String primitive = Types.primitiveName(literal.getType());
        return primitive == null ? result : Value.convertToPrimitive(result, primitive);
    }

    @NotNull
    private IValue evaluateNew(@NotNull New expression) {
        if (expression.getInitializer() == null) {
            return ReferenceValue.anything().notNull();
        }
        return evaluate(expression.getInitializer());
    }

    /**
     * Evaluates a condition.
     */
    @NotNull
    BooleanValue condition(@Nullable Expression expression) {
        IValue value = evaluate(expression);
        return (BooleanValue) interpreter.convertToPrimitive(value, "boolean");
    }

    // ------------------ Null checks ------------------//

    /**
     * Java uses the reference here: if it is null the path ends with an exception.
     * @return the reference without null.
     */
    @NotNull
    ReferenceValue dereference(@NotNull IValue value) {
        if (!(value instanceof ReferenceValue reference)) {
            return ReferenceValue.anything().notNull();
        }
        if (reference.isNull()) {
            throw interpreter.throwException(NULL_POINTER_EXCEPTION, null);
        }
        if (reference.mayBeNull()) {
            interpreter.mayThrow(NULL_POINTER_EXCEPTION);
        }
        return reference.notNull();
    }

    /**
     * Like {@link #dereference} for strings.
     */
    void dereferenceString(@NotNull IStringValue string) {
        Boolean isNull = Value.nullness(string);
        if (Boolean.TRUE.equals(isNull)) {
            throw interpreter.throwException(NULL_POINTER_EXCEPTION, null);
        }
        if (isNull == null) {
            interpreter.mayThrow(NULL_POINTER_EXCEPTION);
        }
    }

    // ------------------ Places: variables, fields, array elements ------------------//

    /**
     * A variable that can be read and written. The object of a field and the array and index of an element are on the
     * operand stack.
     */
    private sealed interface Place {
        /**
         * @return the number of operands the place has on the stack.
         */
        default int operandCount() {
            return 0;
        }
    }

    private record Local(@NotNull String name) implements Place {
    }

    private record InstanceField(@NotNull String key, @Nullable Type type) implements Place {
        @Override
        public int operandCount() {
            return 1;
        }
    }

    private record StaticField(@NotNull Record owner, @NotNull Field field) implements Place {
    }

    private record Constant(@NotNull Record owner, @NotNull EnumConstant constant) implements Place {
    }

    private record ArrayLength() implements Place {
        @Override
        public int operandCount() {
            return 1;
        }
    }

    private record Element(@Nullable Type type) implements Place {
        @Override
        public int operandCount() {
            return 2;
        }
    }

    /**
     * A value that can only be read, e.g. this, a captured variable or a constant of a library class.
     */
    private record ReadOnly(@NotNull IValue value) implements Place {
    }

    @NotNull
    static String fieldKey(@NotNull Field field) {
        return field.getAstParent() instanceof Record record ? record.getName() + "." + field.getName().getLocalName() : field.getName().toString();
    }

    @NotNull
    private IValue evaluatePlace(@NotNull Expression expression) {
        Place place = resolve(expression);
        IValue value = read(place);
        drop(place);
        if (expression instanceof HasType typed && !(place instanceof ReadOnly)) {
            Type type = typed.getType();
            // values that are not known get the kind of the static type
            if (Types.primitiveName(type) != null || value instanceof VoidValue) {
                return interpreter.convert(value, type);
            }
        }
        return value;
    }

    private void drop(@NotNull Place place) {
        for (int i = 0; i < place.operandCount(); i++) {
            state().pop();
        }
    }

    @NotNull
    private Place resolve(@NotNull Expression expression) {
        return switch (expression) {
            case Subscription subscription -> {
                push(evaluate(subscription.getArrayExpression()));
                IValue index = interpreter.convertToPrimitive(evaluate(subscription.getSubscriptExpression()), "int");
                push(index);
                yield new Element(subscription.getType());
            }
            case MemberAccess access -> resolveMember(access);
            case Reference reference -> resolveReference(reference);
            case Cast cast -> resolve(cast.getExpression());
            default -> new ReadOnly(evaluate(expression));
        };
    }

    @NotNull
    private Place resolveReference(@NotNull Reference reference) {
        String name = reference.getName().getLocalName();
        if (name.equals("this") || name.equals("super")) {
            return new ReadOnly(state().frame().thisReference);
        }
        if (ClassHierarchy.isSyntheticOuter(reference)) {     // Outer.this
            return new ReadOnly(interpreter.calls.enclosingInstance(name.substring("this$".length())));
        }
        if (reference.getName().getParent() != null) {
            Place obscured = resolveObscured(reference);
            if (obscured != null) {
                return obscured;
            }
            Place place = resolveStatic(reference, reference.getName().getParent().toString(), name);
            if (place != null) {
                return place;
            }
        }
        Place place = resolveName(reference, name);
        return place != null ? place : new ReadOnly(Types.unknown(reference.getType()));
    }

    /**
     * Resolves a name like {@code box.length} where the CPG takes {@code box} for a class although there is a variable of
     * the same name: in Java the variable wins.
     * @return null if the name does not start with a variable.
     */
    @Nullable
    private Place resolveObscured(@NotNull Reference reference) {
        String[] names = reference.getCode() == null ? new String[0] : reference.getCode().strip().split("\\s*\\.\\s*");
        if (names.length < 2 || !names[0].matches("[\\w$]+") || names[0].equals("this") || names[0].equals("super")) {
            return null;
        }
        Place place = resolveName(names[0], false, false);
        for (int i = 1; i < names.length && place != null; i++) {
            IValue object = read(place);
            drop(place);
            place = resolveMemberOf(object, names[i], null, i == names.length - 1 ? reference.getType() : null);
        }
        return place;
    }

    /**
     * Resolves a static field, e.g. Main.count or Integer.MAX_VALUE.
     * @return null if the class has no such field.
     */
    @Nullable
    private Place resolveStatic(@NotNull Expression expression, @NotNull String className, @NotNull String name) {
        Record owner = null;
        if (expression instanceof Reference reference && reference.getRefersTo() instanceof Field field && !field.isInferred()
                && field.getAstParent() instanceof Record record) {
            owner = record;
        }
        if (owner == null) {
            owner = interpreter.classes.findRecord(className);
        }
        if (owner == null) {
            IValue value = interpreter.library.readStaticField(className, name, expression instanceof HasType typed ? typed.getType() : null);
            return value == null ? null : new ReadOnly(value);
        }
        EnumConstant constant = ClassHierarchy.findEnumConstant(owner, name);
        if (constant != null) {
            return new Constant(owner, constant);
        }
        Field field = interpreter.classes.findField(owner, name);
        if (field != null && ClassHierarchy.isStatic(field)) {
            return new StaticField((Record) field.getAstParent(), field);
        }
        return null;
    }

    /**
     * Resolves a simple name like Java: local variables, then the members of the class and the variables its instance
     * captured, then the same for the enclosing classes.
     * @return null if there is no such variable.
     */
    @Nullable
    private Place resolveName(@NotNull Reference reference, @NotNull String name) {
        boolean isField = reference.getRefersTo() instanceof Field field && !field.isInferred() || reference.getRefersTo() instanceof EnumConstant;
        boolean isVariable = !(reference.getRefersTo() instanceof Field)
                && (reference.getRefersTo() instanceof Variable || reference.getRefersTo() instanceof Parameter);
        return resolveName(name, isField, isVariable);
    }

    @Nullable
    private Place resolveName(@NotNull String name, boolean isField, boolean isVariable) {
        if (!isField && state().getLocal(name) != null) {
            return new Local(name);
        }
        Record context = state().frame().context;
        IValue instance = state().frame().thisReference;
        while (context != null) {
            if (!isVariable) {
                EnumConstant constant = ClassHierarchy.findEnumConstant(context, name);
                if (constant != null) {
                    return new Constant(context, constant);
                }
                Field field = interpreter.classes.findField(context, name);
                if (field != null) {
                    if (ClassHierarchy.isStatic(field) || hasNoInstance(instance)) {
                        return new StaticField((Record) field.getAstParent(), field);
                    }
                    push(instance);
                    return new InstanceField(fieldKey(field), field.getType());
                }
            }
            IValue captured = interpreter.calls.capturedVariable(instance, name);
            if (captured != null) {
                return new ReadOnly(captured);
            }
            instance = interpreter.calls.outerInstance(instance, context);
            context = ClassHierarchy.enclosingRecord(context);
        }
        return null;
    }

    /**
     * Whether code without an instance uses an instance field. Java does not compile this, but the CPG accepts it: the
     * field is treated like a static field.
     */
    private static boolean hasNoInstance(@NotNull IValue instance) {
        return instance instanceof ReferenceValue reference && reference.isNone();
    }

    /**
     * @return the class name if the expression names a class and not a variable, e.g. Main or java.util.Arrays.
     */
    @Nullable
    String classNameOf(@NotNull Expression expression) {
        if (!(expression instanceof Reference reference) || expression instanceof MemberAccess access && !isPathOfNames(access)) {
            return null;
        }
        String name = reference.getName().getLocalName();
        if (name.equals("this") || name.equals("super") || ClassHierarchy.isSyntheticOuter(reference)) {
            return null;
        }
        String text = expression.getCode() != null ? expression.getCode().strip() : reference.getName().toString();
        if (!text.matches("[\\w$.\\s]+")) {
            text = reference.getName().toString();
        }
        text = text.replaceAll("\\s", "");
        if (!text.contains(".")) {
            if (isVariable(reference, name)) {
                return null;
            }
        } else {
            Expression first = reference;
            while (first instanceof MemberAccess access && access.getBase() != null) {
                first = access.getBase();
            }
            if (first instanceof Reference root && root.getName().getParent() == null
                    && !root.getName().getLocalName().equals(reference.getName().getLocalName()) && isVariable(root, root.getName().getLocalName())) {
                return null;
            }
        }
        if (interpreter.classes.findRecord(text) != null) {
            return text;
        }
        String localName = ClassHierarchy.localName(text);
        if (!Character.isUpperCase(localName.charAt(0))) {
            return null;
        }
        // a constant like Main.LIST or System.out is not a class
        return localName.equals(localName.toUpperCase(java.util.Locale.ROOT)) && text.contains(".")
                && interpreter.classes.findLibraryClass(text) == null ? null : text;
    }

    private static boolean isPathOfNames(@NotNull MemberAccess access) {
        Expression current = access;
        while (current instanceof MemberAccess member) {
            current = member.getBase();
        }
        return current instanceof Reference;
    }

    private boolean isVariable(@NotNull Reference reference, @NotNull String name) {
        Place place = resolveName(reference, name);
        if (place != null) {
            drop(place);
        }
        return place != null;
    }

    @NotNull
    private Place resolveMember(@NotNull MemberAccess access) {
        String name = access.getName().getLocalName();
        Expression base = access.getBase();
        String className = classNameOf(base);
        if (className != null) {
            Place place = resolveStatic(access, className, name);
            return place != null ? place : new ReadOnly(Types.unknown(access.getType()));
        }
        boolean isThis = base instanceof Reference reference && !(base instanceof MemberAccess) && reference.getName().getLocalName().equals("this");
        Record context = state().frame().context;
        if (isThis && context != null && interpreter.classes.findField(context, name) == null) {
            // the CPG adds "this" to fields of an enclosing class, too
            Place place = resolveName(access, name);
            if (place != null) {
                return place;
            }
        }
        IValue object = evaluate(base);
        Record declaring;
        if (base instanceof Reference superReference && superReference.getName().getLocalName().equals("super") && context != null) {
            declaring = interpreter.classes.superclass(context);
        } else {
            declaring = isThis ? context : interpreter.classes.findRecord(base.getType());
        }
        return resolveMemberOf(object, name, declaring, access.getType());
    }

    /**
     * @param declaring the class of the object, null if it is not known from the source.
     */
    @NotNull
    private Place resolveMemberOf(@NotNull IValue object, @NotNull String name, @Nullable Record declaring, @Nullable Type type) {
        if (!(object instanceof ReferenceValue reference)) {
            return new ReadOnly(Types.unknown(type));
        }
        if (declaring == null) {    // e.g. the type of a var or of a lambda parameter
            declaring = reference.getTargets().stream().map(state()::get).filter(o -> o != null && o.record != null).map(o -> o.record).findFirst()
                    .orElse(null);
        }
        Field field = declaring == null ? null : interpreter.classes.findField(declaring, name);
        if (field != null && (ClassHierarchy.isStatic(field) || hasNoInstance(object))) {
            return new StaticField((Record) field.getAstParent(), field);
        }
        push(object);
        if (field != null) {
            return new InstanceField(fieldKey(field), field.getType());
        }
        if (name.equals("length")) {
            return new ArrayLength();
        }
        state().pop();
        dereference(object);
        return new ReadOnly(Types.unknown(type));
    }

    /**
     * Reads the variable. Its operands stay on the stack.
     */
    @NotNull
    private IValue read(@NotNull Place place) {
        return switch (place) {
            case Local local -> state().getLocal(local.name());
            case InstanceField field -> {
                ReferenceValue object = dereference(state().peek(0));
                yield interpreter.readField(object, field.key(), field.type());
            }
            case StaticField field -> interpreter.calls.readStaticField(field.owner(), field.field());
            case Constant constant -> interpreter.calls.readEnumConstant(constant.owner(), constant.constant());
            case ArrayLength _ -> readLength(dereference(state().peek(0)));
            case Element element -> {
                ReferenceValue array = checkedArray();
                yield interpreter.readElement(array, (INumberValue) state().peek(0), element.type());
            }
            case ReadOnly readOnly -> readOnly.value();
        };
    }

    /**
     * Writes the variable and removes its operands from the stack.
     */
    private void write(@NotNull Place place, @NotNull IValue value) {
        switch (place) {
            case Local local -> state().setLocal(local.name(), value);
            case InstanceField field -> {
                ReferenceValue object = dereference(state().peek(0));
                interpreter.writeField(object, field.key(), value);
            }
            case StaticField field -> {
                push(value);    // the static initializer of the class can run first
                interpreter.calls.ensureInitialized(field.owner());
                interpreter.writeField(ReferenceValue.to(interpreter.staticId(field.owner())), fieldKey(field.field()), state().pop());
            }
            case Element element -> {
                ReferenceValue array = checkedArray();
                checkStoredType(array, element.type());
                interpreter.writeElement(array, (INumberValue) state().peek(0), value);
            }
            case ArrayLength _,Constant _,ReadOnly _ -> interpreter.escape(value);     // not known where the value goes
        }
        drop(place);
    }

    /**
     * Storing an element can fail if the array was created with a more specific type than the type of the variable.
     */
    private void checkStoredType(@NotNull ReferenceValue array, @Nullable Type elementType) {
        String expected = ClassHierarchy.localName(Types.name(elementType)) + "[]";
        if (Types.primitiveName(elementType) == null && array.getTargets().stream().map(state()::get).anyMatch(
                object -> object != null && object.typeName.endsWith("[]") && !ClassHierarchy.localName(object.typeName).equals(expected))) {
            interpreter.mayThrow("java.lang.ArrayStoreException");
        }
    }

    /**
     * @return the array of the element place on the stack, after the null and bounds checks.
     */
    @NotNull
    private ReferenceValue checkedArray() {
        ReferenceValue array = dereference(state().peek(1));
        INumberValue index = (INumberValue) state().peek(0);
        boolean inBounds = !array.mayBeUnknownObject() && !array.getTargets().isEmpty();
        for (int id : array.getTargets()) {
            HeapObject object = state().get(id);
            inBounds &= object != null && isInBounds(index, lengthOf(object));
        }
        if (!inBounds) {
            interpreter.mayThrow("java.lang.ArrayIndexOutOfBoundsException");
        }
        return array;
    }

    private static boolean isInBounds(@NotNull INumberValue index, @NotNull IValue length) {
        return length instanceof INumberValue && isTrue(binaryOperation(index, ">=", Value.valueFactory(0)))
                && isTrue(binaryOperation(index, "<", length));
    }

    static boolean isTrue(@NotNull IValue value) {
        return value instanceof BooleanValue bool && bool.getInformation() && bool.getValue();
    }

    /**
     * @return the number of elements of an array or collection.
     */
    @NotNull
    IValue lengthOf(@NotNull HeapObject object) {
        if (object.model instanceof IJavaArray array && (!interpreter.isUnstable(object) || object.typeName.endsWith("[]"))
                && (array instanceof JavaArray || !(array instanceof ISpecialObject))) {
            IValue length = array.accessField("length", new de.jplag.java_cpg.ai.variables.Type(TypeEnum.INT));
            if (length instanceof INumberValue) {
                return length;
            }
        }
        return Types.unknownPrimitive("int");
    }

    @NotNull
    private IValue readLength(@NotNull ReferenceValue array) {
        if (array.mayBeUnknownObject() || array.getTargets().isEmpty()) {
            return Types.unknownPrimitive("int");
        }
        IValue length = null;
        for (int id : array.getTargets()) {
            HeapObject object = state().get(id);
            IValue own = object == null ? Types.unknownPrimitive("int") : lengthOf(object);
            length = length == null ? own : ValueJoin.join(length, own);
        }
        return length;
    }

    // ------------------ Operators ------------------//

    @NotNull
    private IValue evaluateAssign(@NotNull Assign assign) {
        Expression target = assign.getLhs().getFirst();
        Expression source = assign.getRhs().getFirst();
        Place place = resolve(target);
        visitPlace(target);
        Type type = target.getType();
        String operator = compoundOperator(assign.getOperatorCode());
        IValue value;
        if (operator == null) {
            value = evaluateAs(source, type);
        } else {
            push(interpreter.convert(read(place), type));   // the old value is read before the right side
            IValue right = evaluate(source);
            IValue old = state().pop();
            value = interpreter.convert(operate(operator, old, type, right, source.getType(), type), type);
        }
        push(value);    // the write can run a static initializer
        IValue written = state().pop();
        push(written);
        moveBelowOperands(place);
        write(place, written);
        return state().pop();
    }

    /**
     * Moves the last operand below the operands of the place: it is the value of the whole expression.
     */
    private void moveBelowOperands(@NotNull Place place) {
        List<IValue> operands = new ArrayList<>();
        IValue value = state().pop();
        for (int i = 0; i < place.operandCount(); i++) {
            operands.addFirst(state().pop());
        }
        push(value);
        operands.forEach(this::push);
    }

    private void visitPlace(@NotNull Expression target) {
        interpreter.visit(target);
    }

    /**
     * @param operatorCode the operator code of an assignment, e.g. "=", "+=" or ">>>=".
     * @return the binary operator of a compound assignment (e.g. "+" for "+="), or null for a plain assignment.
     */
    @Nullable
    private static String compoundOperator(@Nullable String operatorCode) {
        if (operatorCode == null || operatorCode.equals("=") || !operatorCode.endsWith("=")) {
            return null;
        }
        return operatorCode.substring(0, operatorCode.length() - 1);
    }

    @NotNull
    private IValue evaluateUnary(@NotNull UnaryOperator operator) {
        String code = operator.getOperatorCode();
        if ("++".equals(code) || "--".equals(code)) {
            Place place = resolve(operator.getInput());
            visitPlace(operator.getInput());
            Type type = operator.getInput().getType();
            IValue old = read(place);
            String primitive = Types.primitiveName(type) != null ? Types.primitiveName(type) : Types.unboxedName(type);
            if (primitive != null) {
                old = interpreter.convertToPrimitive(old, primitive);
            }
            IValue changed;
            if (old instanceof INumberValue) {
                IValue one = old;
                changed = withFallback(() -> one.unaryOperation(code), () -> ValueJoin.unknownLike(one));
                if (primitive != null) {
                    changed = Value.convertToPrimitive(changed, primitive);   // e.g. short s = 32767; s++ -> -32768
                }
            } else {
                changed = ReferenceValue.plainValueOrNull().notNull();
            }
            IValue result = operator.isPostfix() ? old : changed;
            write(place, changed);
            return result;      // a number: not affected by the write
        }
        IValue operand = evaluate(operator.getInput());
        Type type = operator.getInput().getType();
        String primitive = Types.primitiveName(type) != null ? Types.primitiveName(type) : Types.unboxedName(type);
        if ("!".equals(code)) {
            return interpreter.convertToPrimitive(operand, "boolean").unaryOperation("!");
        }
        if (primitive != null) {
            operand = interpreter.convertToPrimitive(operand, primitive);
        }
        if (!(operand instanceof INumberValue)) {
            return Types.unknown(operator.getType());
        }
        if (operand.getType().getTypeEnum() == TypeEnum.CHAR) {
            operand = Value.convertToPrimitive(operand, "int");
        }
        if ("+".equals(code)) {
            return operand;
        }
        IValue number = operand;
        return withFallback(() -> number.unaryOperation(code), () -> ValueJoin.unknownLike(number));
    }

    @NotNull
    private IValue evaluateShortCircuit(@NotNull ShortCircuitOperator operator) {
        boolean isAnd = "&&".equals(operator.getOperatorCode());
        BooleanValue left = condition(operator.getLhs());
        if (left.getInformation()) {
            return left.getValue() == isAnd ? condition(operator.getRhs()) : left;
        }
        // Java evaluates the right side only if the left side does not decide
        State skipped = state().copy();
        skipped.result = new BooleanValue(!isAnd);
        State evaluated = interpreter.run(state(), () -> {
            BooleanValue right = condition(operator.getRhs());     // can replace the state
            state().result = right;
        });
        if (evaluated != null && evaluated.result instanceof BooleanValue right && right.getInformation() && right.getValue() == isAnd) {
            evaluated.result = new BooleanValue();  // the value of the left side
        }
        interpreter.continueWith(skipped, evaluated);
        return interpreter.takeResult();
    }

    @NotNull
    private IValue evaluateConditional(@NotNull Conditional conditional) {
        BooleanValue condition = condition(conditional.getCondition());
        Type type = conditional.getType();
        List<Supplier<IValue>> branches = new ArrayList<>();
        if (!condition.getInformation() || condition.getValue()) {
            branches.add(() -> convertBranch(conditional.getThenExpression(), type));
        }
        if (!condition.getInformation() || !condition.getValue()) {
            branches.add(() -> convertBranch(conditional.getElseExpression(), type));
        }
        return interpreter.alternatives(branches);
    }

    @NotNull
    private IValue convertBranch(@Nullable Expression branch, @NotNull Type type) {
        IValue value = evaluate(branch);
        // numbers of different types are promoted, the CPG does not always know the type
        return Types.primitiveName(type) != null && value instanceof INumberValue ? interpreter.convert(value, type) : value;
    }

    @NotNull
    private IValue evaluateCast(@NotNull Cast cast) {
        IValue value = evaluate(cast.getExpression());
        Type type = cast.getCastType();
        if (value instanceof ReferenceValue reference && Types.primitiveName(type) == null && !reference.isNull()) {
            if (!Boolean.TRUE.equals(isInstance(reference.notNull(), Types.name(type)))) {
                interpreter.mayThrow("java.lang.ClassCastException");
            }
        }
        return interpreter.convert(value, type);
    }

    @NotNull
    private IValue evaluateBinary(@NotNull BinaryOperator operator) {
        String code = operator.getOperatorCode();
        if ("instanceof".equals(code)) {
            return evaluateInstanceof(operator);
        }
        // long sums like "a" + b + "c" + ... are nested on the left side: evaluated in a loop
        List<BinaryOperator> chain = new ArrayList<>();
        Expression first = operator;
        while (first instanceof BinaryOperator nested && !(first instanceof ShortCircuitOperator) && !"instanceof".equals(nested.getOperatorCode())) {
            chain.add(nested);
            first = nested.getLhs();
        }
        IValue value = evaluate(first);
        for (BinaryOperator current : chain.reversed()) {
            interpreter.visit(current);
            push(value);
            IValue right = evaluate(current.getRhs());
            IValue left = state().pop();
            value = operate(current.getOperatorCode(), left, current.getLhs().getType(), right, current.getRhs().getType(), current.getType());
        }
        return value;
    }

    @NotNull
    private IValue evaluateInstanceof(@NotNull BinaryOperator operator) {
        IValue value = evaluate(operator.getLhs());
        String code = operator.getCode() == null ? "" : operator.getCode();
        Matcher matcher = TYPE_PATTERN.matcher(code);
        boolean simplePattern = matcher.find();
        String typeName = simplePattern ? matcher.group(1).replaceAll("\\s", "") : "";
        if (simplePattern && matcher.group(2) != null) {
            // a pattern variable; it is only used where the test is true
            IValue bound = value instanceof ReferenceValue reference ? restrictToInstances(reference, typeName) : value;
            if (typeName.equals("String") && !(bound instanceof IStringValue)) {
                bound = Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.STRING));
            }
            state().setLocal(matcher.group(2), bound);
        } else if (!simplePattern) {
            // a record pattern: every name in it may be a variable
            int start = code.indexOf("instanceof");
            Matcher names = Pattern.compile("\\w+").matcher(start < 0 ? "" : code.substring(start + "instanceof".length()));
            while (names.find()) {
                interpreter.escape(value);
                state().setLocal(names.group(), ReferenceValue.anything());
            }
            return new BooleanValue();
        }
        Boolean isInstance = isInstance(value, typeName);
        return isInstance == null ? new BooleanValue() : new BooleanValue(isInstance);
    }

    @NotNull
    private ReferenceValue restrictToInstances(@NotNull ReferenceValue reference, @NotNull String typeName) {
        List<Integer> possible = reference.getTargets().stream().filter(id -> !Boolean.FALSE.equals(isInstance(ReferenceValue.to(id), typeName)))
                .toList();
        return reference.withTargets(possible).notNull();
    }

    /**
     * @return whether the value is an instance of the type, null if this is not known.
     */
    @Nullable
    private Boolean isInstance(@NotNull IValue value, @NotNull String typeName) {
        if (!(value instanceof ReferenceValue reference)) {
            if (Boolean.TRUE.equals(Value.nullness(value))) {
                return false;
            }
            String className = value instanceof IStringValue ? "java.lang.String" : value instanceof BooleanValue ? "java.lang.Boolean" : null;
            Boolean subtype = className == null ? null : interpreter.classes.isSubtype(className, typeName);
            return Boolean.TRUE.equals(subtype) && Value.nullness(value) == null ? null : subtype;
        }
        if (reference.isNull()) {
            return false;
        }
        if (reference.mayBeUnknownObject() || reference.mayBePlainValue() || reference.getTargets().isEmpty()) {
            return null;
        }
        Boolean result = null;
        for (int id : reference.getTargets()) {
            HeapObject object = state().get(id);
            if (object == null || object.record == null) {
                return null;
            }
            Boolean subtype = interpreter.classes.isSubtype(object.record.getName().toString(), typeName);
            if (subtype == null || result != null && !result.equals(subtype)) {
                return null;
            }
            result = subtype;
        }
        return Boolean.TRUE.equals(result) && reference.mayBeNull() ? null : result;
    }

    /**
     * Applies a binary operator.
     * @param resultType the type of the result if the CPG knows it.
     */
    @NotNull
    private IValue operate(@NotNull String operator, @NotNull IValue left, @Nullable Type leftType, @NotNull IValue right, @Nullable Type rightType,
            @Nullable Type resultType) {
        if (operator.equals("+")
                && (Types.isString(leftType) || Types.isString(rightType) || left instanceof IStringValue || right instanceof IStringValue)) {
            return concatenate(left, leftType, right, rightType);
        }
        if (operator.equals("==") || operator.equals("!=")) {
            Boolean equal = isEqual(left, leftType, right, rightType);
            return equal == null ? new BooleanValue() : new BooleanValue(equal == operator.equals("=="));
        }
        IValue leftOperand = unbox(left, leftType);
        IValue rightOperand = unbox(right, rightType);
        Supplier<IValue> unknown = () -> COMPARISONS.contains(operator) ? new BooleanValue() : unknownResult(resultType, leftOperand, rightOperand);
        if (leftOperand instanceof ReferenceValue || rightOperand instanceof ReferenceValue) {
            return unknown.get();
        }
        if ((operator.equals("/") || operator.equals("%")) && isIntegral(leftOperand) && isIntegral(rightOperand)) {
            IValue isZero = binaryOperation(rightOperand, "==", Value.valueFactory(0));
            if (isTrue(isZero)) {
                throw interpreter.throwException("java.lang.ArithmeticException", null);
            }
            if (!(isZero instanceof BooleanValue bool) || !bool.getInformation()) {
                interpreter.mayThrow("java.lang.ArithmeticException");
            }
        }
        IValue result = withFallback(() -> binaryOperation(leftOperand, operator, rightOperand), unknown);
        if (result instanceof VoidValue) {
            return unknown.get();
        }
        boolean isFloat = "float".equals(operandName(leftType)) && !isDoubleOperand(rightType)
                || "float".equals(operandName(rightType)) && !isDoubleOperand(leftType);
        return isFloat && result instanceof INumberValue ? Value.convertToPrimitive(result, "float") : result;
    }

    @Nullable
    private static String operandName(@Nullable Type type) {
        return Types.primitiveName(type) != null ? Types.primitiveName(type) : Types.unboxedName(type);
    }

    private static boolean isDoubleOperand(@Nullable Type type) {
        String name = operandName(type);
        return name == null || name.equals("double");
    }

    @NotNull
    private static IValue unknownResult(@Nullable Type resultType, @NotNull IValue left, @NotNull IValue right) {
        if (resultType != null && !Types.isUnknown(resultType)) {
            return Types.unknown(resultType);
        }
        if (left instanceof BooleanValue || right instanceof BooleanValue) {
            return new BooleanValue();
        }
        if (left instanceof INumberValue && right instanceof INumberValue) {
            boolean isFloat = left.getType().getTypeEnum() == TypeEnum.FLOAT || right.getType().getTypeEnum() == TypeEnum.FLOAT;
            boolean isLong = left.getType().getTypeEnum() == TypeEnum.LONG || right.getType().getTypeEnum() == TypeEnum.LONG;
            return Types.unknownPrimitive(isFloat ? "double" : isLong ? "long" : "int");
        }
        return ReferenceValue.plainValueOrNull().notNull();
    }

    /**
     * Runs an operation of a value domain; combinations a domain does not support give an unknown result.
     */
    @NotNull
    static IValue withFallback(@NotNull Supplier<IValue> operation, @NotNull Supplier<IValue> fallback) {
        try {
            IValue result = operation.get();
            return result == null ? fallback.get() : result;
        } catch (PathEndException | JavaLanguageFeatureNotSupportedException e) {
            throw e;
        } catch (RuntimeException | AssertionError _) {
            return fallback.get();
        }
    }

    @NotNull
    private IValue unbox(@NotNull IValue value, @Nullable Type type) {
        String primitive = operandName(type);
        if (primitive != null) {
            return interpreter.convertToPrimitive(value, primitive);
        }
        if (value instanceof ReferenceValue reference) {
            if (reference.isNull()) {
                throw interpreter.throwException(NULL_POINTER_EXCEPTION, null);
            }
            if (reference.mayBeNull()) {
                interpreter.mayThrow(NULL_POINTER_EXCEPTION);
            }
        }
        return value;
    }

    private static boolean isIntegral(@NotNull IValue value) {
        TypeEnum type = value.getType().getTypeEnum();
        return type == TypeEnum.INT || type == TypeEnum.LONG || type == TypeEnum.CHAR;
    }

    /**
     * Applies a binary operator after Java's binary numeric promotion (JLS 5.6): if one operand is a double the other is
     * converted to double, else if one is a long the other is converted to long, else chars become ints. Shift operators
     * promote each operand on its own. Non-numeric operands are passed through unchanged.
     */
    @NotNull
    static IValue binaryOperation(@NotNull IValue left, @NotNull String operator, @NotNull IValue right) {
        if (left instanceof INumberValue && right instanceof INumberValue) {
            TypeEnum leftType = left.getType().getTypeEnum();
            TypeEnum rightType = right.getType().getTypeEnum();
            if (operator.equals("<<") || operator.equals(">>") || operator.equals(">>>")) {
                if (leftType == TypeEnum.CHAR) {
                    left = Value.convertToPrimitive(left, "int");
                }
                if (rightType != TypeEnum.INT) {
                    right = Value.convertToPrimitive(right, "int");
                }
            } else if (leftType != rightType && !(leftType == TypeEnum.CHAR && rightType == TypeEnum.CHAR)) {
                String target;
                if (leftType == TypeEnum.FLOAT || rightType == TypeEnum.FLOAT) {
                    target = "double";
                } else if (leftType == TypeEnum.LONG || rightType == TypeEnum.LONG) {
                    target = "long";
                } else {
                    target = "int";
                }
                left = Value.convertToPrimitive(left, target);
                right = Value.convertToPrimitive(right, target);
            }
        }
        return left.binaryOperation(operator, right);
    }

    // ------------------ Equality ------------------//

    /**
     * @return whether a == b, null if this is not known.
     */
    @Nullable
    private Boolean isEqual(@NotNull IValue a, @Nullable Type typeOfA, @NotNull IValue b, @Nullable Type typeOfB) {
        boolean comparesNumbers = Types.primitiveName(typeOfA) != null || Types.primitiveName(typeOfB) != null;
        if (comparesNumbers) {
            IValue left = unbox(a, typeOfA);
            IValue right = unbox(b, typeOfB);
            if (left instanceof ReferenceValue || right instanceof ReferenceValue) {
                return null;
            }
            return known(withFallback(() -> binaryOperation(left, "==", right), BooleanValue::new));
        }
        Boolean nullOfA = Value.nullness(a);
        Boolean nullOfB = Value.nullness(b);
        if (nullOfA != null && nullOfB != null && (nullOfA || nullOfB)) {
            return nullOfA.equals(nullOfB);
        }
        if (a instanceof ReferenceValue x && b instanceof ReferenceValue y) {
            return isSameObject(x, y);
        }
        if (a instanceof ReferenceValue || b instanceof ReferenceValue) {
            ReferenceValue reference = (ReferenceValue) (a instanceof ReferenceValue ? a : b);
            boolean mayBeValue = reference.mayBePlainValue() || reference.mayBeUnknownObject() || reference.mayBeNull();
            return mayBeValue ? null : Boolean.FALSE;
        }
        if (a instanceof IStringValue || a instanceof INumberValue && a.getType().getTypeEnum() != b.getType().getTypeEnum()) {
            return a.getType().getTypeEnum() != b.getType().getTypeEnum() ? Boolean.FALSE
                    : known(withFallback(() -> a.binaryOperation("==", b), BooleanValue::new));
        }
        // two boxed values: the same object only for small values, for others it depends on where they come from
        Boolean equal = known(withFallback(() -> a.binaryOperation("==", b), BooleanValue::new));
        if (Boolean.TRUE.equals(equal) && a instanceof INumberValue number) {
            boolean cached = number.getType().getTypeEnum() != TypeEnum.FLOAT && number.getValue() >= -128 && number.getValue() <= 127;
            return cached ? Boolean.TRUE : null;
        }
        return equal;
    }

    @Nullable
    private static Boolean known(@NotNull IValue value) {
        return value instanceof BooleanValue bool && bool.getInformation() ? (Boolean) bool.getValue() : null;
    }

    /**
     * @return whether both references point to the same object, null if this is not known.
     */
    @Nullable
    Boolean isSameObject(@NotNull ReferenceValue a, @NotNull ReferenceValue b) {
        Integer singleOfA = a.singleTarget();
        if (singleOfA != null && singleOfA.equals(b.singleTarget()) && !a.mayBeNull() && !b.mayBeNull() && !State.isSummary(singleOfA)) {
            return true;
        }
        boolean mayBeSame = a.mayBeNull() && b.mayBeNull() || a.mayBePlainValue() && b.mayBePlainValue()
                || a.mayBeUnknownObject() && b.mayBeUnknownObject() || !Collections.disjoint(a.getTargets(), b.getTargets())
                || a.mayBeUnknownObject() && hasEscapedTarget(b) || b.mayBeUnknownObject() && hasEscapedTarget(a);
        return mayBeSame ? null : Boolean.FALSE;
    }

    private boolean hasEscapedTarget(@NotNull ReferenceValue reference) {
        return reference.getTargets().stream().map(state()::get).anyMatch(object -> object == null || object.escaped);
    }

    // ------------------ Strings ------------------//

    @NotNull
    private IValue concatenate(@NotNull IValue left, @Nullable Type leftType, @NotNull IValue right, @Nullable Type rightType) {
        push(right);
        IValue leftText = toText(left, leftType);
        IValue waiting = state().pop();
        push(leftText);
        IValue rightText = toText(waiting, rightType);
        IValue text = state().pop();
        return withFallback(() -> text.binaryOperation("+", rightText),
                () -> Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.STRING)));
    }

    /**
     * Converts a value to a string like String.valueOf: objects of the program run their toString method.
     */
    @NotNull
    IValue toText(@NotNull IValue value, @Nullable Type type) {
        IValue unknown = Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.STRING));
        if (value instanceof IStringValue string) {
            return Boolean.TRUE.equals(Value.nullness(value)) ? Value.valueFactory("null") : string.getInformation() ? value : value.copy();
        }
        if (value instanceof INumberValue number) {
            if (!number.getInformation()) {
                return unknown;
            }
            if ("float".equals(operandName(type))) {
                return Value.valueFactory(Float.toString((float) number.getValue()));
            }
            return Value.valueFactory(Value.numberToJavaString(number));
        }
        if (value instanceof BooleanValue bool) {
            return bool.getInformation() ? Value.valueFactory(Boolean.toString(bool.getValue())) : unknown;
        }
        if (value instanceof ReferenceValue reference) {
            if (reference.isNull()) {
                return Value.valueFactory("null");
            }
            IValue text = interpreter.calls.callToString(reference.notNull());
            return reference.mayBeNull() ? ValueJoin.join(text, Value.valueFactory("null")) : text;
        }
        return unknown;
    }

    // ------------------ Arrays ------------------//

    /**
     * @return the type of the elements, or null if the type is not known to be an array.
     */
    @Nullable
    private static Type elementType(@Nullable Type arrayType) {
        return arrayType instanceof PointerType pointer ? pointer.getElementType() : null;
    }

    @NotNull
    private IValue evaluateArrayInitializer(@NotNull InitializerList list, @Nullable Type type) {
        Type arrayType = type instanceof PointerType ? type : list.getType();
        Type elementType = elementType(arrayType);
        interpreter.visit(list);
        int count = 0;
        for (Expression initializer : list.getInitializers()) {
            if (list.getInitializers().size() == 1 && initializer instanceof ProblemExpression && "{}".equals(withoutSpaces(list.getCode()))) {
                break;  // the CPG's empty initializer
            }
            push(evaluateAs(initializer, elementType));
            count++;
        }
        List<IValue> elements = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            elements.addFirst(state().pop());
        }
        return newArray(list, elements, elementType);
    }

    @NotNull
    private static String withoutSpaces(@Nullable String code) {
        return code == null ? "" : code.replaceAll("\\s", "");
    }

    /**
     * Creates an array with the given elements.
     */
    @NotNull
    ReferenceValue newArray(@NotNull Object site, @NotNull List<IValue> elements, @Nullable Type elementType) {
        return newArray(site, "array", elements, elementType);
    }

    @NotNull
    private ReferenceValue newArray(@NotNull Object site, @NotNull String role, @NotNull List<IValue> elements, @Nullable Type elementType) {
        IJavaArray model;
        if (elements.size() > JavaArray.MAX_TRACKED_ELEMENTS) {
            model = Value.getNewArayValue(Types.toDomainType(elementType), (INumberValue) Value.valueFactory(elements.size()));
            model.setToUnknown();
        } else {
            model = Value.getNewArayValue(new ArrayList<>(elements));
        }
        if (model instanceof JavaArray array) {
            array.setFixedLength();
        }
        ReferenceValue contents = ReferenceValue.none();
        for (IValue element : elements) {
            if (element instanceof ReferenceValue reference) {
                contents = contents.union(reference);
            }
        }
        return interpreter.allocate(site, role, HeapObject.ofLibrary(Types.name(elementType) + "[]", model, contents));
    }

    @NotNull
    private IValue evaluateArrayConstruction(@NotNull ArrayConstruction construction, @Nullable Type targetType) {
        interpreter.visit(construction);
        Type type = construction.getType();
        if (!(type instanceof PointerType)) {
            type = targetType;
        }
        if (!(type instanceof PointerType) && construction.getTypeObservers().iterator().hasNext()) {
            type = ((HasType) construction.getTypeObservers().iterator().next()).getType();
        }
        if (construction.getInitializer() instanceof InitializerList list) {
            return withTypeName(evaluateArrayInitializer(list, type), elementTypeName(construction, type), elementType(type));
        }
        if (construction.getInitializer() != null) {
            return evaluate(construction.getInitializer());
        }
        int count = construction.getDimensions().size();
        for (Expression dimension : construction.getDimensions()) {
            push(interpreter.convertToPrimitive(evaluate(dimension), "int"));
        }
        List<INumberValue> dimensions = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            dimensions.addFirst((INumberValue) state().pop());
        }
        for (INumberValue dimension : dimensions) {
            if (!isTrue(binaryOperation(dimension, ">=", Value.valueFactory(0)))) {
                if (dimension.getInformation()) {
                    throw interpreter.throwException("java.lang.NegativeArraySizeException", null);
                }
                interpreter.mayThrow("java.lang.NegativeArraySizeException");
            }
        }
        if (dimensions.isEmpty()) {
            return Types.unknown(type);
        }
        String elementName = elementTypeName(construction, type);
        return withTypeName(newArrayWithDefaults(construction, dimensions, 0, "array", elementName, type), elementName, elementType(type));
    }

    /**
     * Corrects the type of a new array that is assigned to a variable with a more general type, e.g.
     * {@code Object[] array = new String[2]}.
     */
    @NotNull
    private IValue withTypeName(@NotNull IValue array, @NotNull String elementName, @Nullable Type elementType) {
        if (array instanceof ReferenceValue reference && reference.singleTarget() != null && !(elementType instanceof PointerType)
                && !ClassHierarchy.localName(elementName).equals(ClassHierarchy.localName(Types.name(elementType)))) {
            int id = reference.singleTarget();
            state().put(id, state().get(id).withTypeName(elementName + "[]"));
        }
        return array;
    }

    /**
     * @return the name of the element type if the CPG does not know the type of the array.
     */
    @NotNull
    private static String elementTypeName(@NotNull ArrayConstruction construction, @Nullable Type type) {
        Matcher matcher = Pattern.compile("new\\s+([\\w.]+)").matcher(construction.getCode() == null ? "" : construction.getCode());
        return matcher.find() ? matcher.group(1) : Types.name(type);
    }

    /**
     * Creates the arrays of {@code new T[d0][d1]...}: the elements of the innermost given dimension get Java's default
     * values.
     */
    @NotNull
    private ReferenceValue newArrayWithDefaults(@NotNull ArrayConstruction construction, @NotNull List<INumberValue> dimensions, int level,
            @NotNull String role, @NotNull String elementName, @Nullable Type type) {
        INumberValue dimension = dimensions.get(level);
        Type elementType = elementType(type);
        boolean last = level == dimensions.size() - 1;
        if (!last) {
            boolean separate = dimension.getInformation() && dimension.getValue() <= 64 && dimension.getValue() >= 0;
            int rows = separate ? (int) dimension.getValue() : 2;
            for (int i = 0; i < rows; i++) {    // two rows of one name if the number is unknown: the summary of all rows
                push(newArrayWithDefaults(construction, dimensions, level + 1, separate ? role + "." + i : role + ".*", elementName, elementType));
            }
            List<IValue> elements = new ArrayList<>();
            for (int i = 0; i < rows; i++) {
                elements.addFirst(state().pop());
            }
            ReferenceValue array;
            if (separate) {
                array = newArray(construction, role, elements, elementType);
            } else {
                ReferenceValue contents = (ReferenceValue) ValueJoin.join(elements.getFirst(), elements.getLast());
                IJavaArray model = Value.getNewArayValue(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN), dimension);
                if (model instanceof JavaArray tracked) {
                    tracked.setFixedLength();
                    tracked.replaceElements(_ -> contents);
                }
                array = interpreter.allocate(construction, role, HeapObject.ofLibrary(Types.name(elementType) + "[]", model, contents));
            }
            return array;
        }
        boolean knownType = elementType != null && !Types.isUnknown(elementType);
        IValue defaultElement = knownType ? Types.defaultValue(elementType) : defaultValueOf(elementName, construction);
        de.jplag.java_cpg.ai.variables.Type domainType = knownType ? Types.toDomainType(elementType) : defaultElement.getType();
        IJavaArray model = Value.getNewArayValue(domainType, dimension);
        if (model instanceof JavaArray array) {
            array.setFixedLength();
            array.replaceElements(_ -> defaultElement);
        }
        return interpreter.allocate(construction, role,
                HeapObject.ofLibrary((knownType ? Types.name(elementType) : elementName) + "[]", model, ReferenceValue.none()));
    }

    @NotNull
    private static IValue defaultValueOf(@NotNull String elementName, @NotNull ArrayConstruction construction) {
        // more brackets than dimensions, e.g. new int[2][]: the elements are arrays
        String code = construction.getCode() == null ? "" : construction.getCode();
        boolean elementsAreArrays = code.replaceAll("\\s", "").endsWith("[]");
        if (elementsAreArrays) {
            return ReferenceValue.nullReference();
        }
        return switch (elementName) {
            case "int", "short", "byte" -> Value.valueFactory(0);
            case "long" -> Value.valueFactory(0L);
            case "float", "double" -> Value.valueFactory(0.0);
            case "boolean" -> new BooleanValue(false);
            case "char" -> Value.valueFactory('\0');
            case "String", "java.lang.String" -> Value.getNewStringValue(null);
            default -> ReferenceValue.nullReference();
        };
    }

    /**
     * Calls a method of a modelled library object; a call the model does not support gives null.
     */
    @Nullable
    static IValue callModel(@NotNull IJavaObject model, @NotNull String name, @NotNull List<IValue> arguments, @Nullable Type resultType) {
        try {
            return model.callMethod(name, new ArrayList<>(arguments), null, Types.toDomainType(resultType));
        } catch (RuntimeException | AssertionError _) {
            return null;
        }
    }

    @NotNull
    Set<String> localNames() {
        return new HashSet<>(state().frame().locals.keySet());
    }

}
