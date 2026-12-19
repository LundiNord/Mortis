package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.AstNode;
import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.Constructor;
import de.fraunhofer.aisec.cpg.graph.declarations.EnumConstant;
import de.fraunhofer.aisec.cpg.graph.declarations.Enumeration;
import de.fraunhofer.aisec.cpg.graph.declarations.Field;
import de.fraunhofer.aisec.cpg.graph.declarations.Function;
import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.fraunhofer.aisec.cpg.graph.declarations.Parameter;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.expressions.Expression;
import de.fraunhofer.aisec.cpg.graph.expressions.Lambda;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.fraunhofer.aisec.cpg.helpers.SubgraphWalker;

/**
 * The classes of the analyzed program: subclasses, the lookup of methods and fields by name, and what is known about
 * the library classes they extend. The CPG sometimes resolves a name to an inferred declaration without a body, so the
 * lookup does not rely on the references of the CPG alone.
 */
final class ClassHierarchy {

    /**
     * Packages where a library class with a simple name is searched.
     */
    private static final List<String> LIBRARY_PACKAGES = List.of("", "java.lang.", "java.util.", "java.io.", "java.util.function.",
            "java.util.concurrent.", "java.util.stream.", "java.awt.event.", "java.awt.", "javax.swing.", "java.math.", "java.nio.file.", "java.net.",
            "java.time.", "java.text.");
    private static final Set<String> PRIMITIVES = Set.of("int", "long", "short", "byte", "char", "float", "double", "boolean");
    private static final List<String> NUMERIC_ORDER = List.of("byte", "short", "char", "int", "long", "float", "double");

    private final Map<String, Record> recordsByName = new HashMap<>();
    private final Map<String, Record> recordsByLocalName = new HashMap<>();
    private final List<Record> records = new ArrayList<>();
    private final Map<String, Class<?>> libraryClasses = new HashMap<>();
    private final Map<Record, List<Record>> supertypes = new IdentityHashMap<>();
    private final List<Method> methodsWithBody = new ArrayList<>();
    private final List<Lambda> lambdas = new ArrayList<>();
    private final Set<Node> knownFunctions = Collections.newSetFromMap(new IdentityHashMap<>());

    /**
     * @param node any node of the program; the classes of all files of the program are collected.
     */
    ClassHierarchy(@NotNull Node node) {
        Node root = node;
        while (root.getAstParent() != null) {
            root = root.getAstParent();
        }
        if (!(root instanceof AstNode astRoot)) {
            return;
        }
        for (AstNode child : SubgraphWalker.INSTANCE.flattenAST(astRoot, _ -> Boolean.FALSE)) {
            if (child instanceof Method method && method.hasBody() && methodsWithBody.stream().noneMatch(m -> m == method)) {
                methodsWithBody.add(method);
            }
            if (child instanceof Lambda lambda) {
                lambdas.add(lambda);
            }
            if (child instanceof Record record && !record.isInferred() && record.getLocation() != null) {
                if (records.stream().anyMatch(r -> r == record)) {
                    continue;
                }
                records.add(record);
                recordsByName.putIfAbsent(record.getName().toString(), record);
                recordsByLocalName.putIfAbsent(record.getName().getLocalName(), record);
            }
        }
        for (Record record : records) {
            knownFunctions.addAll(record.getMethods());
            knownFunctions.addAll(record.getConstructors());
        }
    }

    @NotNull
    List<Record> getRecords() {
        return records;
    }

    /**
     * @return the methods and constructors of all classes, also of anonymous ones.
     */
    @NotNull
    List<Method> getMethodsWithBody() {
        return methodsWithBody;
    }

    @NotNull
    List<Lambda> getLambdas() {
        return lambdas;
    }

    /**
     * @param name a class name as written in the code or found by the CPG.
     * @return the class of the analyzed program, null for library classes.
     */
    @Nullable
    Record findRecord(@Nullable String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        String raw = withoutGenerics(name);
        Record record = recordsByName.get(raw);
        if (record != null) {
            return record;
        }
        if (isLibraryName(raw)) {
            return null;
        }
        return recordsByLocalName.get(localName(raw));
    }

    private static boolean isLibraryName(@NotNull String name) {
        return name.startsWith("java.") || name.startsWith("javax.");
    }

    @Nullable
    Record findRecord(@NotNull Type type) {
        return findRecord(type.getName().toString());
    }

    @NotNull
    static String withoutGenerics(@NotNull String name) {
        int generics = name.indexOf('<');
        return generics < 0 ? name : name.substring(0, generics);
    }

    @NotNull
    static String localName(@NotNull String name) {
        return name.substring(name.lastIndexOf('.') + 1);
    }

    /**
     * @return whether the declaration is part of the analyzed code and not only inferred by the CPG.
     */
    boolean isKnown(@Nullable Function function) {
        return function != null && knownFunctions.contains(function) && !function.isInferred();
    }

    // ------------------ Supertypes ------------------//

    /**
     * @return the superclass followed by the interfaces, only classes of the analyzed program.
     */
    @NotNull
    List<Record> directSupertypes(@NotNull Record record) {
        return supertypes.computeIfAbsent(record, r -> {
            List<Record> result = new ArrayList<>();
            for (Type type : r.getSuperTypes()) {
                Record superRecord = findRecord(type);
                if (superRecord != null && superRecord != r && !result.contains(superRecord)) {
                    result.add(superRecord);
                }
            }
            return result;
        });
    }

    /**
     * @return the superclass in the analyzed program, null if it is a library class or the class is an interface.
     */
    @Nullable
    Record superclass(@NotNull Record record) {
        for (Type type : record.getSuperClasses()) {
            Record superRecord = findRecord(type);
            if (superRecord != null && superRecord != record && !isInterface(superRecord)) {
                return superRecord;
            }
        }
        return null;
    }

    static boolean isInterface(@NotNull Record record) {
        return !(record instanceof Enumeration) && header(record).matches("(?s)(.*\\s)?@?interface\\s.*");
    }

    /**
     * @return whether the class is a record; the CPG calls all classes records and does not keep the difference.
     */
    static boolean isRecordClass(@NotNull Record record) {
        return !(record instanceof Enumeration) && header(record).matches("(?s)(.*\\s)?record\\s+\\w+\\s*(<.*>\\s*)?\\(.*");
    }

    @NotNull
    private static String header(@NotNull Record record) {
        String code = record.getCode();
        if (code == null) {
            return "";
        }
        int body = code.indexOf('{');
        return body < 0 ? code : code.substring(0, body);
    }

    /**
     * @return the class and all its supertypes in the analyzed program: superclasses first, then interfaces.
     */
    @NotNull
    List<Record> withSupertypes(@NotNull Record record) {
        Set<Record> classes = new LinkedHashSet<>();
        Record current = record;
        while (current != null && classes.add(current)) {
            current = superclass(current);
        }
        List<Record> open = new ArrayList<>(classes);
        while (!open.isEmpty()) {
            for (Record supertype : directSupertypes(open.removeFirst())) {
                if (classes.add(supertype)) {
                    open.add(supertype);
                }
            }
        }
        return new ArrayList<>(classes);
    }

    boolean isSubclass(@NotNull Record record, @NotNull Record supertype) {
        return withSupertypes(record).contains(supertype);
    }

    /**
     * @return the names of the library classes and interfaces the class extends directly or through its superclasses.
     */
    @NotNull
    Set<String> librarySupertypes(@NotNull Record record) {
        Set<String> names = new LinkedHashSet<>();
        for (Record current : withSupertypes(record)) {
            for (Type type : current.getSuperTypes()) {
                if (findRecord(type) == null) {
                    names.add(withoutGenerics(type.getName().toString()));
                }
            }
        }
        return names;
    }

    /**
     * @return the library class with the name, null if it is not part of the JDK.
     */
    @Nullable
    Class<?> findLibraryClass(@NotNull String name) {
        String raw = withoutGenerics(name);
        if (libraryClasses.containsKey(raw)) {
            return libraryClasses.get(raw);
        }
        Class<?> found = null;
        for (String prefix : LIBRARY_PACKAGES) {
            if (prefix.isEmpty() && !raw.contains(".")) {
                continue;
            }
            found = loadLibraryClass(prefix + raw);
            if (found != null) {
                break;
            }
        }
        libraryClasses.put(raw, found);
        return found;
    }

    @Nullable
    private static Class<?> loadLibraryClass(@NotNull String name) {
        try {
            return Class.forName(name, false, ClassLoader.getPlatformClassLoader());
        } catch (ClassNotFoundException | LinkageError _) {
            int lastDot = name.lastIndexOf('.');
            // a nested class, e.g. java.util.Map.Entry
            return lastDot > 0 && Character.isUpperCase(name.charAt(name.lastIndexOf('.', lastDot - 1) + 1))
                    ? loadLibraryClass(name.substring(0, lastDot) + "$" + name.substring(lastDot + 1))
                    : null;
        }
    }

    /**
     * @param subtype the name of a class.
     * @param supertype the name of a class.
     * @return whether the first class is the same as or a subclass of the second, null if not known.
     */
    @Nullable
    java.lang.Boolean isSubtype(@NotNull String subtype, @NotNull String supertype) {
        Record subRecord = findRecord(subtype);
        Record superRecord = findRecord(supertype);
        if (subRecord != null && superRecord != null) {
            return isSubclass(subRecord, superRecord);
        }
        if (superRecord != null) {
            return false;   // a library class does not extend a class of the program
        }
        Class<?> superClass = findLibraryClass(supertype);
        if (superClass == Object.class) {
            return true;
        }
        if (subRecord == null) {
            Class<?> subClass = findLibraryClass(subtype);
            if (withoutGenerics(subtype).equals(withoutGenerics(supertype))) {
                return true;
            }
            return subClass == null || superClass == null ? null : java.lang.Boolean.valueOf(superClass.isAssignableFrom(subClass));
        }
        boolean allKnown = true;
        for (String name : librarySupertypes(subRecord)) {
            if (localName(name).equals(localName(withoutGenerics(supertype)))) {
                return true;
            }
            Class<?> librarySuperclass = findLibraryClass(name);
            if (librarySuperclass == null) {
                allKnown = false;
            } else if (superClass != null && superClass.isAssignableFrom(librarySuperclass)) {
                return true;
            }
        }
        if (subRecord instanceof Enumeration && superClass != null && superClass.isAssignableFrom(Enum.class)
                || isRecordClass(subRecord) && superClass == java.lang.Record.class) {
            return true;
        }
        return superClass != null && allKnown ? java.lang.Boolean.FALSE : null;
    }

    // ------------------ Members ------------------//

    /**
     * @return the class that encloses the class, null for top level classes.
     */
    @Nullable
    static Record enclosingRecord(@NotNull Node node) {
        Node current = node.getAstParent();
        while (current != null) {
            if (current instanceof Record record) {
                return record;
            }
            current = current.getAstParent();
        }
        return null;
    }

    /**
     * @return the field of the class with the name, or of its nearest supertype that declares it.
     */
    @Nullable
    Field findField(@NotNull Record record, @NotNull String name) {
        for (Record current : withSupertypes(record)) {
            Field field = declaredField(current, name);
            if (field != null) {
                return field;
            }
        }
        return null;
    }

    @Nullable
    private static Field declaredField(@NotNull Record record, @NotNull String name) {
        for (Field field : record.getFields()) {
            if (!field.isInferred() && field.getLocation() != null && !(field instanceof Node node && isSyntheticOuter(node))
                    && field.getName().getLocalName().equals(name)) {
                return field;
            }
        }
        return null;
    }

    static boolean isSyntheticOuter(@NotNull Node node) {
        return node.getName().getLocalName().startsWith("this$");
    }

    @Nullable
    static EnumConstant findEnumConstant(@Nullable Record record, @NotNull String name) {
        if (!(record instanceof Enumeration enumeration)) {
            return null;
        }
        return enumeration.getEntries().stream().filter(constant -> constant.getName().getLocalName().equals(name)).findFirst().orElse(null);
    }

    static boolean isStatic(@NotNull Field field) {
        if (field.getModifiers().contains("static")) {
            return true;
        }
        return field.getAstParent() instanceof Record record && isInterface(record);
    }

    /**
     * Whether an instance of the class has an enclosing instance: inner classes that are not static.
     */
    static boolean isStaticClass(@NotNull Record record) {
        Record enclosing = enclosingRecord(record);
        return enclosing == null || record.getModifiers().contains("static") || record instanceof Enumeration || isRecordClass(record)
                || isInterface(record) || isInterface(enclosing);
    }

    static boolean hasCode(@NotNull Function function) {
        return function.getBody() != null;
    }

    /**
     * Finds the methods a call can run on an object of the class.
     * @param record the class of the object.
     * @param name the method name.
     * @param declared the method the CPG found, null if not known.
     * @param arguments the argument expressions, null if not known.
     * @return the most specific methods with a body or without one (abstract); several if the overload is not clear.
     */
    @NotNull
    List<Method> findMethods(@NotNull Record record, @NotNull String name, @Nullable Function declared, @Nullable List<Expression> arguments) {
        List<Method> candidates = new ArrayList<>();
        for (Record current : withSupertypes(record)) {
            for (Method method : current.getMethods()) {
                if (method instanceof Constructor || method.isInferred() || !method.getName().getLocalName().equals(name)) {
                    continue;
                }
                // a method in a subclass replaces the one with the same parameters in a superclass or interface
                if (candidates.stream().noneMatch(m -> overrides(m, method) && (hasCode(m) || !hasCode(method)))) {
                    candidates.removeIf(m -> !hasCode(m) && overrides(m, method));
                    candidates.add(method);
                }
            }
        }
        // the CPG does not always choose the overload that Java takes
        List<Method> selected = selectOverload(candidates, arguments);
        if (selected.size() != 1 && declared != null && isKnown(declared) && (arguments == null || selected.isEmpty())) {
            List<Method> exact = candidates.stream().filter(m -> m == declared || declared instanceof Method method && overrides(m, method)).toList();
            if (!exact.isEmpty()) {
                return exact;
            }
        }
        return selected.isEmpty() ? candidates : selected;
    }

    private boolean overrides(@NotNull Method method, @NotNull Method overridden) {
        if (method == overridden || method.getOverrides().contains(overridden)) {
            return true;
        }
        if (method.getParameters().size() != overridden.getParameters().size()) {
            return false;
        }
        for (int i = 0; i < method.getParameters().size(); i++) {
            String own = localName(withoutGenerics(method.getParameters().get(i).getType().getName().toString()));
            String other = localName(withoutGenerics(overridden.getParameters().get(i).getType().getName().toString()));
            // a type parameter of a generic superclass, e.g. T, stands for any class
            if (!own.equals(other) && !(isTypeParameter(other) && !PRIMITIVES.contains(own))) {
                return false;
            }
        }
        return true;
    }

    private boolean isTypeParameter(@NotNull String name) {
        return findRecord(name) == null && name.length() <= 2 && name.equals(name.toUpperCase(java.util.Locale.ROOT));
    }

    /**
     * @return the overloads that fit the arguments best; all of the best ones if it is not clear which one Java takes.
     */
    @NotNull
    <F extends Function> List<F> selectOverload(@NotNull List<F> candidates, @Nullable List<Expression> arguments) {
        if (candidates.size() <= 1 || arguments == null) {
            return candidates;
        }
        List<F> best = new ArrayList<>();
        int bestCost = Integer.MAX_VALUE;
        for (F candidate : candidates) {
            int cost = overloadCost(candidate, arguments);
            if (cost < 0) {
                continue;
            }
            if (cost < bestCost) {
                best.clear();
                bestCost = cost;
            }
            if (cost == bestCost) {
                best.add(candidate);
            }
        }
        // unknown argument types: no overload can be excluded for sure
        boolean uncertain = arguments.stream().anyMatch(argument -> typeName(argument.getType()).isEmpty());
        if (uncertain) {
            return candidates.stream().filter(candidate -> overloadCost(candidate, arguments) >= 0).toList();
        }
        return best;
    }

    /**
     * @return how many conversions the call needs, -1 if the arguments do not fit.
     */
    private int overloadCost(@NotNull Function function, @NotNull List<Expression> arguments) {
        List<Parameter> parameters = function.getParameters();
        boolean variadic = !parameters.isEmpty() && parameters.getLast().isVariadic();
        if (arguments.size() != parameters.size() && !(variadic && arguments.size() >= parameters.size() - 1)) {
            return -1;
        }
        int cost = variadic ? 1000 : 0;
        for (int i = 0; i < arguments.size(); i++) {
            if (variadic && i >= parameters.size() - 1) {
                break;
            }
            int conversion = conversionCost(typeName(arguments.get(i).getType()), typeName(parameters.get(i).getType()));
            if (conversion < 0) {
                return -1;
            }
            cost += conversion;
        }
        return cost;
    }

    @NotNull
    private static String typeName(@NotNull Type type) {
        String name = withoutGenerics(type.getName().toString());
        return name.equals("UNKNOWN") ? "" : name;
    }

    private int conversionCost(@NotNull String from, @NotNull String to) {
        if (from.equals(to) || from.isEmpty() || to.isEmpty()) {
            return 0;
        }
        if (PRIMITIVES.contains(from) && PRIMITIVES.contains(to)) {
            int difference = NUMERIC_ORDER.indexOf(to) - NUMERIC_ORDER.indexOf(from);
            return from.equals("boolean") || to.equals("boolean") || difference < 0 ? -1 : difference;
        }
        if (from.equals("null")) {
            return PRIMITIVES.contains(to) ? -1 : localName(to).equals("Object") ? 5 : 1;
        }
        if (PRIMITIVES.contains(from)) {
            String boxed = localName(to);
            String expected = from.equals("int") ? "Integer"
                    : from.equals("char") ? "Character" : Character.toUpperCase(from.charAt(0)) + from.substring(1);
            return boxed.equals(expected) ? 10 : boxed.equals("Object") || boxed.equals("Number") || isTypeParameter(boxed) ? 20 : -1;
        }
        if (PRIMITIVES.contains(to)) {
            return to.equals(Types.PRIMITIVE_OF_BOXED.get(localName(from))) ? 10 : -1;
        }
        java.lang.Boolean subtype = isSubtype(from, to);
        if (subtype == null || isTypeParameter(localName(to)) || isTypeParameter(localName(from))) {
            return localName(to).equals("Object") ? 8 : 4;
        }
        if (!subtype) {
            return from.contains("[") == to.contains("[") && !from.contains("[") && mayBeLambda(from) ? 4 : -1;
        }
        return localName(to).equals("Object") ? 8 : 1;
    }

    private static boolean mayBeLambda(@NotNull String from) {
        return from.isBlank() || from.equals("null") || from.contains("(");
    }

    /**
     * @return the methods that override the method in subclasses, together with the method.
     */
    @NotNull
    List<Method> withOverrides(@NotNull Method method) {
        List<Method> methods = new ArrayList<>(List.of(method));
        Record declaring = method.getRecordDeclaration();
        if (declaring == null || method.isStatic()) {
            return methods;
        }
        for (Record record : records) {
            if (record == declaring || !isSubclass(record, declaring)) {
                continue;
            }
            for (Method candidate : record.getMethods()) {
                if (!candidate.isInferred() && !candidate.isStatic() && candidate.getName().getLocalName().equals(method.getName().getLocalName())
                        && overrides(candidate, method)) {
                    methods.add(candidate);
                }
            }
        }
        return methods;
    }

    /**
     * @return the instance methods that library code can call on an object of the class: those that a library class or
     * interface declares.
     */
    @NotNull
    List<Method> methodsCalledByLibrary(@NotNull Record record) {
        Set<String> names = new HashSet<>(Set.of("toString", "equals", "hashCode"));
        boolean allNames = false;
        for (String supertype : librarySupertypes(record)) {
            Class<?> libraryClass = findLibraryClass(supertype);
            if (libraryClass == null) {
                allNames = true;    // an unknown library can declare any method
            }
            while (libraryClass != null) {
                for (java.lang.reflect.Method method : libraryClass.getDeclaredMethods()) {
                    names.add(method.getName());
                }
                for (java.lang.reflect.Method method : libraryClass.getMethods()) {
                    names.add(method.getName());
                }
                libraryClass = libraryClass.getSuperclass();
            }
        }
        List<Method> methods = new ArrayList<>();
        for (Record current : withSupertypes(record)) {
            for (Method method : current.getMethods()) {
                if (method.isInferred() || method.isStatic() || method instanceof Constructor || !hasCode(method)
                        || !allNames && !names.contains(method.getName().getLocalName())) {
                    continue;
                }
                if (methods.stream().noneMatch(m -> m.getName().getLocalName().equals(method.getName().getLocalName()) && overrides(m, method))) {
                    methods.add(method);
                }
            }
        }
        return methods;
    }

}
