package de.jplag.java_cpg.ai;

import java.lang.reflect.Executable;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.Constructor;
import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.fraunhofer.aisec.cpg.graph.declarations.Parameter;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.expressions.Lambda;
import de.fraunhofer.aisec.cpg.graph.expressions.ProblemExpression;
import de.fraunhofer.aisec.cpg.graph.types.ObjectType;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.jplag.java_cpg.ai.CallInterpreter.Arguments;
import de.jplag.java_cpg.ai.variables.Type.TypeEnum;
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
 * The effects of code that is not analyzed: library classes and source code that the CPG does not translate. Arrays,
 * lists, strings and numbers are modelled. For everything else the result is unknown, and the methods of the analyzed
 * program that the library can reach (lambdas, toString, compareTo, ...) run any number of times.
 */
final class LibraryInterpreter {

    private static final String RUNTIME_EXCEPTION = "java.lang.RuntimeException";
    private static final String UNSUPPORTED_OPERATION = "java.lang.UnsupportedOperationException";
    private static final String NULL_POINTER_EXCEPTION = "java.lang.NullPointerException";
    private static final String INDEX_OUT_OF_BOUNDS = "java.lang.IndexOutOfBoundsException";
    private static final String IMMUTABLE_LIST = "java.util.ImmutableCollections";
    private static final String ARRAY_LIST_VIEW = "java.util.Arrays$ArrayList";
    /**
     * Hidden field with the collection whose content the object shows, e.g. of an iterator or a sublist.
     */
    private static final String VIEWED = "$viewed";

    /**
     * Collections with a known order of their elements.
     */
    private static final Set<String> LISTS = Set.of("java.util.ArrayList", "java.util.List", "java.util.Vector", "java.util.LinkedList",
            "java.util.PriorityQueue", "java.util.Deque", "java.util.Stack", "java.util.Queue", "java.util.ArrayDeque", "java.util.Collection");
    /**
     * Methods that return null for an empty collection. Stack.peek() throws an exception instead.
     */
    private static final Set<String> RETURNS_NULL_IF_EMPTY = Set.of("poll", "peek", "pollFirst", "pollLast", "peekFirst", "peekLast");
    /**
     * Library methods that do not throw on a receiver that is not null: queries, printing, adding to a collection.
     */
    private static final Set<String> NO_THROW_METHODS = Set.of("length", "isEmpty", "isBlank", "equals", "equalsIgnoreCase", "contentEquals",
            "contains", "startsWith", "endsWith", "indexOf", "lastIndexOf", "toUpperCase", "toLowerCase", "trim", "strip", "hashCode", "toString",
            "concat", "compareTo", "compareToIgnoreCase", "toCharArray", "print", "println", "max", "min", "abs", "sqrt", "pow", "floor", "ceil",
            "round", "random", "signum", "hypot", "cbrt", "log", "log10", "exp", "sin", "cos", "tan", "toRadians", "toDegrees", "size", "add", "put",
            "addAll", "putAll", "get", "getOrDefault", "containsKey", "containsValue", "keySet", "values", "entrySet", "getKey", "getValue", "clear",
            "push", "offer", "poll", "peek", "iterator", "hasNext", "putIfAbsent", "append", "stream", "currentTimeMillis", "nanoTime", "getMessage",
            "lineSeparator", "addFirst", "addLast", "getClass", "valueOf", "reverse", "printStackTrace", "nextBoolean", "nextDouble", "chars",
            "start", "name", "ordinal", "isDigit", "isLetter", "isLetterOrDigit", "isWhitespace", "isUpperCase", "isLowerCase", "isPresent",
            "getName", "stripTrailing", "stripLeading", "remove", "flush");
    /**
     * Library classes whose constructors do not throw when called without invalid arguments.
     */
    private static final Set<String> NO_THROW_CONSTRUCTIONS = Set.of("Object", "StringBuilder", "StringBuffer", "ArrayList", "LinkedList", "HashMap",
            "HashSet", "TreeMap", "TreeSet", "LinkedHashMap", "LinkedHashSet", "ArrayDeque", "Random", "Stack", "Vector", "Thread", "PriorityQueue",
            "Scanner", "String");
    /**
     * Library classes whose constructors do not call methods of the program.
     */
    private static final Set<String> NO_CALLBACK_CONSTRUCTIONS = Set.of("Object", "StringBuilder", "StringBuffer", "ArrayList", "LinkedList", "Stack",
            "Vector", "ArrayDeque", "Random", "Thread", "Scanner", "String", "File", "BufferedReader", "InputStreamReader");
    /**
     * Methods of collections that never call methods of the elements.
     */
    private static final Set<String> NO_CALLBACK_METHODS = Set.of("size", "isEmpty", "length", "get", "set", "clear", "iterator", "listIterator",
            "hasNext", "next", "hasPrevious", "previous", "toArray", "clone", "getFirst", "getLast", "removeFirst", "removeLast", "addFirst",
            "addLast", "peek", "peekFirst", "peekLast", "pollFirst", "pollLast", "pop", "element", "offerFirst", "offerLast", "getKey", "getValue",
            "setValue", "subList", "elementAt", "keySet", "values", "entrySet", "getClass", "charAt", "nextInt", "nextLine", "reverse", "close",
            "append", "stream", "firstKey", "lastKey", "isPresent", "firstElement", "lastElement", "ensureCapacity", "trimToSize", "flush", "wait",
            "notify", "notifyAll", "getMessage", "getCause", "printf", "print", "println");
    private static final Set<String> READ_ONLY_METHODS = Set.of("size", "isEmpty", "length", "get", "contains", "containsAll", "containsKey",
            "containsValue", "indexOf", "lastIndexOf", "iterator", "listIterator", "hasNext", "next", "hasPrevious", "previous", "toArray", "clone",
            "getFirst", "getLast", "peek", "peekFirst", "peekLast", "element", "getKey", "getValue", "subList", "elementAt", "keySet", "values",
            "entrySet", "getClass", "equals", "hashCode", "toString", "stream", "forEach", "first", "last", "getOrDefault", "firstKey", "lastKey",
            "nextIndex", "previousIndex", "compareTo", "println", "print", "printf", "format", "spliterator", "parallelStream", "headSet", "tailSet",
            "descendingIterator", "reversed");
    private static final Set<String> VIEW_METHODS = Set.of("iterator", "listIterator", "subList", "keySet", "values", "entrySet",
            "descendingIterator", "headSet", "tailSet", "subSet", "headMap", "tailMap", "subMap", "descendingMap", "descendingSet", "navigableKeySet",
            "reversed", "firstEntry", "lastEntry", "floorEntry", "ceilingEntry", "spliterator", "elements");
    /**
     * Methods that take the first or last element and throw if there is none.
     */
    private static final Set<String> NEEDS_ELEMENT = Set.of("getFirst", "getLast", "removeFirst", "removeLast", "pop", "element", "firstElement",
            "lastElement", "peek", "remove");
    /**
     * Methods that return their receiver.
     */
    private static final Set<String> FLUENT_CLASSES = Set.of("java.lang.StringBuilder", "java.lang.StringBuffer", "java.util.StringJoiner",
            "java.io.PrintStream");
    private static final Set<String> NEVER_NULL_METHODS = Set.of("iterator", "stream", "keySet", "values", "entrySet", "append", "insert", "subList",
            "listIterator", "toArray", "toString", "map", "filter", "sorted", "collect", "toList", "of", "asList", "getClass", "nextLine", "split",
            "boxed", "mapToInt", "mapToObj", "distinct", "limit", "skip", "clone", "empty", "ofNullable", "range", "rangeClosed", "thenComparing",
            "comparing", "comparingInt", "currentThread");

    private static final Pattern STRINGS_AND_COMMENTS = Pattern
            .compile("(?s)/\\*.*?\\*/|//[^\\n]*|\"\"\".*?\"\"\"|\"(?:\\\\.|[^\"\\\\\\n])*\"|'(?:\\\\.|[^'\\\\\\n])*'");
    private static final Pattern LOCAL_CLASS = Pattern.compile("\\b(?:class|interface|enum|record)\\s+\\w+[^{;=]*\\{");
    private static final Pattern WORD = Pattern.compile("\\w+");

    private final Interpreter interpreter;
    private final ClassHierarchy classes;
    private final Map<Object, Object> callbackLoops = new IdentityHashMap<>();
    /**
     * The untranslated code that is being executed.
     */
    private final List<String> activeCode = new ArrayList<>();

    LibraryInterpreter(@NotNull Interpreter interpreter) {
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

    // ------------------ Static members ------------------//

    /**
     * @return the model of the static methods and fields of a class, null if there is none.
     */
    @Nullable
    private static IJavaObject staticModel(@NotNull String className) {
        return switch (className) {
            case "java.lang.Math", "java.lang.StrictMath" -> new de.jplag.java_cpg.ai.variables.objects.Math();
            case "java.lang.Integer" -> new de.jplag.java_cpg.ai.variables.objects.Integer();
            case "java.lang.Long" -> new de.jplag.java_cpg.ai.variables.objects.Long();
            case "java.lang.Double" -> new de.jplag.java_cpg.ai.variables.objects.Double();
            case "java.lang.Boolean" -> new de.jplag.java_cpg.ai.variables.objects.Boolean();
            case "java.lang.Character" -> new de.jplag.java_cpg.ai.variables.objects.Character();
            default -> null;
        };
    }

    /**
     * @return the value of a static field of a library class, null if the class is not known.
     */
    @Nullable
    IValue readStaticField(@NotNull String className, @NotNull String name, @Nullable Type type) {
        Class<?> library = classes.findLibraryClass(className);
        if (library == null) {
            return null;
        }
        IJavaObject model = staticModel(library.getName());
        if (model != null) {
            IValue value = ExpressionInterpreter
                    .withFallback(() -> model.accessField(name, new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN)), VoidValue::new);
            if (value instanceof INumberValue number && number.getInformation()) {
                return value;
            }
        }
        Class<?> fieldType;
        try {
            java.lang.reflect.Field field = library.getField(name);
            fieldType = field.getType();
            boolean isNumberClass = library.getName().startsWith("java.lang.") && fieldType.isPrimitive();
            if (isNumberClass && field.get(null) instanceof Object constant) {
                Object value = constant instanceof Short || constant instanceof Byte ? (Object) ((Number) constant).intValue() : constant;
                return Value.valueFactory(value);
            }
        } catch (ReflectiveOperationException | LinkageError _) {
            return Types.unknown(type);
        }
        if (fieldType.isPrimitive()) {
            return Types.unknownPrimitive(fieldType.getName());
        }
        if (fieldType == String.class) {
            return unknownString();
        }
        return interpreter.sharedObject(library.getName() + "." + name, () -> HeapObject.ofLibrary(fieldType.getName(), null, ReferenceValue.none()));
    }

    @NotNull
    private static IValue unknownString() {
        return Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.STRING));
    }

    @NotNull
    IValue callStatic(@NotNull Object site, @NotNull String className, @NotNull String name, @NotNull Arguments arguments, @Nullable Type type) {
        Class<?> library = classes.findLibraryClass(className);
        if (library == null) {
            return callUnknown(site, name, arguments, type);
        }
        List<IValue> values = arguments.values();
        IValue first = values.isEmpty() ? null : values.getFirst();
        switch (library.getSimpleName() + "." + name) {
            case "System.exit" -> throw PathEndException.INSTANCE;
            case "System.arraycopy" -> {
                return copyArray(arguments);
            }
            case "List.of", "Arrays.asList", "Stream.of", "Set.of", "List.copyOf", "Set.copyOf", "IntStream.of" -> {
                return collectionOf(site, library, name, arguments, type);
            }
            case "Arrays.sort", "Arrays.parallelSort", "Collections.sort" -> {
                if (values.size() <= 2) {
                    boolean natural = values.size() == 1 || values.get(1) instanceof ReferenceValue comparator && comparator.isNull();
                    return calls().invoke(site, interpreter.expressions.dereference(first), null, "sort", null,
                            natural ? Arguments.NONE : new Arguments(values.subList(1, 2), null), null);
                }
            }
            case "Arrays.fill" -> {
                return calls().invoke(site, interpreter.expressions.dereference(first), null, "fill", null,
                        new Arguments(values.subList(1, values.size()), null), null);
            }
            case "Arrays.copyOf", "Arrays.copyOfRange" -> {
                return copyOf(site, name, arguments, type);
            }
            case "Arrays.stream" -> {
                if (values.size() == 1) {
                    return calls().invoke(site, interpreter.expressions.dereference(first), null, "stream", null, Arguments.NONE, type);
                }
            }
            case "Arrays.toString", "Arrays.deepToString", "String.format", "String.join" -> {
                IValue known = library == String.class && name.equals("join") ? joinStrings(values) : null;
                runCallbacks(site, referencesIn(values), "toString"::equals, true, null, false);
                if (library == String.class) {
                    interpreter.mayThrow(RUNTIME_EXCEPTION);
                }
                return known == null ? unknownString() : known;
            }
            case "String.valueOf", "Objects.toString", "String.copyValueOf" -> {
                if (values.size() == 1 && !isCharArray(first, arguments.typeOf(0))) {
                    return interpreter.expressions.toText(first, arguments.typeOf(0));
                }
                return unknownString();
            }
            case "Objects.requireNonNull" -> {
                if (first instanceof IStringValue string) {
                    interpreter.expressions.dereferenceString(string);
                    return first;
                }
                return first instanceof ReferenceValue reference ? interpreter.expressions.dereference(reference) : first;
            }
            case "Objects.isNull", "Objects.nonNull" -> {
                java.lang.Boolean isNull = Value.nullness(first);
                return isNull == null ? new BooleanValue() : new BooleanValue(isNull == name.equals("isNull"));
            }
            default -> {
                // below
            }
        }
        IJavaObject model = staticModel(library.getName());
        IValue known = null;
        if (model != null && values.stream().noneMatch(ReferenceValue.class::isInstance)) {
            known = ExpressionInterpreter.callModel(model, name, values, type);
        }
        return genericCall(site, null, library, name, arguments, type, known);
    }

    @NotNull
    private CallInterpreter calls() {
        return interpreter.calls;
    }

    private boolean isCharArray(@NotNull IValue value, @Nullable Type type) {
        return Types.isArray(type) || value instanceof ReferenceValue reference
                && reference.getTargets().stream().map(state()::get).anyMatch(object -> object != null && object.typeName.endsWith("[]"));
    }

    @Nullable
    private static IValue joinStrings(@NotNull List<IValue> values) {
        List<String> texts = new ArrayList<>();
        for (IValue value : values) {
            if (!(value instanceof IStringValue string) || !string.getInformation()) {
                return null;
            }
            texts.add(string.getValue());
        }
        return texts.isEmpty() || texts.getFirst() == null ? null : Value.valueFactory(String.join(texts.getFirst(), texts.subList(1, texts.size())));
    }

    @NotNull
    private IValue collectionOf(@NotNull Object site, @NotNull Class<?> library, @NotNull String name, @NotNull Arguments arguments,
            @Nullable Type type) {
        List<IValue> values = arguments.values();
        boolean fromArray = values.size() == 1
                && (Types.isArray(arguments.typeOf(0)) || name.equals("copyOf") || isCharArray(values.getFirst(), null));
        ReferenceValue given = referencesIn(values);
        String typeName = name.equals("asList") ? ARRAY_LIST_VIEW : library == List.class ? IMMUTABLE_LIST : library.getName();
        if (!name.equals("asList") && library == List.class && values.stream().anyMatch(value -> Boolean.TRUE.equals(Value.nullness(value)))) {
            throw interpreter.throwException(NULL_POINTER_EXCEPTION, null);
        }
        if (library == Set.class) {
            runCallbacks(site, given, Set.of("equals", "hashCode")::contains, false, null, false);
            interpreter.mayThrow("java.lang.IllegalArgumentException");
        }
        if (!fromArray) {
            IJavaArray model = Value.getNewArayValue(new ArrayList<>(values));
            return interpreter.allocate(site, "collection", HeapObject.ofLibrary(typeName, library == Set.class ? null : model, given));
        }
        ReferenceValue source = interpreter.expressions.dereference(values.getFirst());
        HeapObject collection;
        if (name.equals("asList")) {
            collection = HeapObject.ofLibrary(typeName, Value.getNewArayValue(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN)),
                    interpreter.contentClosure(source));
            collection.fields.put(VIEWED, source);
        } else {
            IJavaArray elements = library == Set.class ? null : elementsOf(source);
            collection = HeapObject.ofLibrary(typeName, elements, interpreter.contentClosure(source));
        }
        return interpreter.allocate(site, "collection", collection);
    }

    /**
     * @return a new collection model with the elements of the array or collection, unknown elements if they are not known.
     */
    @NotNull
    private IJavaArray elementsOf(@NotNull IValue source) {
        if (source instanceof ReferenceValue reference && reference.singleTarget() != null
                && state().get(reference.singleTarget()) instanceof HeapObject object && !interpreter.isUnstable(object)
                && !object.fields.containsKey(VIEWED) && object.model instanceof IJavaArray array) {
            IValue copy = ExpressionInterpreter.callModel((IJavaObject) array.copy(), "toArray", List.of(), null);
            if (copy instanceof IJavaArray elements) {
                return elements;
            }
        }
        return Value.getNewArayValue(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN));
    }

    @NotNull
    private IValue copyArray(@NotNull Arguments arguments) {
        ReferenceValue source = interpreter.expressions.dereference(arguments.values().get(0));
        ReferenceValue target = interpreter.expressions.dereference(arguments.values().get(2));
        interpreter.mayThrow(INDEX_OUT_OF_BOUNDS);
        ReferenceValue contents = interpreter.contentClosure(source).union(source.withTargets(List.of()).notNull());
        for (int id : target.getTargets()) {
            if (state().get(id) != null && state().get(id).isLibraryObject()) {
                HeapObject object = state().change(id);
                object.contents = object.contents.union(contents.notPlainValue());
                interpreter.forgetElements(id);
                if (object.escaped) {
                    interpreter.escape(contents);
                }
            }
        }
        if (target.mayBeUnknownObject()) {
            interpreter.escape(contents);
            forgetEscapedCollections();
        }
        if (interpreter.asynchronous) {
            interpreter.markElementsUnstable();
        }
        return ReferenceValue.anything();
    }

    @NotNull
    private IValue copyOf(@NotNull Object site, @NotNull String name, @NotNull Arguments arguments, @Nullable Type type) {
        ReferenceValue source = interpreter.expressions.dereference(arguments.values().getFirst());
        interpreter.mayThrow(RUNTIME_EXCEPTION);
        String typeName = source.getTargets().isEmpty() || state().get(source.getTargets().first()) == null ? Types.name(type)
                : state().get(source.getTargets().first()).typeName;
        Integer single = source.singleTarget();
        IValue copy = null;
        if (single != null && state().get(single) instanceof HeapObject object && !interpreter.isUnstable(object)
                && object.model instanceof JavaArray array && array.getElements() != null) {
            INumberValue from = name.equals("copyOf") ? (INumberValue) Value.valueFactory(0) : asNumber(arguments.values().get(1));
            INumberValue to = asNumber(arguments.values().getLast());
            if (from.getInformation() && to.getInformation() && to.getValue() >= from.getValue() && from.getValue() >= 0
                    && to.getValue() <= array.getElements().size()) {
                copy = Value.getNewArayValue(new ArrayList<>(array.getElements().subList((int) from.getValue(), (int) to.getValue())));
            }
        }
        if (copy == null) {
            copy = Value.getNewArayValue(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN));
        }
        if (copy instanceof JavaArray array) {
            array.setFixedLength();
        }
        return interpreter.allocate(site, "copy", HeapObject.ofLibrary(typeName.endsWith("]") ? typeName : typeName + "[]", (IJavaArray) copy,
                interpreter.contentClosure(source).union(source.withTargets(List.of())).notNull()));
    }

    @NotNull
    private static INumberValue asNumber(@NotNull IValue value) {
        return value instanceof INumberValue number ? number : (INumberValue) Types.unknownPrimitive("int");
    }

    // ------------------ Constructors ------------------//

    @NotNull
    IValue construct(@NotNull Object site, @NotNull String typeName, @NotNull Arguments arguments, @Nullable Type type) {
        Class<?> library = classes.findLibraryClass(typeName);
        ReferenceValue given = referencesIn(arguments.values());
        if (library == null) {
            callUnknownLibrary(site, given, !typeName.isEmpty() && !typeName.equals("UNKNOWN"));
            HeapObject object = HeapObject.ofLibrary(typeName, null, given);
            object.escaped = true;
            return interpreter.allocate(site, "object", object);
        }
        String name = library.getName();
        if (library == String.class) {
            return arguments.values().size() == 1 && arguments.values().getFirst() instanceof IStringValue text ? text.copy() : unknownString();
        }
        if (Types.PRIMITIVE_OF_BOXED.containsKey(library.getSimpleName()) && library.getPackageName().equals("java.lang")) {
            return ReferenceValue.plainValueOrNull().notNull();     // a new object: not the same as an equal boxed value
        }
        boolean isThrowable = Throwable.class.isAssignableFrom(library);
        if (!isThrowable && !NO_THROW_CONSTRUCTIONS.contains(library.getSimpleName())) {
            raiseLibraryExceptions(library, null, arguments.values().size());
        }
        boolean asynchronous = isAsynchronous(library);
        if (asynchronous && library != Thread.class) {
            interpreter.escape(given);
        }
        HeapObject object = HeapObject.ofLibrary(name, LISTS.contains(name) ? newList(name, arguments, type) : null,
                Iterable.class.isAssignableFrom(library) || Map.class.isAssignableFrom(library) ? interpreter.contentClosure(given) : given);
        if (!isThrowable && !NO_CALLBACK_CONSTRUCTIONS.contains(library.getSimpleName()) && !given.getTargets().isEmpty()) {
            push(object.contents);
            runCallbacks(site, given, _ -> true, !Iterable.class.isAssignableFrom(library) && !Map.class.isAssignableFrom(library), null,
                    asynchronous);
            object.contents = (ReferenceValue) state().pop();
            if (object.model instanceof JavaArray array && array.getElements() != null && !array.getElements().isEmpty()) {
                array.setToUnknown();   // the callbacks could change the names of the elements
            }
        }
        return interpreter.allocate(site, "object", object);
    }

    /**
     * @return a new collection: empty if constructed without elements, with the elements of a collection argument.
     */
    @NotNull
    private IJavaArray newList(@NotNull String className, @NotNull Arguments arguments, @Nullable Type type) {
        de.jplag.java_cpg.ai.variables.Type innerType = type instanceof ObjectType objectType && objectType.getGenerics().size() == 1
                ? Types.toDomainType(objectType.getGenerics().getFirst())
                : new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN);
        IJavaArray collection;
        List<IValue> values = arguments.values();
        boolean isComparator = values.size() == 2;
        if (values.size() == 1 && values.getFirst() instanceof ReferenceValue reference) {
            isComparator = reference.getTargets().isEmpty()
                    || reference.getTargets().stream().map(state()::get).anyMatch(object -> object == null || !(object.model instanceof IJavaArray));
        }
        boolean ordersElements = className.equals("java.util.PriorityQueue");
        if (values.isEmpty() || values.getFirst() instanceof INumberValue || isComparator && ordersElements) {
            collection = Value.getNewArayValue(innerType, (INumberValue) Value.valueFactory(0));
        } else {
            collection = elementsOf(values.getFirst());
        }
        if (collection instanceof JavaArray array) {
            array.setCollectionKind(switch (className) {
                case "java.util.Stack", "java.util.Vector" -> JavaArray.CollectionKind.STACK;
                case "java.util.LinkedList", "java.util.ArrayDeque", "java.util.Deque", "java.util.Queue" -> JavaArray.CollectionKind.DEQUE;
                case "java.util.PriorityQueue" -> isComparator ? JavaArray.CollectionKind.PRIORITY_QUEUE_CUSTOM_ORDER
                        : JavaArray.CollectionKind.PRIORITY_QUEUE;
                default -> JavaArray.CollectionKind.LIST;
            });
        }
        return collection;
    }

    /**
     * Runs the constructor of a library class that a class of the program extends.
     */
    void runLibraryConstructor(@NotNull Object site, @NotNull String typeName, @NotNull ReferenceValue self, @NotNull Arguments arguments) {
        Class<?> library = classes.findLibraryClass(typeName);
        ReferenceValue given = referencesIn(arguments.values());
        addContents(self, given);
        if (library == null || isAsynchronous(library) && library != Thread.class) {
            callUnknownLibrary(site, given.union(self), true);
        } else if (!Throwable.class.isAssignableFrom(library) && !NO_THROW_CONSTRUCTIONS.contains(library.getSimpleName())) {
            raiseLibraryExceptions(library, null, arguments.values().size());
        }
    }

    private void addContents(@NotNull ReferenceValue receiver, @NotNull ReferenceValue given) {
        if (given.isNone()) {
            return;
        }
        for (int id : receiver.getTargets()) {
            if (state().get(id) != null) {
                HeapObject object = state().change(id);
                object.contents = object.contents.union(given);
                if (object.escaped) {
                    interpreter.escape(given);
                }
                if (object.fields.get(VIEWED) instanceof ReferenceValue viewed && !viewed.equals(receiver)) {
                    addContents(viewed, given);
                }
            }
        }
        if (receiver.mayBeUnknownObject()) {
            interpreter.escape(given);
        }
    }

    // ------------------ Calls on objects ------------------//

    /**
     * Calls a method of an array or library object.
     */
    @NotNull
    IValue callOnObject(@NotNull Object site, int id, @NotNull String name, @NotNull Arguments arguments, @Nullable Type type) {
        HeapObject object = state().get(id);
        if (object.model instanceof IJavaArray) {
            return callOnCollection(site, id, name, arguments, type);
        }
        Class<?> library = classes.findLibraryClass(object.typeName);
        if (library == null) {
            return callUnknown(site, name, new Arguments(withFirst(ReferenceValue.to(id), arguments.values()), null), type);
        }
        if (isReflectiveCall(library, name)) {
            return runUnknownCode(site, everyMethod(), false, type);
        }
        IValue known = null;
        if (library == java.util.Random.class && arguments.values().stream().allMatch(INumberValue.class::isInstance)) {
            known = ExpressionInterpreter.callModel(new de.jplag.java_cpg.ai.variables.objects.Random(), name, arguments.values(), type);
        }
        if (name.equals("equals") && arguments.values().getFirst() instanceof ReferenceValue other && other.isNull()) {
            return new BooleanValue(false);
        }
        return genericCall(site, id, library, name, arguments, type, known);
    }

    private static boolean isReflectiveCall(@Nullable Class<?> library, @NotNull String name) {
        return name.equals("invoke") && (library == null || library == java.lang.reflect.Method.class)
                || name.equals("newInstance") && (library == null || library == java.lang.reflect.Constructor.class || library == Class.class);
    }

    /**
     * @return code that calls every method and constructor of the program: the possible effects of reflection.
     */
    @NotNull
    private String everyMethod() {
        StringBuilder code = new StringBuilder();
        for (Record record : classes.getRecords()) {
            code.append("new ").append(record.getName().getLocalName()).append("();\n");
            for (Method method : record.getMethods()) {
                code.append(method.getName().getLocalName()).append("();\n");
            }
        }
        return code.toString();
    }

    @NotNull
    private static List<IValue> withFirst(@NotNull IValue first, @NotNull List<IValue> others) {
        List<IValue> all = new ArrayList<>(others);
        all.addFirst(first);
        return all;
    }

    /**
     * A call without a model for its effects.
     * @param receiver the receiver, null for a static method.
     * @param known the result if a model knows it.
     */
    @NotNull
    private IValue genericCall(@NotNull Object site, @Nullable Integer receiver, @NotNull Class<?> library, @NotNull String name,
            @NotNull Arguments arguments, @Nullable Type type, @Nullable IValue known) {
        ReferenceValue given = referencesIn(arguments.values());
        ReferenceValue self = receiver == null ? ReferenceValue.none() : ReferenceValue.to(receiver);
        boolean hasKnownResult = isKnown(known);
        if (!hasKnownResult && !NO_THROW_METHODS.contains(name)) {
            raiseLibraryExceptions(library, name, arguments.values().size());
        } else if (receiver != null && library.isInterface() && !READ_ONLY_METHODS.contains(name) && Iterable.class.isAssignableFrom(library)) {
            interpreter.mayThrow(UNSUPPORTED_OPERATION);
        }
        boolean isFluent = receiver != null && FLUENT_CLASSES.contains(library.getName());
        if (isFluent) {
            for (int i = 0; i < arguments.values().size(); i++) {
                push(self);
                interpreter.expressions.toText(arguments.values().get(i), arguments.typeOf(i));
                self = (ReferenceValue) state().pop();
            }
            return library == java.io.PrintStream.class || returnType(library, name, arguments.values().size()) == library ? self
                    : unknownResult(site, self, library, name, arguments.values().size(), type);
        }
        boolean asynchronous = isAsynchronous(library);
        if (asynchronous && (library != Thread.class || name.equals("start"))) {
            interpreter.escape(given.union(self));
        }
        addContents(self, given);
        if (receiver == null) {
            forgetCollections(given);
        } else {
            forgetArrays(given);
        }
        if (receiver != null && !READ_ONLY_METHODS.contains(name)) {
            state().change(receiver).markChanged();
            if (state().get(receiver).fields.get(VIEWED) instanceof ReferenceValue viewed) {
                forgetViewed(viewed);
            }
        }
        boolean isThreadQuery = library == Thread.class && !name.equals("start") && !name.equals("run");
        if (!NO_CALLBACK_METHODS.contains(name) && !isThreadQuery) {
            push(self);
            push(given);
            boolean ordersOrHashes = Iterable.class.isAssignableFrom(library) || Map.class.isAssignableFrom(library);
            Predicate<String> methods = ordersOrHashes && !name.equals("toString") ? Set.of("equals", "hashCode", "compareTo", "compare")::contains
                    : name.equals("toString") ? "toString"::equals : _ -> true;
            ReferenceValue results = runCallbacks(site, self.union(given), methods, !name.equals("toString"), null,
                    asynchronous && !name.equals("run"));
            given = (ReferenceValue) state().pop();
            self = (ReferenceValue) state().pop();
            given = given.union(results);
            addContents(self, results);
        }
        if (hasKnownResult) {
            return known;
        }
        return unknownResult(site, self.isNone() ? given : self, library, name, arguments.values().size(), type);
    }

    private static boolean isKnown(@Nullable IValue value) {
        return value instanceof INumberValue number && isRestricted(number) || value instanceof BooleanValue bool && bool.getInformation()
                || value instanceof IStringValue string && string.getInformation();
    }

    private static boolean isRestricted(@NotNull INumberValue number) {
        return number.getInformation() || !ValueJoin.isSame(number, ValueJoin.unknownLike(number));
    }

    /**
     * @param source the objects that can be part of the result.
     * @return the unknown result of a library method: something it was given before, or a new object.
     */
    @NotNull
    private IValue unknownResult(@NotNull Object site, @NotNull ReferenceValue source, @Nullable Class<?> library, @NotNull String name,
            int argumentCount, @Nullable Type type) {
        String primitive = Types.primitiveName(type);
        if (primitive != null) {
            return Types.unknownPrimitive(primitive);
        }
        if (Types.isString(type)) {
            return unknownString();
        }
        if (Types.unboxedName(type) != null) {
            return ReferenceValue.plainValueOrNull();
        }
        Class<?> returned = library == null ? null : returnType(library, name, argumentCount);
        if (returned == void.class) {
            return ReferenceValue.anything();
        }
        if (returned != null && returned.isPrimitive()) {
            return Types.unknownPrimitive(returned.getName());
        }
        if (returned == String.class) {
            return unknownString();
        }
        if (returned != null && Types.PRIMITIVE_OF_BOXED.containsKey(returned.getSimpleName()) && returned.getPackageName().equals("java.lang")) {
            return ReferenceValue.plainValueOrNull();
        }
        ReferenceValue contents = source.union(interpreter.contentClosure(source)).notNull();
        boolean escaped = source.mayBeUnknownObject()
                || source.getTargets().stream().map(state()::get).anyMatch(object -> object != null && object.isLibraryObject() && object.escaped);
        String typeName = returned != null && returned != Object.class ? returned.getTypeName() : Types.name(type);
        IJavaObject model = LISTS.contains(typeName) || typeName.endsWith("[]")
                ? Value.getNewArayValue(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN))
                : null;
        HeapObject object = HeapObject.ofLibrary(typeName, model, contents);
        boolean isView = VIEW_METHODS.contains(name)
                || source.getTargets().stream().map(state()::get).anyMatch(o -> o != null && o.fields.containsKey(VIEWED));
        if (isView) {
            object.fields.put(VIEWED, source);
        }
        object.escaped = escaped;
        push(contents);
        ReferenceValue created = interpreter.allocate(site, "result", object);
        contents = (ReferenceValue) state().pop();
        boolean isNewObject = returned != null && returned != Object.class && (LISTS.contains(typeName) || returned.isArray()
                || Set.of("iterator", "stream", "keySet", "entrySet", "values", "sorted").contains(name));
        ReferenceValue result = isNewObject ? created : contents.union(created).orPlainValue();
        if (escaped) {
            result = result.orUnknownObject();
        }
        return NEVER_NULL_METHODS.contains(name) ? result : result.orNull();
    }

    /**
     * @return the type that all methods of the class with the name return, null if it is not clear.
     */
    @Nullable
    private static Class<?> returnType(@NotNull Class<?> library, @NotNull String name, int argumentCount) {
        Class<?> found = null;
        for (java.lang.reflect.Method method : library.getMethods()) {
            if (!method.getName().equals(name) || method.isBridge()
                    || method.getParameterCount() != argumentCount && !(method.isVarArgs() && argumentCount >= method.getParameterCount() - 1)) {
                continue;
            }
            if (found != null && found != method.getReturnType()) {
                return null;
            }
            found = method.getReturnType();
        }
        return found;
    }

    /**
     * The exceptions a library method or constructor declares, and unchecked exceptions.
     * @param name the method name, null for the constructor.
     */
    private void raiseLibraryExceptions(@NotNull Class<?> library, @Nullable String name, int argumentCount) {
        Executable[] executables = name == null ? library.getConstructors() : library.getMethods();
        Set<String> declared = new HashSet<>(Set.of(RUNTIME_EXCEPTION));
        for (Executable executable : executables) {
            if ((name == null || executable.getName().equals(name)) && executable.getParameterCount() == argumentCount) {
                for (Class<?> exception : executable.getExceptionTypes()) {
                    declared.add(exception.getName());
                }
            }
        }
        declared.forEach(interpreter::mayThrow);
    }

    /**
     * Whether objects of the class call methods of the program at any time, e.g. in another thread.
     */
    private static boolean isAsynchronous(@NotNull Class<?> library) {
        String name = library.getName();
        return Thread.class.isAssignableFrom(library) || java.util.concurrent.Executor.class.isAssignableFrom(library)
                || java.util.concurrent.Future.class.isAssignableFrom(library) || java.util.concurrent.CompletionStage.class.isAssignableFrom(library)
                || java.util.Timer.class.isAssignableFrom(library) || java.util.TimerTask.class.isAssignableFrom(library) || library == Runtime.class
                || library == java.util.concurrent.Executors.class || name.startsWith("javax.swing.") || name.startsWith("java.awt.")
                || name.startsWith("java.lang.Thread") || name.startsWith("java.lang.reflect.") || library == Class.class;
    }

    // ------------------ Arrays and lists ------------------//

    @NotNull
    private IValue callOnCollection(@NotNull Object site, int id, @NotNull String name, @NotNull Arguments arguments, @Nullable Type type) {
        HeapObject object = state().get(id);
        boolean isArray = object.typeName.endsWith("[]");
        List<IValue> values = new ArrayList<>(arguments.values());
        boolean isReadOnly = READ_ONLY_METHODS.contains(name);
        if (object.typeName.equals(IMMUTABLE_LIST) && !isReadOnly && classHas(List.class, name) || object.typeName.equals(ARRAY_LIST_VIEW)
                && Set.of("add", "remove", "clear", "addAll", "removeIf", "addFirst", "addLast", "removeFirst", "removeLast").contains(name)) {
            throw interpreter.throwException(UNSUPPORTED_OPERATION, null);
        }
        if (name.equals("equals") && !(values.getFirst() instanceof ReferenceValue)) {
            return new BooleanValue(false);
        }
        if (name.equals("equals") && isArray || name.equals("equals") && values.getFirst() instanceof ReferenceValue other && other.isNull()) {
            java.lang.Boolean same = interpreter.expressions.isSameObject(ReferenceValue.to(id), (ReferenceValue) values.getFirst());
            return same == null ? new BooleanValue() : new BooleanValue(same);
        }
        if (name.equals("getClass") || name.equals("hashCode")) {
            runCallbacks(site, ReferenceValue.to(id), name::equals, false, null, false);
            return name.equals("hashCode") ? Types.unknownPrimitive("int") : ReferenceValue.anything().notNull();
        }
        checkElementAccess(object, name, values);
        ReferenceValue given = referencesIn(values);
        boolean addsAll = name.equals("addAll") || name.equals("containsAll") || name.equals("removeAll") || name.equals("retainAll");
        if (addsAll) {
            given = interpreter.contentClosure(given);
        }
        ReferenceValue lambdas = ReferenceValue.toAny(given.getTargets().stream().filter(this::isLambda).toList());
        IValue element = interpreter.readElement(ReferenceValue.to(id), null, null);
        if (!isReadOnly || !NO_CALLBACK_METHODS.contains(name)) {
            boolean keepsArgument = !isReadOnly && !name.equals("remove") && !name.startsWith("removeAll") && !name.equals("retainAll");
            if (keepsArgument) {
                addContents(ReferenceValue.to(id), given);
            }
        }
        // lambdas and comparators run before the elements are changed; they run again when a lazy stream ends
        if (!isArray || !lambdas.getTargets().isEmpty() || name.equals("sort") || name.equals("toString")) {
            boolean comparesElements = !NO_CALLBACK_METHODS.contains(name) || object.typeName.equals("java.util.PriorityQueue");
            if (comparesElements && !isSimpleAdd(object, name) || !lambdas.getTargets().isEmpty()) {
                push(ReferenceValue.to(id));
                values.forEach(this::push);
                Predicate<String> methods = name.equals("toString") ? "toString"::equals
                        : isStream(object) ? _ -> true : Set.of("equals", "hashCode", "compareTo", "compare")::contains;
                push(element);
                ReferenceValue results = runCallbacks(site, ReferenceValue.to(id).union(given), methods, !name.equals("toString"), element, false);
                element = state().pop();
                for (int i = values.size() - 1; i >= 0; i--) {
                    values.set(i, state().pop());
                }
                id = ((ReferenceValue) state().pop()).getTargets().first();     // can be a summary now
                if (!lambdas.getTargets().isEmpty()) {
                    addContents(ReferenceValue.to(id), results);
                }
                object = state().get(id);
            }
        }
        if (name.equals("forEach")) {
            return ReferenceValue.anything();
        }
        if (name.equals("toArray") && !given.getTargets().isEmpty()) {    // fills the given array if it is large enough
            for (int target : given.getTargets()) {
                if (!isLambda(target)) {
                    addContents(ReferenceValue.to(target), interpreter.contentClosure(object.contents));
                    interpreter.forgetElements(target);
                }
            }
        }
        if (interpreter.asynchronous && !isReadOnly) {
            interpreter.markElementsUnstable();
        }
        if (!isReadOnly && object.fields.get(VIEWED) instanceof ReferenceValue viewed) {
            forgetViewed(viewed);
        }
        if (VIEW_METHODS.contains(name)) {
            return unknownResult(site, ReferenceValue.to(id), List.class, name, values.size(), type);
        }
        boolean isHead = RETURNS_NULL_IF_EMPTY.contains(name) && !object.typeName.equals("java.util.Stack");
        boolean mayBeEmpty = isHead && (interpreter.isUnstable(object) || object.fields.containsKey(VIEWED)
                || !(interpreter.expressions.lengthOf(object) instanceof INumberValue length
                        && ExpressionInterpreter.isTrue(ExpressionInterpreter.binaryOperation(length, ">", Value.valueFactory(0)))));
        IValue result = callCollectionModel(site, id, name, arguments, values, type);
        return mayBeEmpty ? ValueJoin.join(result, ReferenceValue.nullReference()) : result;
    }

    private static boolean classHas(@NotNull Class<?> library, @NotNull String methodName) {
        return Arrays.stream(library.getMethods()).anyMatch(method -> method.getName().equals(methodName));
    }

    private static boolean isStream(@NotNull HeapObject object) {
        return object.typeName.startsWith("java.util.stream.");
    }

    private static boolean isSimpleAdd(@NotNull HeapObject object, @NotNull String name) {
        return Set.of("add", "addAll", "offer", "push", "poll", "fill").contains(name) && !object.typeName.equals("java.util.PriorityQueue");
    }

    private boolean isLambda(int id) {
        return state().get(id) != null && state().get(id).lambda != null;
    }

    private void checkElementAccess(@NotNull HeapObject object, @NotNull String name, @NotNull List<IValue> values) {
        IValue length = interpreter.expressions.lengthOf(object);
        boolean usesIndex = !values.isEmpty() && Set.of("get", "set", "elementAt").contains(name)
                || name.equals("remove") && values.size() == 1 && values.getFirst() instanceof INumberValue
                || name.equals("add") && values.size() == 2;
        if (usesIndex) {
            boolean inBounds = values.getFirst() instanceof INumberValue index && length instanceof INumberValue
                    && ExpressionInterpreter.isTrue(ExpressionInterpreter.binaryOperation(index, ">=", Value.valueFactory(0)))
                    && ExpressionInterpreter.isTrue(ExpressionInterpreter.binaryOperation(index, name.equals("add") ? "<=" : "<", length));
            if (!inBounds) {
                interpreter.mayThrow(INDEX_OUT_OF_BOUNDS);
            }
        } else if (NEEDS_ELEMENT.contains(name) && values.isEmpty()) {
            boolean hasElement = length instanceof INumberValue number
                    && ExpressionInterpreter.isTrue(ExpressionInterpreter.binaryOperation(number, ">", Value.valueFactory(0)));
            boolean isEmpty = length instanceof INumberValue number && number.getInformation() && number.getValue() == 0;
            boolean returnsNull = name.equals("peek") && !object.typeName.equals("java.util.Stack");
            String exception = object.typeName.equals("java.util.Stack") ? "java.util.EmptyStackException" : "java.util.NoSuchElementException";
            if (isEmpty && !returnsNull) {
                throw interpreter.throwException(exception, null);
            }
            if (!hasElement && !returnsNull) {
                interpreter.mayThrow(exception);
            }
        } else if (!NO_THROW_METHODS.contains(name) && !READ_ONLY_METHODS.contains(name) && !name.equals("fill") && !name.equals("sort")) {
            interpreter.mayThrow(RUNTIME_EXCEPTION);
        }
    }

    @NotNull
    private IValue callCollectionModel(@NotNull Object site, int id, @NotNull String name, @NotNull Arguments arguments, @NotNull List<IValue> values,
            @Nullable Type type) {
        boolean certain = !State.isSummary(id);
        HeapObject object = state().get(id);
        boolean unstable = interpreter.isUnstable(object) || object.fields.containsKey(VIEWED);
        boolean isArray = object.typeName.endsWith("[]");
        if (isArray && name.equals("clone")) {
            HeapObject copy = object.copy();
            copy.unstable = false;
            copy.escaped = false;
            if (unstable) {
                ((IJavaArray) copy.model).setToUnknown();
            }
            return interpreter.allocate(site, "copy", copy);
        }
        // the head of an empty queue is null
        if (RETURNS_NULL_IF_EMPTY.contains(name) && !object.typeName.equals("java.util.Stack") && !unstable
                && interpreter.expressions.lengthOf(object) instanceof INumberValue length && length.getInformation() && length.getValue() == 0) {
            return ReferenceValue.nullReference();
        }
        List<IValue> modelArguments = new ArrayList<>();
        for (IValue value : values) {
            boolean isCollection = name.endsWith("All") && !name.equals("replaceAll");
            modelArguments.add(isCollection ? elementsOf(value) : value);
        }
        String modelMethod = name;
        if (name.equals("remove") && values.size() == 1 && Types.unboxedName(arguments.typeOf(0)) != null) {
            modelMethod = "removeFirstOccurrence";      // remove(Object) and not remove(int)
        }
        boolean isReadOnly = READ_ONLY_METHODS.contains(name);
        IJavaArray model = (IJavaArray) object.model;
        IJavaArray changed = isReadOnly ? model : certain ? (IJavaArray) state().change(id).model : (IJavaArray) model.copy();
        boolean keepsElements = !(isArray && name.equals("sort")) || hasSortableElements(changed) && values.isEmpty();
        IValue result = keepsElements ? ExpressionInterpreter.callModel(changed, modelMethod, modelArguments, type) : null;
        if (!isReadOnly) {
            if (!name.equals("set") && !name.equals("sort")) {
                state().change(id).markChanged();
            }
            if (result == null || unstable) {
                changed.setToUnknown();
            }
            if (!certain) {
                HeapObject other = object.copy();
                other.model = changed;
                state().change(id).merge(other, ValueJoin::join);
            }
        }
        object = state().get(id);
        if (result == changed) {
            return ReferenceValue.to(id);
        }
        Class<?> library = isArray ? Arrays.class : classes.findLibraryClass(object.typeName);
        Class<?> returned = library == null ? null : returnType(library, name, values.size());
        // e.g. get() of a list of lists returns one of the known lists and not a new one
        boolean returnsElement = returned == Object.class || returned == Comparable.class;
        if (result instanceof IJavaArray array && !returnsElement) {
            if (unstable) {
                array.setToUnknown();
            }
            return newCollection(site, object, array, name);
        }
        boolean isPlain = result instanceof INumberValue || result instanceof BooleanValue || result instanceof IStringValue
                || result instanceof ReferenceValue;
        if (isPlain && !unstable) {
            return result;
        }
        if (returned == void.class) {
            return ReferenceValue.anything();
        }
        if (returned != null && (returned.isPrimitive() || returned == String.class)) {
            return returned == String.class ? unknownString() : Types.unknownPrimitive(returned.getName());
        }
        if (returned != null && !returnsElement) {
            return unknownResult(site, ReferenceValue.to(id), library, name, values.size(), type);
        }
        IValue content = interpreter.unknownContent(object, type);
        return isStream(object) || object.fields.containsKey(VIEWED) && content instanceof ReferenceValue
                ? ValueJoin.join(content, interpreter.contentClosure(object.contents))
                : content;
    }

    private static boolean hasSortableElements(@NotNull IJavaArray array) {
        return array instanceof JavaArray known && known.getElements() != null
                && (known.getElements().stream().allMatch(element -> element instanceof INumberValue number && number.getInformation())
                        || known.getElements().stream()
                                .allMatch(element -> element instanceof IStringValue text && text.getInformation() && text.getValue() != null));
    }

    @NotNull
    private ReferenceValue newCollection(@NotNull Object site, @NotNull HeapObject source, @NotNull IJavaArray model, @NotNull String name) {
        String typeName;
        if (name.equals("toArray")) {
            typeName = "java.lang.Object[]";
            if (model instanceof JavaArray array) {
                array.setFixedLength();
            }
        } else if (name.equals("stream") || isStream(source) && !name.equals("collect") && !name.equals("toList")) {
            typeName = "java.util.stream.Stream";
        } else {
            typeName = name.equals("toList") ? IMMUTABLE_LIST : "java.util.ArrayList";
        }
        ReferenceValue contents = isStream(source) || source.fields.containsKey(VIEWED) ? interpreter.contentClosure(source.contents)
                : source.contents;
        return interpreter.allocate(site, "result", HeapObject.ofLibrary(typeName, model, contents));
    }

    private void forgetCollections(@NotNull ReferenceValue references) {
        for (int id : references.getTargets()) {
            if (state().get(id) != null && state().get(id).model instanceof IJavaArray) {
                interpreter.forgetElements(id);
            }
        }
    }

    private void forgetArrays(@NotNull ReferenceValue references) {
        for (int id : references.getTargets()) {
            if (state().get(id) != null && state().get(id).typeName.endsWith("[]")) {
                interpreter.forgetElements(id);
            }
        }
    }

    private void forgetViewed(@NotNull ReferenceValue viewed) {
        withViewed(viewed).getTargets().forEach(interpreter::forgetElements);
    }

    /**
     * @return the collections and the collections whose content they show, e.g. the map of a key set.
     */
    @NotNull
    ReferenceValue withViewed(@NotNull ReferenceValue collections) {
        Set<Integer> seen = new HashSet<>();
        List<Integer> open = new ArrayList<>(collections.getTargets());
        while (!open.isEmpty()) {
            int id = open.removeLast();
            if (state().get(id) != null && seen.add(id) && state().get(id).fields.get(VIEWED) instanceof ReferenceValue next) {
                open.addAll(next.getTargets());
            }
        }
        return ReferenceValue.toAny(seen);
    }

    private void forgetEscapedCollections() {
        for (int id : state().objects()) {
            if (state().get(id).escaped && state().get(id).model instanceof IJavaArray) {
                interpreter.forgetElements(id);
            }
        }
    }

    // ------------------ Calls on strings and numbers ------------------//

    /**
     * Calls a method of a string or of a boxed number, char or boolean.
     */
    @NotNull
    IValue callOnPlainValue(@NotNull Object site, @NotNull IValue receiver, @Nullable Type receiverType, @NotNull String name,
            @NotNull Arguments arguments, @Nullable Type type) {
        List<IValue> values = arguments.values();
        if (receiver instanceof IStringValue string) {
            interpreter.expressions.dereferenceString(string);
            return callOnString(site, string, name, arguments, type);
        }
        IValue first = values.isEmpty() ? null : values.getFirst();
        switch (name) {
            case "intValue", "longValue", "doubleValue", "floatValue", "shortValue", "byteValue" -> {
                return receiver instanceof INumberValue ? Value.convertToPrimitive(receiver, name.substring(0, name.length() - "Value".length()))
                        : Types.unknownPrimitive(name.substring(0, name.length() - "Value".length()));
            }
            case "charValue", "booleanValue" -> {
                return receiver;
            }
            case "toString" -> {
                return interpreter.expressions.toText(receiver, receiverType);
            }
            case "equals" -> {
                if (first != null) {
                    java.lang.Boolean equal = JavaArray.knownEquals(receiver, first);
                    boolean isNull = Boolean.TRUE.equals(Value.nullness(first));
                    return isNull ? new BooleanValue(false) : equal == null ? new BooleanValue() : new BooleanValue(equal);
                }
            }
            case "compareTo", "compare" -> {
                if (first instanceof ReferenceValue reference) {
                    interpreter.expressions.dereference(reference);
                } else if (first != null) {
                    return ExpressionInterpreter
                            .withFallback(() -> receiver.binaryOperation("compareTo", first) instanceof INumberValue number ? number
                                    : Types.unknownPrimitive("int"), () -> Types.unknownPrimitive("int"));
                }
                return Types.unknownPrimitive("int");
            }
            case "hashCode" -> {
                return Types.unknownPrimitive("int");
            }
            default -> {
                // e.g. isNaN
            }
        }
        return unknownResult(site, ReferenceValue.none(), boxedClass(receiver), name, values.size(), type);
    }

    @NotNull
    private static Class<?> boxedClass(@NotNull IValue value) {
        return switch (value.getType().getTypeEnum()) {
            case LONG -> Long.class;
            case FLOAT -> Double.class;
            case CHAR -> Character.class;
            case BOOLEAN -> Boolean.class;
            default -> Integer.class;
        };
    }

    @NotNull
    private IValue callOnString(@NotNull Object site, @NotNull IStringValue string, @NotNull String name, @NotNull Arguments arguments,
            @Nullable Type type) {
        List<IValue> values = new ArrayList<>(arguments.values());
        String text = string.getInformation() ? string.getValue() : null;
        String other = values.size() == 1 && values.getFirst() instanceof IStringValue argument && argument.getInformation() ? argument.getValue()
                : null;
        if (name.equals("equals") && values.size() == 1) {
            if (Boolean.TRUE.equals(Value.nullness(values.getFirst()))) {
                return new BooleanValue(false);
            }
            if (values.getFirst() instanceof ReferenceValue) {
                return new BooleanValue();
            }
        }
        IValue result = switch (name) {
            case "toString", "intern" -> (IValue) string;
            case "compareTo" -> text != null && other != null ? Value.valueFactory(text.compareTo(other)) : Types.unknownPrimitive("int");
            case "compareToIgnoreCase" -> text != null && other != null ? Value.valueFactory(text.compareToIgnoreCase(other))
                    : Types.unknownPrimitive("int");
            case "hashCode" -> text != null ? Value.valueFactory(text.hashCode()) : Types.unknownPrimitive("int");
            case "strip" -> text != null ? Value.valueFactory(text.strip()) : unknownString();
            case "stripLeading" -> text != null ? Value.valueFactory(text.stripLeading()) : unknownString();
            default -> null;
        };
        if (result == null && values.stream().noneMatch(ReferenceValue.class::isInstance)) {
            result = ExpressionInterpreter.callModel(string, name, values, type);
        }
        boolean isKnown = isKnown(result) || result instanceof JavaArray array && array.getElements() != null;
        if (!isKnown && !NO_THROW_METHODS.contains(name)) {
            boolean usesIndex = Set.of("charAt", "substring", "codePointAt").contains(name);
            interpreter.mayThrow(usesIndex ? "java.lang.StringIndexOutOfBoundsException" : RUNTIME_EXCEPTION);
        }
        if (name.equals("formatted")) {
            runCallbacks(site, referencesIn(values), "toString"::equals, true, null, false);
        }
        if (result instanceof IJavaArray model) {
            if (model instanceof JavaArray array) {
                array.setFixedLength();
            }
            String typeName = name.equals("chars") ? "java.util.stream.IntStream" : name.equals("toCharArray") ? "char[]" : "java.lang.String[]";
            return interpreter.allocate(site, "result", HeapObject.ofLibrary(typeName, model, ReferenceValue.none()));
        }
        Class<?> returned = returnType(String.class, name, values.size());
        boolean fits = returned != null && (returned == String.class ? result instanceof IStringValue
                : returned == boolean.class ? result instanceof BooleanValue : returned.isPrimitive() && result instanceof INumberValue);
        return fits || isKnown ? result : unknownResult(site, referencesIn(values), String.class, name, values.size(), type);
    }

    /**
     * Calls a method of a string or boxed value of which only the static type is known.
     */
    @NotNull
    IValue callOnUnknownValue(@NotNull Object site, @Nullable Type receiverType, @NotNull String name, @NotNull Arguments arguments,
            @Nullable Type type) {
        String unboxed = Types.unboxedName(receiverType);
        if (unboxed != null) {
            return callOnPlainValue(site, Types.unknownPrimitive(unboxed), receiverType, name, arguments, type);
        }
        Class<?> library = receiverType == null ? null : classes.findLibraryClass(Types.name(receiverType));
        if (!NO_THROW_METHODS.contains(name)) {
            interpreter.mayThrow(RUNTIME_EXCEPTION);
        }
        ReferenceValue given = referencesIn(arguments.values());
        if (library == null || library == Object.class || library == Comparable.class) {
            return switch (name) {
                case "toString" -> unknownString();
                case "equals" -> new BooleanValue();
                case "hashCode", "compareTo", "length" -> Types.unknownPrimitive("int");
                default -> unknownResult(site, given, null, name, arguments.values().size(), type);
            };
        }
        return unknownResult(site, given, library, name, arguments.values().size(), type);
    }

    // ------------------ Calls of unknown methods ------------------//

    /**
     * Calls a method of an object that the analysis does not know.
     * @param receiver the other possible kinds of the receiver.
     * @param className the static type of the receiver.
     */
    @NotNull
    IValue callOnUnknownObject(@NotNull Object site, @NotNull ReferenceValue receiver, @NotNull String className, @NotNull String name,
            @NotNull Arguments arguments, @Nullable Type type) {
        Class<?> library = classes.findLibraryClass(className);
        ReferenceValue given = referencesIn(arguments.values());
        interpreter.escape(given);
        forgetCollections(given);
        if (!READ_ONLY_METHODS.contains(name)) {
            forgetEscapedCollections();
        }
        if (!NO_CALLBACK_METHODS.contains(name) || hasLambda(given)) {
            runCallbacks(site, given, _ -> true, true, null, library != null && isAsynchronous(library));
        }
        if (isReflectiveCall(library, name)) {
            return runUnknownCode(site, everyMethod(), false, type);
        }
        if (!NO_THROW_METHODS.contains(name)) {
            if (library != null) {
                raiseLibraryExceptions(library, name, arguments.values().size());
            } else {
                interpreter.mayThrow(Interpreter.UNKNOWN_EXCEPTION);
            }
        }
        Class<?> returned = library == null ? null : returnType(library, name, arguments.values().size());
        if (returned == null && classHas(Object.class, name)) {
            returned = returnType(Object.class, name, arguments.values().size());
        }
        if (Types.isUnknown(type) && returned != null && returned != void.class && (returned.isPrimitive() || returned == String.class)) {
            return returned == String.class ? unknownString() : Types.unknownPrimitive(returned.getName());
        }
        return Types.unknown(type);
    }

    private boolean hasLambda(@NotNull ReferenceValue references) {
        return references.getTargets().stream().anyMatch(this::isLambda);
    }

    /**
     * Calls a method about which nothing is known, e.g. of a library that is not part of the JDK.
     */
    @NotNull
    IValue callUnknown(@NotNull Object site, @NotNull String name, @NotNull Arguments arguments, @Nullable Type type) {
        ReferenceValue given = referencesIn(arguments.values());
        if (interpreter.singleMethod) {
            interpreter.escape(given);
            interpreter.forgetHeap();
        } else {
            callUnknownLibrary(site, given, true);
        }
        interpreter.mayThrow(Interpreter.UNKNOWN_EXCEPTION);
        return Types.unknown(type);
    }

    private void callUnknownLibrary(@NotNull Object site, @NotNull ReferenceValue given, boolean asynchronous) {
        interpreter.escape(given);
        interpreter.mayThrow(Interpreter.UNKNOWN_EXCEPTION);
        if (interpreter.singleMethod) {
            interpreter.forgetHeap();
            return;
        }
        forgetEscapedCollections();
        for (int id : state().objects()) {
            if (state().get(id).escaped && state().get(id).isLibraryObject()) {
                state().change(id).unstable = true;
            }
        }
        runCallbacks(site, given, _ -> true, true, null, asynchronous);
    }

    /**
     * Calls a method that an object of the program, or a lambda, inherits from a library class.
     */
    @NotNull
    IValue callInherited(@NotNull Object site, @NotNull ReferenceValue self, @NotNull String name, @NotNull Arguments arguments,
            @Nullable Type type) {
        ReferenceValue given = referencesIn(arguments.values());
        if (interpreter.singleMethod) {
            return callUnknown(site, name, arguments, type);
        }
        HeapObject object = self.getTargets().isEmpty() ? null : state().get(self.getTargets().first());
        Class<?> library = Object.class;
        boolean allKnown = true;
        if (object != null && object.record != null) {
            for (String supertype : classes.librarySupertypes(object.record)) {
                Class<?> candidate = classes.findLibraryClass(supertype);
                allKnown &= candidate != null;
                if (candidate != null && (library == Object.class || classHas(candidate, name) && !classHas(library, name))) {
                    library = candidate;
                }
            }
        }
        if (name.equals("clone") && object != null && object.record != null) {
            HeapObject copy = object.copy();
            copy.escaped = false;
            interpreter.mayThrow("java.lang.CloneNotSupportedException");
            return interpreter.allocate(site, "clone", copy);
        }
        if (Set.of("getClass", "notify", "notifyAll", "wait", "hashCode", "equals").contains(name)) {
            if (name.equals("wait") && interpreter.asynchronous) {
                interpreter.mayThrow("java.lang.InterruptedException");
            }
            return unknownResult(site, ReferenceValue.none(), Object.class, name, arguments.values().size(), type);
        }
        addContents(self, given);
        boolean startsThread = isAsynchronous(library) && (name.equals("start") || !Thread.class.isAssignableFrom(library));
        boolean isThreadQuery = Thread.class.isAssignableFrom(library) && !name.equals("start");
        Predicate<String> methods = _ -> true;
        if (Throwable.class.isAssignableFrom(library)) {
            methods = name.equals("toString") || name.equals("printStackTrace") ? Set.of("toString", "getMessage", "getLocalizedMessage")::contains
                    : name.equals("getLocalizedMessage") ? "getMessage"::equals : _ -> false;
        } else if (startsThread && Thread.class.isAssignableFrom(library)) {
            methods = "run"::equals;
        } else if (isThreadQuery || name.equals("toString") && library.isInterface() || library == Object.class) {
            methods = _ -> false;
        }
        if (object != null && object.lambda != null) {
            methods = _ -> false;       // andThen, reversed, ...: the lambda runs when the result is used
        }
        push(self);
        push(given);
        if (startsThread || !allKnown) {
            interpreter.escape(self.union(given));
        }
        runCallbacks(site, self.union(given), methods, object == null || object.lambda == null, null, startsThread || !allKnown);
        given = (ReferenceValue) state().pop();
        ReferenceValue current = (ReferenceValue) state().pop();
        if (!NO_THROW_METHODS.contains(name) && !Throwable.class.isAssignableFrom(library) && !(object != null && object.lambda != null)) {
            raiseLibraryExceptions(library, name, arguments.values().size());
        }
        return unknownResult(site, current.union(given), library == Object.class && object != null && object.lambda != null ? null : library, name,
                arguments.values().size(), type);
    }

    /**
     * Runs a reference to a library method, e.g. Integer::parseInt or String::length.
     */
    @NotNull
    IValue callMethodReference(@NotNull Object site, @NotNull String qualifier, @NotNull String name, @NotNull Arguments arguments,
            @Nullable Type type) {
        Class<?> library = classes.findLibraryClass(qualifier);
        int count = arguments.values().size();
        boolean isStatic = library != null && Arrays.stream(library.getMethods()).anyMatch(method -> method.getName().equals(name)
                && Modifier.isStatic(method.getModifiers()) && (method.getParameterCount() == count || method.isVarArgs()));
        if (isStatic || arguments.values().isEmpty()) {
            return callStatic(site, qualifier, name, arguments, type);
        }
        return calls().invoke(site, arguments.values().getFirst(), null, name, null, new Arguments(arguments.values().subList(1, count), null), type);
    }

    // ------------------ Callbacks ------------------//

    @NotNull
    private static ReferenceValue referencesIn(@NotNull List<IValue> values) {
        ReferenceValue references = ReferenceValue.none();
        for (IValue value : values) {
            if (value instanceof ReferenceValue reference) {
                references = references.union(reference.notNull().notPlainValue());
            }
        }
        return references;
    }

    /**
     * Runs code of the program that a library can call, any number of times in any order.
     * @param site the call of the library.
     * @param given the objects the library knows; also everything in collections among them.
     * @param methods the names of the methods that can be called.
     * @param runsLambdas whether lambdas can be called.
     * @param element the argument of the lambdas if known.
     * @param asynchronous whether the code runs at an unknown time.
     * @return the objects the code returned.
     */
    @NotNull
    private ReferenceValue runCallbacks(@NotNull Object site, @NotNull ReferenceValue given, @NotNull Predicate<String> methods, boolean runsLambdas,
            @Nullable IValue element, boolean asynchronous) {
        if (interpreter.singleMethod || callbacksOf(site, given, methods, runsLambdas, element).isEmpty()) {
            return ReferenceValue.none();
        }
        if (asynchronous) {
            interpreter.escape(interpreter.contentClosure(given));
        }
        boolean wasAsynchronous = interpreter.asynchronous;
        interpreter.asynchronous |= asynchronous;
        Interpreter.ExceptionHandler threadBoundary = asynchronous ? interpreter.enterExceptionHandler() : null;
        try {
            push(given);
            push(element == null ? ReferenceValue.none() : element);
            push(ReferenceValue.none());
            Object loop = callbackLoops.computeIfAbsent(site, _ -> new Object());
            interpreter.repeat(loop, start -> interpreter.run(start, () -> {
                ReferenceValue current = (ReferenceValue) state().peek(2);
                IValue result = interpreter.alternatives(callbacksOf(site, current, methods, runsLambdas, element == null ? null : state().peek(1)));
                IValue results = ValueJoin.join(state().pop(), result);
                ReferenceValue returned = results instanceof ReferenceValue reference ? reference : ReferenceValue.none().orPlainValue();
                // the library can also call methods of the returned objects, e.g. of an iterator
                IValue argument = state().pop();
                ReferenceValue known = (ReferenceValue) state().pop();
                push(known.union(returned.notNull().notPlainValue()));
                push(argument);
                push(returned);
            }));
            ReferenceValue results = (ReferenceValue) state().pop();
            state().pop();
            state().pop();
            return results.notNull();
        } finally {
            interpreter.asynchronous = wasAsynchronous;
            if (threadBoundary != null) {
                interpreter.leaveExceptionHandler(threadBoundary);
            }
        }
    }

    @NotNull
    private List<Supplier<IValue>> callbacksOf(@NotNull Object site, @NotNull ReferenceValue given, @NotNull Predicate<String> methods,
            boolean runsLambdas, @Nullable IValue element) {
        ReferenceValue known = interpreter.contentClosure(given);
        Set<Integer> targets = new java.util.TreeSet<>(known.getTargets());
        if (known.mayBeUnknownObject()) {
            state().objects().stream().filter(id -> state().get(id).escaped && state().get(id).initialization == null).forEach(targets::add);
        }
        ReferenceValue possibleArguments = known.orNull().orPlainValue();
        if (interpreter.asynchronous || known.getTargets().stream().map(state()::get).anyMatch(object -> object != null && object.escaped)) {
            possibleArguments = possibleArguments.orUnknownObject();
        }
        ReferenceValue argument = possibleArguments;
        List<Supplier<IValue>> callbacks = new ArrayList<>();
        for (int id : targets) {
            HeapObject object = state().get(id);
            if (object == null) {
                continue;
            }
            if (object.lambda != null && runsLambdas) {
                int count = parameterCount(object.lambda);
                List<IValue> values = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    values.add(element != null && !(element instanceof ReferenceValue) ? element
                            : element instanceof ReferenceValue reference ? reference.union(argument) : argument);
                }
                // a fold passes results of the lambda, too
                boolean isFold = count > 1 && element != null;
                List<IValue> passed = isFold ? values.stream().map(ValueJoin::unknownLike).toList() : values;
                callbacks.add(() -> calls().runLambda(site, id, new Arguments(passed, null)));
            } else if (object.record != null) {
                for (Method method : classes.methodsCalledByLibrary(object.record)) {
                    if (methods.test(method.getName().getLocalName())) {
                        callbacks.add(
                                () -> calls().runMethod(site, method, ReferenceValue.to(id), unknownArguments(method.getParameters(), argument)));
                    }
                }
            }
        }
        return callbacks;
    }

    private static int parameterCount(@NotNull Lambda lambda) {
        return lambda.getFunction() == null ? 0 : lambda.getFunction().getParameters().size();
    }

    @NotNull
    private static Arguments unknownArguments(@NotNull List<Parameter> parameters, @NotNull ReferenceValue possible) {
        List<IValue> values = new ArrayList<>();
        for (Parameter parameter : parameters) {
            IValue unknown = Types.unknown(parameter.getType());
            values.add(unknown instanceof ReferenceValue && Types.unboxedName(parameter.getType()) == null ? possible : unknown);
        }
        return new Arguments(values, null);
    }

    // ------------------ Code that the CPG does not translate ------------------//

    /**
     * Runs an expression or statement that the CPG does not translate, e.g. a switch expression or a local class.
     */
    void runUntranslatedCode(@NotNull ProblemExpression problem) {
        String text = null;
        Node node = problem;
        while (node != null && (text == null || text.isBlank())) {
            text = node.getCode();
            node = node.getAstParent();
        }
        if (text == null) {
            return;
        }
        String code = STRINGS_AND_COMMENTS.matcher(text).replaceAll("0");
        Matcher localClass = LOCAL_CLASS.matcher(code);
        StringBuilder classBodies = new StringBuilder();
        int end = 0;
        while (localClass.find(end)) {
            end = closingBrace(code, localClass.end());
            classBodies.append(code, localClass.start(), end).append('\n');
        }
        if (!classBodies.isEmpty()) {
            runUnknownCode(problem, classBodies.toString(), true, null);
        }
        if (classBodies.isEmpty() || Pattern.compile("\\bswitch\\b").matcher(code).find()
                && !(problem.getAstParent() instanceof de.fraunhofer.aisec.cpg.graph.expressions.Block)) {
            runUnknownCode(problem, code, false, null);
        }
    }

    private static int closingBrace(@NotNull String code, int start) {
        int depth = 1;
        for (int i = start; i < code.length(); i++) {
            depth += code.charAt(i) == '{' ? 1 : code.charAt(i) == '}' ? -1 : 0;
            if (depth == 0) {
                return i + 1;
            }
        }
        return code.length();
    }

    /**
     * Runs source code of which only the text is known: everything it mentions can be read, changed or called.
     * @param text the code.
     * @param deferred whether the code runs at an unknown time later, e.g. the methods of a local class.
     * @param type the type of the result.
     * @return the unknown result.
     */
    @NotNull
    IValue runUnknownCode(@NotNull Object site, @NotNull String text, boolean deferred, @Nullable Type type) {
        if (activeCode.contains(text)) {
            return Types.unknown(type);     // the loop around the outer execution covers the effects
        }
        if (interpreter.singleMethod) {
            interpreter.escape(state().frame().thisReference);
            state().frame().locals.values().forEach(interpreter::escape);
            interpreter.forgetHeap();
        }
        String code = STRINGS_AND_COMMENTS.matcher(text).replaceAll("0");
        Set<String> names = new HashSet<>();
        Matcher words = WORD.matcher(code);
        while (words.find()) {
            names.add(words.group());
        }
        activeCode.add(text);
        boolean wasAsynchronous = interpreter.asynchronous;
        Interpreter.ExceptionHandler boundary = deferred ? interpreter.enterExceptionHandler() : null;
        try {
            interpreter.escape(state().frame().thisReference);
            changeLocals(code, names);
            changeFields(code, names, deferred);
            interpreter.asynchronous |= deferred;
            Object loop = callbackLoops.computeIfAbsent(site, _ -> new Object());
            interpreter.repeat(loop, start -> interpreter.run(start, () -> {
                interpreter.alternatives(codeCalledBy(site, code, names));
                changeFields(code, names, deferred);
            }));
            changeFields(code, names, deferred);
            interpreter.mayThrow(Interpreter.UNKNOWN_EXCEPTION);
        } finally {
            activeCode.removeLast();
            interpreter.asynchronous = wasAsynchronous;
            if (boundary != null) {
                interpreter.leaveExceptionHandler(boundary);
            }
        }
        return Types.unknown(type);
    }

    private static boolean isAssigned(@NotNull String code, @NotNull String name) {
        String operators = "(?:[-+*/%&|^]|<<|>>>?)?=(?!=)";
        return Pattern.compile(
                "\\b" + name + "\\s*(?:\\[[^;]*?\\]\\s*)*(?:" + operators + "|\\+\\+|--)|(?:\\+\\+|--)\\s*(?:\\w+\\s*\\.\\s*)*" + name + "\\b")
                .matcher(code).find();
    }

    private void changeLocals(@NotNull String code, @NotNull Set<String> names) {
        for (String name : interpreter.expressions.localNames()) {
            if (!names.contains(name)) {
                continue;
            }
            IValue value = state().getLocal(name);
            interpreter.escape(value);
            if (isAssigned(code, name)) {
                state().setLocal(name, ValueJoin.unknownLike(value));
            }
        }
    }

    private void changeFields(@NotNull String code, @NotNull Set<String> names, boolean deferred) {
        Map<String, java.lang.Boolean> assigned = new java.util.HashMap<>();
        for (int id : state().objects()) {
            for (String key : List.copyOf(state().get(id).fields.keySet())) {
                String name = ClassHierarchy.localName(key);
                if (key.startsWith("$") || !names.contains(name)) {
                    continue;
                }
                IValue value = state().get(id).fields.get(key);
                interpreter.escape(value);
                if (assigned.computeIfAbsent(name, n -> isAssigned(code, n))) {
                    state().change(id).fields.put(key, ValueJoin.unknownLike(value));
                    if (deferred) {
                        interpreter.markUnstable(key);
                    }
                }
            }
        }
        forgetEscapedCollections();
        if (deferred) {
            interpreter.markElementsUnstable();
        }
    }

    /**
     * @return the methods and constructors of the program that the code mentions.
     */
    @NotNull
    private List<Supplier<IValue>> codeCalledBy(@NotNull Object site, @NotNull String code, @NotNull Set<String> names) {
        List<Supplier<IValue>> calls = new ArrayList<>();
        calls.add(ReferenceValue::none);
        if (interpreter.singleMethod) {
            return calls;
        }
        for (Record record : classes.getRecords()) {
            boolean isNamed = names.contains(record.getName().getLocalName());
            if (isNamed) {
                calls.add(() -> {
                    calls().ensureInitialized(record);
                    return ReferenceValue.none();
                });
            }
            if (isNamed && !ClassHierarchy.isInterface(record)
                    && Pattern.compile("\\bnew\\s+(?:\\w+\\s*\\.\\s*)*" + record.getName().getLocalName() + "\\b").matcher(code).find()) {
                for (Constructor constructor : record.getConstructors()) {
                    if (constructor.getBody() != null && !constructor.isInferred() || record.getConstructors().size() == 1) {
                        calls.add(() -> {
                            boolean isKnown = classes.isKnown(constructor) && constructor.getBody() != null;
                            IValue created = calls().construct(site, record, record.getName().toString(), isKnown ? constructor : null,
                                    unknownArguments(constructor.getParameters(), ReferenceValue.anything()), null);
                            interpreter.escape(created);
                            return created;
                        });
                    }
                }
            }
            for (Method method : record.getMethods()) {
                String name = method.getName().getLocalName();
                if (method instanceof Constructor || method.isInferred() || !ClassHierarchy.hasCode(method) || !names.contains(name)
                        || !Pattern.compile("\\b" + name + "\\s*\\(|::\\s*" + name + "\\b").matcher(code).find()) {
                    continue;
                }
                Arguments arguments = unknownArguments(method.getParameters(), ReferenceValue.anything());
                if (method.isStatic()) {
                    calls.add(() -> calls().runMethod(site, method, ReferenceValue.none(), arguments));
                    continue;
                }
                List<Integer> receivers = state()
                        .objects().stream().filter(id -> state().get(id).record != null && state().get(id).initialization == null
                                && state().get(id).escaped && classes.findMethods(state().get(id).record, name, method, null).contains(method))
                        .toList();
                calls.add(() -> calls().runMethod(site, method,
                        receivers.isEmpty() ? ReferenceValue.anything().notNull() : ReferenceValue.toAny(receivers).orUnknownObject(), arguments));
            }
        }
        return calls;
    }

}
