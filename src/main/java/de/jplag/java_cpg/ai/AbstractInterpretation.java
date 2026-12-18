package de.jplag.java_cpg.ai;

import static de.jplag.java_cpg.ai.variables.VariableStore.ANONYMOUS_THIS_NAME;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;

import de.fraunhofer.aisec.cpg.graph.AstNode;
import de.fraunhofer.aisec.cpg.graph.BranchingNode;
import de.fraunhofer.aisec.cpg.graph.Name;
import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.Constructor;
import de.fraunhofer.aisec.cpg.graph.declarations.Declaration;
import de.fraunhofer.aisec.cpg.graph.declarations.EnumConstant;
import de.fraunhofer.aisec.cpg.graph.declarations.Field;
import de.fraunhofer.aisec.cpg.graph.declarations.Function;
import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.fraunhofer.aisec.cpg.graph.declarations.Namespace;
import de.fraunhofer.aisec.cpg.graph.declarations.Parameter;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit;
import de.fraunhofer.aisec.cpg.graph.edges.flows.EvaluationOrder;
import de.fraunhofer.aisec.cpg.graph.expressions.ArrayConstruction;
import de.fraunhofer.aisec.cpg.graph.expressions.Assert;
import de.fraunhofer.aisec.cpg.graph.expressions.Assign;
import de.fraunhofer.aisec.cpg.graph.expressions.BinaryOperator;
import de.fraunhofer.aisec.cpg.graph.expressions.Block;
import de.fraunhofer.aisec.cpg.graph.expressions.Break;
import de.fraunhofer.aisec.cpg.graph.expressions.Call;
import de.fraunhofer.aisec.cpg.graph.expressions.Case;
import de.fraunhofer.aisec.cpg.graph.expressions.Cast;
import de.fraunhofer.aisec.cpg.graph.expressions.CatchClause;
import de.fraunhofer.aisec.cpg.graph.expressions.Conditional;
import de.fraunhofer.aisec.cpg.graph.expressions.Construction;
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
import de.fraunhofer.aisec.cpg.graph.expressions.InitializerList;
import de.fraunhofer.aisec.cpg.graph.expressions.Lambda;
import de.fraunhofer.aisec.cpg.graph.expressions.Literal;
import de.fraunhofer.aisec.cpg.graph.expressions.Loop;
import de.fraunhofer.aisec.cpg.graph.expressions.MemberAccess;
import de.fraunhofer.aisec.cpg.graph.expressions.MemberCall;
import de.fraunhofer.aisec.cpg.graph.expressions.New;
import de.fraunhofer.aisec.cpg.graph.expressions.ProblemExpression;
import de.fraunhofer.aisec.cpg.graph.expressions.Reference;
import de.fraunhofer.aisec.cpg.graph.expressions.Return;
import de.fraunhofer.aisec.cpg.graph.expressions.ShortCircuitOperator;
import de.fraunhofer.aisec.cpg.graph.expressions.Subscription;
import de.fraunhofer.aisec.cpg.graph.expressions.Switch;
import de.fraunhofer.aisec.cpg.graph.expressions.Synchronized;
import de.fraunhofer.aisec.cpg.graph.expressions.Throw;
import de.fraunhofer.aisec.cpg.graph.expressions.Try;
import de.fraunhofer.aisec.cpg.graph.expressions.UnaryOperator;
import de.fraunhofer.aisec.cpg.graph.expressions.While;
import de.fraunhofer.aisec.cpg.graph.types.FloatingPointType;
import de.fraunhofer.aisec.cpg.graph.types.HasType;
import de.fraunhofer.aisec.cpg.graph.types.IntegerType;
import de.fraunhofer.aisec.cpg.graph.types.ObjectType;
import de.fraunhofer.aisec.cpg.graph.types.ParameterizedType;
import de.fraunhofer.aisec.cpg.graph.types.PointerType;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.fraunhofer.aisec.cpg.helpers.SubgraphWalker;
import de.jplag.java_cpg.ai.variables.Variable;
import de.jplag.java_cpg.ai.variables.VariableName;
import de.jplag.java_cpg.ai.variables.VariableStore;
import de.jplag.java_cpg.ai.variables.objects.ISpecialObject;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IJavaObject;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.NullValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.arrays.IJavaArray;
import de.jplag.java_cpg.ai.variables.values.arrays.JavaArray;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;
import de.jplag.java_cpg.cpgUtil.DummyNeighbor;
import de.jplag.java_cpg.cpgUtil.EogNormalizer;

import kotlin.Pair;

/**
 * Abstract Interpretation engine for Java programs. This class is the interface between the CPG Graph and the Abstract
 * Interpretation Data Structures.
 * @author ujiqk
 * @version 1.0
 */
public class AbstractInterpretation {

    protected static int visitedNodesCounter = 0;
    /**
     * Helper to detect recursive method calls.
     */
    private static final List<Node> lastVisitedMethod = new ArrayList<>();
    private static boolean continueOnError = false;
    /**
     * Recorder for visited lines to detect dead methods/classes later.
     */
    private final VisitedLinesRecorder visitedLinesRecorder;
    /**
     * Helper: if we are recording changes for while loops.
     */
    @NotNull
    private final RecordingChanges recordingChanges;
    /**
     * The class of the object this interpretation runs the methods of: calls dispatch to its overrides.
     */
    @Nullable
    private Record objectClass;
    private List<IValue> returnStorage;
    private boolean removeDeadCode;
    /**
     * Helper stack to work around cpg limitations.
     */
    private List<Node> lastVisitedLoopOrIf;
    /**
     * Stack for EOG traversal.
     */
    @NotNull
    private ArrayList<Node> nodeStack;
    /**
     * Stack for values during EOG traversal.
     */
    @NotNull
    private ArrayList<IValue> valueStack;
    /**
     * The scoped variable store for the current scope.
     */
    @NotNull
    private VariableStore variables;
    /**
     * The object this AI engine is currently interpreting.
     */
    private IJavaObject object;
    /**
     * Helper counter for nested if-else statements because cpg does not provide enough information.
     */
    private int ifElseCounter = 0;
    /**
     * Helper to detect if we are currently in a constructor. ConstructExpressions behave differently inside constructors.
     */
    private boolean inConstructor = false;
    /**
     * Flag: if we only analyze one method and ignore method calls.
     */
    private boolean methodAnalysisMode = false;

    /**
     * @param visitedLinesRecorder Recorder for visited lines to detect dead methods/classes later.
     * @param removeDeadCode Whether dead code should be removed after the interpretation.
     */
    public AbstractInterpretation(VisitedLinesRecorder visitedLinesRecorder, boolean removeDeadCode) {
        this(visitedLinesRecorder, removeDeadCode, new RecordingChanges(false));
    }

    private AbstractInterpretation(VisitedLinesRecorder visitedLinesRecorder, boolean removeDeadCode, @NotNull RecordingChanges recordingChanges) {
        variables = new VariableStore();
        nodeStack = new ArrayList<>();
        valueStack = new ArrayList<>();
        lastVisitedLoopOrIf = new ArrayList<>();
        returnStorage = new ArrayList<>();
        this.visitedLinesRecorder = visitedLinesRecorder;
        this.removeDeadCode = removeDeadCode;
        this.recordingChanges = recordingChanges;
    }

    private AbstractInterpretation(VisitedLinesRecorder visitedLinesRecorder, boolean removeDeadCode, @NotNull RecordingChanges recordingChanges,
            @NotNull VariableName relatedClassName) {
        this(visitedLinesRecorder, removeDeadCode, recordingChanges);
        variables.setThisName(relatedClassName);
    }

    protected static IJavaObject createNewObject(@NotNull Construction ce) {
        return createNewObject(ce, null);
    }

    /**
     * @param ce the construction.
     * @param arguments the values of the constructor arguments, null if not known.
     * @return the new object.
     */
    protected static IJavaObject createNewObject(@NotNull Construction ce, @Nullable List<IValue> arguments) {
        IJavaObject newObject;
        String name = ce.getType().getName().toString();
        name = name.split("<")[0]; // remove generics
        switch (name) {
            case "java.lang.String" -> {
                newObject = Value.getNewStringValue();
            }
            case "java.util.HashMap", "java.util.Map" -> newObject = new de.jplag.java_cpg.ai.variables.objects.HashMap();
            case "java.util.HashSet", "java.util.Set", "java.util.TreeSet" -> newObject = new de.jplag.java_cpg.ai.variables.objects.HashSet();
            case "java.util.Scanner" -> newObject = new de.jplag.java_cpg.ai.variables.objects.Scanner();
            case "java.util.ArrayList", "java.util.List", "java.util.Vector", "java.util.LinkedList", "java.util.PriorityQueue", "java.util.Deque", "java.util.Stack", "java.util.ListIterator", "java.util.Queue", "java.util.ArrayDeque" -> {
                de.jplag.java_cpg.ai.variables.Type innerCpgType;
                if (ce.getType() instanceof ObjectType objectType) {
                    if (objectType.getGenerics().isEmpty()) {
                        innerCpgType = new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.UNKNOWN);
                    } else {
                        assert objectType.getGenerics().size() == 1;
                        Type innerType = objectType.getGenerics().getFirst();
                        innerCpgType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(innerType);
                    }
                } else {
                    throw new IllegalStateException("Expected parameterized type for collection, but got " + ce.getType().getClass());
                }
                newObject = newCollection(name, innerCpgType, arguments);
            }
            case "java.util.Comparator" -> throw new JavaLanguageFeatureNotSupportedException(
                    "Comparator objects are not supported in abstract interpretation yet.");
            case "java.lang.StringBuilder" -> newObject = new de.jplag.java_cpg.ai.variables.objects.StringBuilder();
            default -> {
                de.jplag.java_cpg.ai.variables.Type objectType = new de.jplag.java_cpg.ai.variables.Type(
                        de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT, name);
                newObject = new JavaObject(objectType);
            }
        }
        return newObject;
    }

    /**
     * @param className the collection class.
     * @param innerType the element type.
     * @param arguments the constructor arguments, null if not known.
     * @return a new collection: empty if constructed without elements, with the elements of a collection argument.
     */
    @NotNull
    private static IJavaObject newCollection(@NotNull String className, @NotNull de.jplag.java_cpg.ai.variables.Type innerType,
            @Nullable List<IValue> arguments) {
        IJavaArray collection;
        boolean customOrder = false;
        if (arguments == null) {
            collection = Value.getNewArayValue(innerType);
        } else if (arguments.isEmpty() || (arguments.size() == 1 && arguments.getFirst() instanceof INumberValue)) {
            // no arguments or initial capacity: empty
            collection = Value.getNewArayValue(innerType, (INumberValue) Value.valueFactory(0));
        } else if (arguments.size() == 1 && arguments.getFirst() instanceof IJavaArray elements) {
            // copy constructor: a new collection with the same elements
            collection = (IJavaArray) elements.callMethod("toArray", List.of(), null,
                    new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.LIST, innerType));
        } else {
            // e.g. a PriorityQueue with a comparator
            collection = Value.getNewArayValue(innerType, (INumberValue) Value.valueFactory(0));
            customOrder = true;
        }
        if (collection instanceof JavaArray array) {
            array.setCollectionKind(switch (className) {
                case "java.util.Stack", "java.util.Vector" -> JavaArray.CollectionKind.STACK;
                case "java.util.LinkedList", "java.util.ArrayDeque", "java.util.Deque", "java.util.Queue" -> JavaArray.CollectionKind.DEQUE;
                case "java.util.PriorityQueue" -> customOrder ? JavaArray.CollectionKind.PRIORITY_QUEUE_CUSTOM_ORDER
                        : JavaArray.CollectionKind.PRIORITY_QUEUE;
                default -> JavaArray.CollectionKind.LIST;
            });
        }
        return collection;
    }

    /**
     * @param object the object this AI engine is currently interpreting.
     */
    public void setRelatedObject(@NotNull IJavaObject object) {
        this.object = object;
    }

    /**
     * Starts the abstract interpretation by running the main method.
     * @param tud TranslationUnit graph node representing the whole program.
     * @throws CpgErrorException if the number of classes or namespaces is unexpected.
     */
    public void runMain(@NotNull TranslationUnit tud) {
        EogNormalizer.normalize(tud);
        Record mainClas;
        List<Declaration> declarations = new ArrayList<>();
        List<Declaration> workList = new ArrayList<>(tud.getDeclarations());
        while (!workList.isEmpty()) {
            Declaration decl = workList.removeFirst();
            declarations.add(decl);
            if (decl instanceof Namespace ns) {
                workList.addAll(ns.getDeclarations());
            } else {
                declarations.add(decl);
            }
        }
        declarations.addAll(tud.getDeclarations());
        declarations = declarations.stream().distinct().toList();
        if (declarations.stream().map(Declaration::getClass).filter(x -> x.equals(Namespace.class)).count() == 1) {
            // Code in a package
            mainClas = declarations.stream().filter(Namespace.class::isInstance).map(Namespace.class::cast).findFirst().flatMap(ns -> ns
                    .getDeclarations().stream().filter(Record.class::isInstance).map(Record.class::cast)
                    .filter(rd -> rd.getMethods().stream().anyMatch(m -> m.getName().getLocalName().equals("main") && m.isStatic() && m.hasBody()))
                    .findFirst()).orElseThrow(() -> new CpgErrorException("No Record with public static main method found in translation unit"));
        } else if (declarations.stream().map(Declaration::getClass).anyMatch(x -> x.equals(Record.class))) {
            // Code without a package
            List<Record> mainClasses = declarations.stream().filter(Record.class::isInstance).map(Record.class::cast)
                    .filter(rd -> rd.getMethods().stream().anyMatch(m -> m.getName().getLocalName().equals("main") && m.isStatic() && m.hasBody()))
                    .toList();
            if (mainClasses.isEmpty()) {
                throw new CpgErrorException("No Record with public static main method found in translation unit");
            } else if (mainClasses.size() > 1) {
                throw new CpgErrorException("Multiple RecordDeclarations with public static main method found in translation unit");
            }
            mainClas = mainClasses.getFirst();
        } else {
            throw new CpgErrorException("Unexpected number of classes or namespaces in translation unit generated by cpg"
                    + declarations.stream().map(Declaration::getClass).map(Class::getName).toList());
        }
        de.jplag.java_cpg.ai.variables.Type objectType = new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT,
                mainClas.getName().toString());
        JavaObject mainClassVar = new JavaObject(objectType);
        setupClass(mainClas, mainClassVar);
        assert mainClas.getMethods().stream().map(Method::getName).filter(x -> x.getLocalName().equals("main"))
                .count() == 1 : "Unexpected number of main methods in class " + mainClas.getName() + ": "
                        + mainClas.getMethods().stream().filter(m -> m.getName().getLocalName().equals("main")).count();
        for (Method md : mainClas.getMethods()) {
            if (md.getName().getLocalName().equals("main")) {
                visitedLinesRecorder.recordFirstLineVisited(md);
                visitedLinesRecorder.recordMethodEntered(md);
                // Run main method
                List<Node> eog = md.getNextEOG();
                assert eog.size() == 1;
                variables.newScope();
                variables.addVariable(new Variable(new VariableName("args"),
                        Value.getNewArayValue(new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.STRING))));
                graphWalker(eog.getFirst());
                variables.removeScope();
            }
        }
        // remove the code detected as dead that no execution reached
        visitedLinesRecorder.applyRemovals();
        // ignores include declaration
    }

    /**
     * Sets up the abstract interpretation for the given class and runs its constructor.
     * @param rd Record node representing the class.
     * @param objectInstance the object instance that should represent the class.
     * @param constructorArgs the arguments for the constructor.
     */
    private void runClass(@NotNull Record rd, @NotNull IJavaObject objectInstance, List<IValue> constructorArgs, @Nullable Constructor constructor) {
        EogNormalizer.normalize(rd);
        setupClass(rd, objectInstance);
        visitedLinesRecorder.recordFirstLineVisited(constructor);
        for (Type type : rd.getImplementedInterfaces()) {
            visitedLinesRecorder.recordFirstLineVisited(((ObjectType) type).getRecordDeclaration());
        }
        // Run constructor method
        if (constructor == null) {
            return;
        }
        this.inConstructor = true;
        if (constructor.getBody() == null && constructor.getRecordDeclaration() != null) {     // cpg has lost the method body -> try to restore
            constructor = (Constructor) restoreFunctionDeclaration(constructor.getRecordDeclaration(), constructor,
                    new ArrayList<>(constructor.getRecordDeclaration().getConstructors()));
        }
        List<Node> eog = constructor.getNextEOG();
        if (eog.size() == 1) {
            visitedLinesRecorder.recordMethodEntered(constructor);
            int previousFrame = variables.enterFrame();
            bindParameters(constructor.getParameters(), constructorArgs);
            boolean removeDeadCodeBackup = this.removeDeadCode;
            removeDeadCode = false; // do not remove dead code inside constructors as we do not have usage information
            graphWalker(eog.getFirst());
            removeDeadCode = removeDeadCodeBackup;
            variables.exitFrame(previousFrame);
        } else if (eog.isEmpty()) {
            // empty constructor -> return
        } else {
            throw new IllegalStateException("Unexpected value: " + eog.size());
        }
        this.inConstructor = false;
    }

    protected void setupObject(@NotNull IJavaObject objectInstance, @NotNull String name) {
        objectInstance.setAbstractInterpretation(this);
        variables.addVariable(new Variable(new VariableName(name), objectInstance));
        variables.setThisName(new VariableName(name));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.Arrays.getName(), new de.jplag.java_cpg.ai.variables.objects.Arrays()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.Boolean.getName(), new de.jplag.java_cpg.ai.variables.objects.Boolean()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.Character.getName(), new de.jplag.java_cpg.ai.variables.objects.Character()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.Double.getName(), new de.jplag.java_cpg.ai.variables.objects.Double()));
        variables.addVariable(new Variable(de.jplag.java_cpg.ai.variables.objects.Long.getName(), new de.jplag.java_cpg.ai.variables.objects.Long()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.Integer.getName(), new de.jplag.java_cpg.ai.variables.objects.Integer()));
        variables.addVariable(new Variable(de.jplag.java_cpg.ai.variables.objects.Math.getName(), new de.jplag.java_cpg.ai.variables.objects.Math()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.Pattern.getName(), new de.jplag.java_cpg.ai.variables.objects.Pattern()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.Random.getName(), new de.jplag.java_cpg.ai.variables.objects.Random()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.String.getName(), new de.jplag.java_cpg.ai.variables.objects.String()));
        variables.addVariable(
                new Variable(de.jplag.java_cpg.ai.variables.objects.System.getName(), new de.jplag.java_cpg.ai.variables.objects.System()));
        this.object = objectInstance;
    }

    /**
     * Sets up the abstract interpretation for the given class. Adds fields and methods to the object instance.
     * @param rd Record node representing the class.
     * @param objectInstance the object instance that should represent the class.
     */
    private void setupClass(@NotNull Record rd, @NotNull IJavaObject objectInstance) {
        this.objectClass = rd;
        setupObject(objectInstance, rd.getName().toString());
        visitedLinesRecorder.recordFirstLineVisited(rd);
        setupFieldDeclarations(rd, objectInstance);
        Record currentClass = rd;
        while (true) {
            Set<Record> superClass = currentClass.getSuperTypeDeclarations();
            List<Type> superClassTypes = currentClass.getSuperClasses();
            superClass = superClass.stream()    // necessary to filter out interfaces
                    .filter(x -> superClassTypes.stream().anyMatch(t -> x.toType().equals(t))).collect(java.util.stream.Collectors.toSet());
            if (superClass.isEmpty() || superClassTypes.isEmpty()) {
                break;
            }
            assert superClass.size() == 1 : superClass.size() + " inheritance is not supported in Java.";
            Record superRd = superClass.stream().findFirst().orElseThrow();
            for (Type type : superRd.getImplementedInterfaces()) {
                visitedLinesRecorder.recordFirstLineVisited(((ObjectType) type).getRecordDeclaration());
            }
            setupFieldDeclarations(superRd, objectInstance);
            currentClass = superRd;
        }
    }

    private void setupFieldDeclarations(@NotNull Record rd, @NotNull IJavaObject objectInstance) {
        // initializer blocks run in source order with the field initializers
        List<Block> initializerBlocks = new ArrayList<>(rd.getStatements().stream().filter(Block.class::isInstance).map(Block.class::cast).toList());
        for (Field fd : rd.getFields()) {
            while (!initializerBlocks.isEmpty() && startsBefore(initializerBlocks.getFirst(), fd)) {
                runInitializerBlock(rd, initializerBlocks.removeFirst());
            }
            visitedLinesRecorder.recordLinesVisited(fd);
            Type type = fd.getType();
            Name name = fd.getName();
            if (fd.getInitializer() == null) {      // no initial value
                de.jplag.java_cpg.ai.variables.Type aiType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(type);
                Variable newVar;
                if (aiType.getTypeEnum() == de.jplag.java_cpg.ai.variables.Type.TypeEnum.ARRAY
                        || aiType.getTypeEnum() == de.jplag.java_cpg.ai.variables.Type.TypeEnum.LIST) {
                    IJavaArray arrayValue = Value.getNewArayValue(aiType.getInnerType());
                    newVar = new Variable(new VariableName(name.toString()), arrayValue);
                } else {
                    newVar = new Variable(new VariableName(name.toString()), aiType);
                }
                newVar.setInitialValue();
                objectInstance.setField(newVar);
            } else if (!(fd.getInitializer() instanceof ProblemExpression)) {
                if (fd.getInitializer() instanceof UnaryOperator unop) {
                    assert Objects.equals(unop.getOperatorCode(), "-");
                    IValue value = graphWalker(fd.getNextEOG().getFirst());
                    assert value != null;
                    objectInstance.setField(new Variable(new VariableName(name.toString()), value));
                } else {
                    if (fd.getInitializer() instanceof New newExpr        // filter out recursive constructor calls
                            && newExpr.getInitializer() instanceof Construction ce && ce.getConstructor() != null
                            && ce.getConstructor().getRecordDeclaration() != null && ce.getConstructor().getRecordDeclaration().equals(rd)) {
                        objectInstance.setField(new Variable(new VariableName(name.toString()), new VoidValue()));
                    } else {
                        IValue result = graphWalker(fd.getNextEOG().getFirst());
                        assert result != null;
                        objectInstance.setField(new Variable(new VariableName(name.toString()), result));
                    }
                }
            }
        }
        for (Block block : initializerBlocks) {
            runInitializerBlock(rd, block);
        }
    }

    /**
     * @return whether the node starts before the other node in the source, false if a location is missing.
     */
    private static boolean startsBefore(@NotNull Node node, @NotNull Node other) {
        if (node.getLocation() == null || other.getLocation() == null) {
            return false;
        }
        var region = node.getLocation().getRegion();
        var otherRegion = other.getLocation().getRegion();
        return region.startLine < otherRegion.startLine || region.startLine == otherRegion.startLine && region.startColumn < otherRegion.startColumn;
    }

    /**
     * Runs a static or instance initializer block ({@code static { ... }}, {@code { ... }}) of a class. Static and instance
     * fields are both fields of the object, so both run when the object is set up.
     */
    private void runInitializerBlock(@NotNull Record rd, @NotNull Block block) {
        Node entry = rd.getNextEOG().stream().filter(node -> isInside(node, block)).findFirst().orElse(null);
        if (entry == null) {    // empty block
            return;
        }
        visitedLinesRecorder.recordLinesVisited(block);
        // own stacks like a method call: values the statements leave must not reach the code that runs next
        ArrayList<Node> oldNodeStack = nodeStack;
        ArrayList<IValue> oldValueStack = valueStack;
        nodeStack = new ArrayList<>();
        valueStack = new ArrayList<>();
        variables.newScope();
        graphWalker(entry);
        variables.removeScope();
        nodeStack = oldNodeStack;
        valueStack = oldValueStack;
    }

    /**
     * Graph walker for EOG traversal. Walks the EOG starting from the given node until the current block ends. If present,
     * returns the value produced by the return statement.
     * @param node the starting graph node.
     * @return the value resulting from the traversal, or null if no value is produced.
     */
    @Nullable
    private IValue graphWalker(@NotNull Node start) {
        // straight-line code is walked in a loop, not by recursion: long methods overflowed the stack
        Node node = start;
        while (true) {
            if (node instanceof Field || node instanceof Record) {
                IValue value = valueStack.getLast();
                valueStack.removeLast();
                nodeStack.removeLast();
                return value;   // return so that the class setup method can use the graph walker
            }
            List<Node> nextEOG = node.getNextEOG();
            Node nextNode;
            visitedLinesRecorder.recordLinesVisited(node);
            visitedNodesCounter++;
            switch (node) {
                case de.fraunhofer.aisec.cpg.graph.declarations.Variable vd -> {
                    nodeStack.add(vd);
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Literal<?> l -> {  // adds its value to the value stack
                    nodeStack.add(l);
                    valueStack.add(Value.valueFactory(l.getValue()));
                    if (nextEOG.isEmpty()) {    // when used as a field initializer
                        IValue value = valueStack.getLast();
                        valueStack.removeLast();
                        return value;
                    }
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case MemberAccess me -> {
                    walkMemberExpression(me);
                    if (nextEOG.isEmpty()) {    // when used as a field initializer
                        IValue value = valueStack.getLast();
                        valueStack.removeLast();
                        return value;
                    }
                    assert nextEOG.size() == 1 || (nextEOG.size() == 2 && nextEOG.getLast() instanceof ShortCircuitOperator);
                    nextNode = nextEOG.getFirst();
                }
                case Reference ref -> {     // adds its value to the value stack
                    walkReference(ref);
                    nextNode = nextEOG.getFirst();
                }
                case Subscription se -> nextNode = walkSubscriptExpression(se);
                case MemberCall mce -> {  // adds its value to the value stack
                    walkMemberCallExpression(mce);
                    if (nextEOG.isEmpty()) {    // when used as a field initializer
                        IValue value = valueStack.getLast();
                        valueStack.removeLast();
                        return value;
                    }
                    if (nextEOG.size() == 2 && nextEOG.getLast() instanceof ShortCircuitOperator) {
                        nextNode = nextEOG.getFirst();
                    } else {
                        assert nextEOG.size() == 1;
                        nextNode = nextEOG.getFirst();
                    }
                }
                case DeclarationStatement ds -> {
                    walkDeclarationStatement(ds);
                    nextNode = nextEOG.getFirst();
                }
                case Assign ae -> nextNode = walkAssignExpression(ae);
                case ShortCircuitOperator scop -> nextNode = walkShortCircuitOperator(scop);
                case BinaryOperator bop -> {
                    walkBinaryOperator(bop);
                    if (nextEOG.isEmpty()) {    // when used as a field initializer
                        IValue value = valueStack.getLast();
                        valueStack.removeLast();
                        return value;
                    }
                    assert nextEOG.size() == 1 || (nextEOG.size() == 2
                            && nextEOG.getLast() instanceof ShortCircuitOperator) : "Unexpected successors of binary operator " + bop.getCode() + ": "
                                    + nextEOG;
                    nextNode = nextEOG.getFirst();
                }
                case UnaryOperator uop -> nextNode = walkUnaryOperator(uop);
                case IfElse ifStmt -> {
                    nextNode = walkIfStatement(ifStmt);
                    if (nextNode == null) {
                        return null;
                    }
                }
                case Switch sw -> {
                    nextNode = walkSwitchStatement(sw);
                    if (nextNode == null) {
                        return new VoidValue(); // ToDo: function return (CropArea:31)
                    }
                }
                case Case _ -> {
                    // which cases run is decided in walkSwitchStatement: here the case is reached by dispatch or fall-through
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Default _ -> {
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Block b -> {
                    if (nextEOG.size() == 1 && (nextEOG.getFirst() instanceof Try || continuesAfterBlock(b))) {
                        nextNode = nextEOG.getFirst();      // a nested block: the walk goes on
                        break;
                    }
                    if (nextEOG.size() == 1) {          // end of a branch or loop body: its walker goes on
                        nodeStack.add(nextEOG.getFirst());
                        return null;
                    } else if (nextEOG.isEmpty()) {     // at the end of a while loop or after throw statement
                        nodeStack.add(null);
                        return null;
                    } else {
                        assert false;
                        return null;
                    }
                }
                case Return rs -> {
                    return walkReturnStatement(rs);
                }
                case Construction ce -> nextNode = walkConstructExpression(ce);
                case New ne -> {
                    walkNewExpression(ne);
                    if (nextEOG.isEmpty() || nextEOG.getFirst() instanceof DummyNeighbor) {    // when used as a field initializer
                        IValue value = valueStack.getLast();
                        valueStack.removeLast();
                        return value;
                    }
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case While ws -> {
                    nextNode = walkWhileStatement(ws);
                    if (nextNode == null) {
                        return null;
                    }
                }
                case For ws -> {
                    nextNode = walkForStatement(ws);
                    if (nextNode == null) {
                        return null;
                    }
                }
                case ForEach fes -> {
                    nextNode = walkForEachStatement(fes);
                    if (nextNode == null) {
                        return null;
                    }
                }
                case InitializerList ile -> {
                    IJavaArray list = walkInitializerListExpression(ile);
                    if (nextEOG.isEmpty()) {    // when used as a field initializer
                        return list;
                    }
                    valueStack.add(list);
                    nodeStack.add(ile);
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case ArrayConstruction nae -> {
                    if (exceptionTracker().isTracking() && mayHaveNegativeDimension(nae)) {
                        exceptionTracker().exceptionPoint();    // NegativeArraySizeException
                    }
                    walkNewArrayExpression(nae);
                    if (nextEOG.isEmpty() || nextEOG.getFirst() instanceof Record) {    // when used as a field initializer
                        IValue value = valueStack.getLast();
                        valueStack.removeLast();
                        return value;
                    }
                    nodeStack.add(nae);
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Conditional _ -> {
                    assert nextEOG.size() == 2;
                    if (valueStack.getLast() instanceof VoidValue) {
                        valueStack.removeLast();
                        valueStack.add(new BooleanValue());
                    }
                    BooleanValue condition = (BooleanValue) valueStack.getLast();
                    valueStack.removeLast();
                    nodeStack.removeLast();
                    // paths have no block statements at the end
                    // ToDo
                    throw new JavaLanguageFeatureNotSupportedException("Conditional not supported yet");
                }
                case CatchClause _ -> {
                    // nothing for now
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Try t -> {
                    if (nextEOG.size() == 1 && nextEOG.getFirst() != t && isInside(nextEOG.getFirst(), t)) {   // the start of the statement
                        TryOutcome outcome = walkTryStatement(t);
                        if (outcome.next() == null) {
                            nodeStack.add(null);
                            return outcome.returned();
                        }
                        nextNode = outcome.next();
                    } else {    // not normalized: the end of the statement
                        assert nextEOG.size() == 1;
                        nextNode = nextEOG.getFirst();
                    }
                }
                case Synchronized _ -> {
                    // the lock has been evaluated before the body
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Throw te -> nextNode = walkThrowExpression(te);
                case Lambda le -> {
                    Function lambda = le.getFunction();
                    // ToDo
                    valueStack
                            .add(Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.FUNCTION)));
                    nodeStack.add(le);
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Empty es -> {
                    // occurs, for example, when the while loop body is empty or when ";" is only statement in a line -> we should not
                    // return then
                    assert nextEOG.size() == 1;
                    if (";".equals(es.getCode())) {
                        nextNode = nextEOG.getFirst();
                    } else {
                        return null;
                    }
                }
                case ExpressionList _ -> {
                    // indicates the end of an expression list, for example ("for (i2 = 6, i4 = 4; i2 < j; i2++)"), can be skipped
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Cast cast -> {
                    // only numeric conversions change values; reference casts keep the value
                    if (!valueStack.isEmpty() && exceptionTracker().isTracking()
                            && !PRIMITIVE_TYPES.contains(cast.getCastType().getName().getLocalName())
                            && !java.lang.Boolean.TRUE.equals(Value.nullness(valueStack.getLast()))) {
                        exceptionTracker().exceptionPoint();    // ClassCastException
                    }
                    if (!valueStack.isEmpty()) {
                        valueStack.set(valueStack.size() - 1,
                                Value.convertToPrimitive(valueStack.getLast(), cast.getCastType().getName().getLocalName()));
                    }
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Assert _ -> {
                    // ignore for now, is technically dead code
                    assert nextEOG.size() == 1;
                    nextNode = nextEOG.getFirst();
                }
                case Continue _ -> throw new JavaLanguageFeatureNotSupportedException("Continue not supported yet");
                case Break _ -> {
                    if (methodAnalysisMode) {
                        assert nextEOG.size() == 1;
                        nodeStack.add(nextEOG.getFirst());
                        return null;
                    }
                    throw new JavaLanguageFeatureNotSupportedException("Break not supported yet");
                }
                case DoWhile dw -> {
                    nextNode = walkDoWhileStatement(dw);
                    if (nextNode == null) {
                        return null;
                    }
                }
                default -> throw new IllegalStateException("Unexpected value: " + node);
            }
            assert nextNode != null;
            node = nextNode;
        }
    }

    private void walkMemberExpression(@NotNull MemberAccess me) {
        de.jplag.java_cpg.ai.variables.Type expectedCpgType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(me.getType());
        if (me.getAssignedTypes().size() != 1) {        // sometimes cpg does not set the type right (mostly with arraylists defined in class)
            expectedCpgType = new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.UNKNOWN);
        }
        boolean fieldLike = me.getRefersTo() instanceof Field || me.getRefersTo() instanceof EnumConstant || me.getRefersTo() == null;    // CPG >= 10
                                                                                                                                          // may leave
                                                                                                                                          // field/static
                                                                                                                                          // references
                                                                                                                                          // unresolved
        if (fieldLike) {
            if (valueStack.getLast() instanceof IJavaObject javaObject) {
                nodeStack.removeLast();
                // like Reference
                nodeStack.add(me);
                assert me.getName().getParent() != null;
                valueStack.removeLast();    // remove object reference
                IValue result = javaObject.accessField(me.getName().getLocalName(), expectedCpgType);
                if (result == null) {
                    Value voidResult = new VoidValue();
                    voidResult.setParentObject(javaObject);
                    result = voidResult;
                } else {
                    result.setParentObject(javaObject);
                }
                valueStack.add(result);
            } else {
                nodeStack.removeLast();
                nodeStack.add(me);
                valueStack.removeLast();    // remove object reference
                Value result = new VoidValue();
                result.setParentObject((IJavaObject) Value
                        .valueFactory(new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT)));
                valueStack.add(result);
            }
        } else if (me.getRefersTo() instanceof Method) {
            nodeStack.removeLast();
            nodeStack.add(me);
        } else {
            // unknown: look at the last item on the value stack
            IValue value = valueStack.getLast();
            if (value instanceof VoidValue) {

                valueStack.removeLast();    // remove object reference
                valueStack.add(new VoidValue());
            } else {
                throw new IllegalStateException("Unexpected value: " + value);
            }
            nodeStack.removeLast();
            nodeStack.add(me);
        }
    }

    /**
     * @param ref a reference.
     * @return the modelled library class (Integer, Math, ...) if the reference is a static field of it, null otherwise.
     */
    @Nullable
    private IJavaObject staticLibraryOwner(@NotNull Reference ref) {
        Name parent = ref.getName().getParent();
        if (parent == null) {
            return null;
        }
        Variable owner = variables.getVariable(new VariableName(parent.toString()));
        if (owner != null && owner.getValue() instanceof ISpecialObject special) {
            return special;
        }
        return null;
    }

    private void walkReference(@NotNull Reference ref) {     // adds its value to the value stack
        de.jplag.java_cpg.ai.variables.Type expectedType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(ref.getType());
        if (ref.getName().getLocalName().equals("this")) {
            // no change of its own: changes of its fields are recorded by the fields
            valueStack.add(this.object);
        } else if (ref.getRefersTo() instanceof Field fieldDeclaration && fieldDeclaration.getName().toString().equals("Comparator")) {
            throw new JavaLanguageFeatureNotSupportedException("Comparators are not supported yet.");
        } else {
            Variable variable = localVariable(ref);
            IJavaObject staticOwner = staticLibraryOwner(ref);
            if (variable != null) {
                // numbers, booleans, chars and strings are immutable: reading them is no change. Objects and arrays can be
                // changed through the reference, a read is recorded as a change.
                IValue current = variable.peekValue();
                boolean immutable = current instanceof INumberValue || current instanceof BooleanValue || current instanceof ICharValue
                        || current instanceof IStringValue;
                valueStack.add(immutable ? current : variable.getValue());
            } else if (staticOwner != null) {     // e.g. Integer.MAX_VALUE
                IValue value = staticOwner.accessField(ref.getName().getLocalName(), expectedType);
                value.setParentObject(staticOwner);
                valueStack.add(value);
            } else if (object.accessField(ref.getName().toString(),
                    new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.UNKNOWN)) != null) {
                // sometimes cpg does not insert "this".
                IValue value = object.accessField(ref.getName().toString(), expectedType);
                if (value.getType().equals(new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.VOID))) {
                    // value isn't known
                    value = Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(ref.getType()));
                }
                value.setParentObject(this.object);
                valueStack.add(value);
            } else {    // unknown reference: keep the stacks aligned with an unknown value
                valueStack.add(Value.valueFactory(expectedType));
            }
        }
        nodeStack.add(ref);
        assert ref.getNextEOG().size() == 1 || (ref.getNextEOG().size() == 2 && ref.getNextEOG().getLast() instanceof ShortCircuitOperator);
    }

    private Node walkSubscriptExpression(@NotNull Subscription se) { // adds its value to the value stack
        assert nodeStack.getLast() instanceof Literal || nodeStack.getLast() instanceof Reference || nodeStack.getLast() instanceof BinaryOperator
                || nodeStack.getLast() instanceof MemberCall || nodeStack.getLast() instanceof UnaryOperator
                || nodeStack.getLast() instanceof Subscription;
        assert !valueStack.isEmpty();
        if ((valueStack.getLast() instanceof VoidValue)) {
            valueStack.removeLast();
            valueStack.add(Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.INT)));
        }
        INumberValue indexLiteral = (INumberValue) valueStack.getLast();
        valueStack.removeLast();    // remove index value
        assert indexLiteral != null;
        IValue ref = valueStack.getLast();
        valueStack.removeLast();    // remove array reference
        boolean arrayKnown = ref instanceof IJavaArray;
        if (!(ref instanceof IJavaArray)) {
            // array might not be initialized yet
            ref = Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(se.getArrayExpression().getType()));
            if (!(ref instanceof IJavaArray)) { // cpg error
                ref = Value.getNewArayValue();
            }
        }
        if (exceptionTracker().isTracking() && !(arrayKnown && isInBounds(indexLiteral, (IJavaArray) ref))) {
            exceptionTracker().exceptionPoint();    // ArrayIndexOutOfBoundsException, NullPointerException
        }
        IValue result = ((IJavaArray) ref).arrayAccess(indexLiteral);
        result.setArrayPosition((IJavaArray) ref, indexLiteral);
        valueStack.add(result);
        nodeStack.removeLast();
        nodeStack.removeLast();
        nodeStack.add(se);
        assert se.getNextEOG().size() == 1 || (se.getNextEOG().size() == 2 && se.getNextEOG().getLast() instanceof ShortCircuitOperator);
        return se.getNextEOG().getFirst();
    }

    private void walkMemberCallExpression(@NotNull MemberCall mce) { // adds its value to the value stack
        IValue result;
        int walkedBefore = exceptionTracker().getWalkedMethodBodies();
        // the state before the call: a call that throws does not change its receiver
        List<VariableStore> beforeCall = exceptionTracker().prepareExceptionPoint();
        de.jplag.java_cpg.ai.variables.Type expectedType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(mce.getType());
        if (mce.getArguments().isEmpty()) {     // no arguments
            MemberAccess me = (MemberAccess) nodeStack.getLast();
            Name memberName = me.getName();
            if (valueStack.getLast() instanceof VoidValue || valueStack.getLast() instanceof NullValue) {
                // null value can happen: "if (opts.name == null || opts.name.isBlank())" where we dont strictly follow evaluation
                // order.
                valueStack.removeLast();
                de.jplag.java_cpg.ai.variables.Type objectType = new de.jplag.java_cpg.ai.variables.Type(
                        de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT);    // ToDo: insert right object name
                valueStack.add(new JavaObject(new AbstractInterpretation(visitedLinesRecorder, removeDeadCode, recordingChanges, ANONYMOUS_THIS_NAME),
                        objectType));
            }
            if (!(valueStack.getLast() instanceof IJavaObject) && memberName.getLocalName().equals("intValue")) { // special case
                assert valueStack.getLast() instanceof INumberValue;
                result = valueStack.getLast();
            } else if (!(valueStack.getLast() instanceof IJavaObject) && memberName.getLocalName().equals("toString")) {
                result = valueStack.getLast().unaryOperation("toString");
            } else if (!(valueStack.getLast() instanceof JavaObject)) {
                result = callMethodOfPrimitive(valueStack.getLast(), memberName.getLocalName(), expectedType);
            } else {
                IJavaObject javaObject = (JavaObject) valueStack.getLast();
                if (isNullReceiver(javaObject)) {   // Java throws a NullPointerException: no result
                    result = Value.valueFactory(expectedType);
                } else if (mce.getInvokes().isEmpty()) {   // CPG sometimes cannot find the method declaration
                    result = Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(mce.getType()));
                } else {
                    if (!javaObject.hasAbstractInterpretation() && !methodAnalysisMode) {
                        javaObject.setAbstractInterpretation(
                                new AbstractInterpretation(visitedLinesRecorder, removeDeadCode, recordingChanges, ANONYMOUS_THIS_NAME));
                    }
                    result = javaObject.callMethod(memberName.getLocalName(), null, (Method) mce.getInvokes().getLast(), expectedType);
                }
            }
        } else {
            List<IValue> argumentList = new ArrayList<>();
            for (int i = 0; i < mce.getArguments().size(); i++) {
                if (mce.getArguments().get(i) instanceof ProblemExpression) {
                    continue;
                }
                argumentList.add(valueStack.getLast());
                nodeStack.removeLast();
                valueStack.removeLast();
            }
            Collections.reverse(argumentList);
            while (!(nodeStack.getLast() instanceof MemberAccess me)) {
                // necessary for calls like g.inserirLigacao(v1,almax>=lmin && acmax>=cmin && ahmax>=hmin,v2);
                // where the arguments contain operations
                nodeStack.removeLast();
            }
            Name memberName = me.getName();
            assert memberName.getParent() != null;
            assert !valueStack.isEmpty();
            if (valueStack.getLast() instanceof VoidValue) {
                IValue voidBase = valueStack.getLast();
                valueStack.removeLast();
                if (voidBase.getParentObject() instanceof IJavaObject specialBase) {
                    // recover Integer/Math/System/... when the MemberAccess couldn't resolve refersTo
                    valueStack.add(specialBase);
                } else {
                    de.jplag.java_cpg.ai.variables.Type objectType = new de.jplag.java_cpg.ai.variables.Type(
                            de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT);
                    valueStack.add(new JavaObject(
                            new AbstractInterpretation(visitedLinesRecorder, removeDeadCode, recordingChanges, ANONYMOUS_THIS_NAME), objectType));
                }
            }
            if (!(valueStack.getLast() instanceof IJavaObject) && memberName.getLocalName().equals("equals")) { // special case
                assert argumentList.size() == 1;
                result = valueStack.getLast().binaryOperation("==", argumentList.getFirst());
            } else if (!(valueStack.getLast() instanceof IJavaObject) && memberName.getLocalName().equals("compareTo")) { // special case
                assert argumentList.size() == 1;
                argumentList.add(valueStack.getLast());
                Collections.reverse(argumentList);
                result = new de.jplag.java_cpg.ai.variables.objects.Double().callMethod("compare", argumentList, null, expectedType);
            } else if (!(valueStack.getLast() instanceof JavaObject)) {
                result = callMethodOfPrimitive(valueStack.getLast(), memberName.getLocalName(), expectedType);
            } else {
                JavaObject javaObject = (JavaObject) valueStack.getLast();
                if (!javaObject.hasAbstractInterpretation() && !methodAnalysisMode) {
                    javaObject.setAbstractInterpretation(
                            new AbstractInterpretation(visitedLinesRecorder, removeDeadCode, recordingChanges, ANONYMOUS_THIS_NAME));
                }
                if (isNullReceiver(javaObject)) {   // Java throws a NullPointerException: no result
                    result = Value.valueFactory(expectedType);
                } else {
                    result = javaObject.callMethod(memberName.getLocalName(), argumentList,
                            (!mce.getInvokes().isEmpty()) ? (Method) mce.getInvokes().getLast() : null, expectedType);
                }
            }
        }
        IValue receiver = valueStack.getLast();
        valueStack.removeLast();    // remove object reference
        if (result == null) {       // if method reference isn't known
            result = Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(mce.getType()));
        }
        if (!beforeCall.isEmpty() && callMayThrow(receiver, mce.getName().getLocalName(), result, walkedBefore)) {
            exceptionTracker().commit(beforeCall);
        }
        valueStack.add(result);
        nodeStack.removeLast();
        nodeStack.add(mce);
    }

    /**
     * @param receiver the receiver of a method call.
     * @return whether the receiver is certainly null; library models are never null.
     */
    private static boolean isNullReceiver(@NotNull IJavaObject receiver) {
        return receiver.isNull() && !(receiver instanceof ISpecialObject);
    }

    /**
     * Methods of boxed primitives (Integer, Character, ...) called on a primitive value.
     * @param base the primitive value.
     * @param methodName the method.
     * @param expectedType the type of the result.
     * @return the result.
     */
    @NotNull
    private static IValue callMethodOfPrimitive(@NotNull IValue base, @NotNull String methodName,
            @NotNull de.jplag.java_cpg.ai.variables.Type expectedType) {
        return switch (methodName) {
            case "intValue", "longValue", "doubleValue", "floatValue", "shortValue", "byteValue" -> Value.convertToPrimitive(base,
                    methodName.substring(0, methodName.length() - "Value".length()));
            case "charValue", "booleanValue" -> base;
            case "toString" -> base.unaryOperation("toString");
            default -> Value.valueFactory(expectedType);
        };
    }

    private void walkDeclarationStatement(@NotNull DeclarationStatement ds) {
        for (int i = ds.getDeclarations().size() - 1; i >= 0; i--) {
            de.jplag.java_cpg.ai.variables.Type expectedType = de.jplag.java_cpg.ai.variables.Type
                    .fromCpgType(((de.fraunhofer.aisec.cpg.graph.declarations.Variable) ds.getDeclarations().get(i)).getType());
            if (((de.fraunhofer.aisec.cpg.graph.declarations.Variable) ds.getDeclarations().get(i)).getInitializer() == null) {
                Variable newVar = new Variable(new VariableName((ds.getDeclarations().get(i)).getName().toString()),
                        de.jplag.java_cpg.ai.variables.Type
                                .fromCpgType(((de.fraunhofer.aisec.cpg.graph.declarations.Variable) ds.getDeclarations().get(i)).getType()));
                newVar.setInitialValue();
                variables.addVariable(newVar);
                nodeStack.removeLast();
            } else {
                if (((de.fraunhofer.aisec.cpg.graph.declarations.Variable) ds.getDeclarations().get(i))
                        .getInitializer() instanceof ProblemExpression) {
                    // CPG does not translate int x = switch (...) {...}: the initializer has no EOG, its value is unknown (the
                    // value stack holds values of earlier statements)
                    valueStack.add(Value.valueFactory(expectedType));
                    nodeStack.addLast(DummyNeighbor.getInstance());
                }
                if (valueStack.isEmpty()) {
                    valueStack.add(new VoidValue());
                    nodeStack.addLast(DummyNeighbor.getInstance());
                }
                if (valueStack.getLast() instanceof IJavaObject javaObject && javaObject.isNull()
                        && expectedType.getTypeEnum() != de.jplag.java_cpg.ai.variables.Type.TypeEnum.OBJECT) {
                    // Fix for missing types in null literals
                    valueStack.removeLast();
                    valueStack.add(Value.valueFactory(expectedType));
                    valueStack.getLast().setInitialValue();
                }
                assert !valueStack.isEmpty();
                IValue initialValue = Value.convertToPrimitive(valueStack.getLast(),
                        ((de.fraunhofer.aisec.cpg.graph.declarations.Variable) ds.getDeclarations().get(i)).getType().getName().getLocalName());
                Variable variable = new Variable((ds.getDeclarations().get(i)).getName().toString(), copyIfPrimitive(initialValue));
                variables.addVariable(variable);
                nodeStack.removeLast();
                nodeStack.removeLast();
                valueStack.removeLast();
                if (ds.getNextEOG().getFirst() instanceof ForEach) {
                    valueStack.add(variable.getValue());
                }
            }
        }
        assert ds.getNextEOG().size() == 1;
    }

    private Node walkAssignExpression(@NotNull Assign ae) {
        if (!ae.getRhs().isEmpty() && ae.getRhs().getFirst() instanceof ProblemExpression) {
            // CPG does not translate x = switch (...) {...}: the right side has no EOG, its value is unknown
            valueStack.add(Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(ae.getLhs().getFirst().getType())));
            nodeStack.add(DummyNeighbor.getInstance());
        }
        assert !valueStack.isEmpty();
        if (ae.getLhs().getFirst() instanceof Subscription) {
            assert ae.getLhs().size() == 1;
            IValue rhs = valueStack.getLast();
            valueStack.removeLast();
            IValue oldValue = valueStack.getLast();
            valueStack.removeLast();
            String compoundOperator = compoundOperator(ae.getOperatorCode());
            IValue newValue = compoundOperator == null ? rhs : checkedBinaryOperation(oldValue, compoundOperator, rhs);
            newValue = Value.convertToPrimitive(newValue, ae.getLhs().getFirst().getType().getName().getLocalName());
            assignToLValue(ae.getLhs().getFirst(), oldValue, newValue);
            // sometimes the value of assign is used after, so leave the assigned value on the stack
            valueStack.add(newValue);
        } else {
            String lhsTypeName = ae.getLhs().getFirst().getType().getName().getLocalName();
            Variable variable = localVariable(nodeStack.get(nodeStack.size() - 2));
            if (variable == null || nodeStack.get(nodeStack.size() - 2) instanceof MemberAccess) { // class access
                IJavaObject classVal;
                if (nodeStack.get(nodeStack.size() - 2).getName().getParent() == null) {    // this class
                    classVal = variables.getThisObject();    // the field records its change
                } else {
                    assert nodeStack.get(nodeStack.size() - 2).getName().getParent() != null;
                    classVal = valueStack.get(valueStack.size() - 2).getParentObject();
                }
                assert classVal != null;
                String compoundOperator = compoundOperator(ae.getOperatorCode());
                if (compoundOperator != null) {
                    de.jplag.java_cpg.ai.variables.Type expectedType = new de.jplag.java_cpg.ai.variables.Type(
                            de.jplag.java_cpg.ai.variables.Type.TypeEnum.UNKNOWN);
                    IValue oldValue = classVal.accessField((nodeStack.get(nodeStack.size() - 2)).getName().getLocalName(), expectedType);
                    assert oldValue != null;
                    IValue newValue = Value.convertToPrimitive(checkedBinaryOperation(oldValue, compoundOperator, valueStack.getLast()), lhsTypeName);
                    classVal.changeField((nodeStack.get(nodeStack.size() - 2)).getName().getLocalName(), newValue);
                } else {
                    classVal.changeField((nodeStack.get(nodeStack.size() - 2)).getName().getLocalName(),
                            copyIfPrimitive(Value.convertToPrimitive(valueStack.getLast(), lhsTypeName)));
                }
            } else {
                String compoundOperator = compoundOperator(ae.getOperatorCode());
                if (compoundOperator != null) {
                    variable.setValue(Value.convertToPrimitive(checkedBinaryOperation(variable.getValue(), compoundOperator, valueStack.getLast()),
                            lhsTypeName));
                } else {
                    variable.setValue(copyIfPrimitive(Value.convertToPrimitive(valueStack.getLast(), lhsTypeName)));
                }
            }
            nodeStack.removeLast();
            // sometimes the value of assign is used after, so don't remove it
        }
        assert ae.getNextEOG().size() == 1;
        return ae.getNextEOG().getFirst();
    }

    /**
     * @param node an expression that may name a local variable.
     * @return the local variable (or parameter) the expression refers to; null for fields, which live in objects.
     */
    @Nullable
    private Variable localVariable(@Nullable Node node) {
        // inferred fields come from CPG resolution errors (e.g. duplicate declarations): fall back to the local lookup
        if (node == null || (node instanceof Reference reference && reference.getRefersTo() instanceof Field field && !field.isInferred())) {
            return null;
        }
        return variables.getVariable(new VariableName(node.getName().toString()));
    }

    /**
     * Schedules the removal of dead code; it is removed after the analysis if no execution reached it.
     */
    private void scheduleRemoval(@NotNull Node deadCode, @NotNull Runnable removal) {
        if (removeDeadCode) {
            visitedLinesRecorder.scheduleRemoval(deadCode, removal);
        }
    }

    /**
     * Schedules the removal of a loop whose body never runs. The loop is only removed if evaluating its header has no side
     * effects.
     * @param loop the loop.
     * @param header the expressions evaluated even if the body never runs (initializer, condition, iterable).
     */
    private void scheduleLoopRemoval(@NotNull Loop loop, Node... header) {
        if (loop.getStatement() == null || java.util.Arrays.stream(header).anyMatch(AbstractInterpretation::hasSideEffects)) {
            return;
        }
        scheduleRemoval(loop.getStatement(), () -> removeStatement(loop));
    }

    /**
     * @param node an expression.
     * @return whether evaluating the expression may change the state (calls, assignments, increments, object creation).
     */
    private static boolean hasSideEffects(@Nullable Node node) {
        if (!(node instanceof AstNode astNode)) {
            return false;
        }
        for (AstNode child : SubgraphWalker.INSTANCE.flattenAST(astNode, _ -> Boolean.FALSE)) {
            if (child instanceof Call || child instanceof Assign || child instanceof New || child instanceof Construction
                    || (child instanceof UnaryOperator unary && (unary.getOperatorCode().equals("++") || unary.getOperatorCode().equals("--")))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Removes a statement from the block that contains it.
     * @param statement the statement.
     * @return whether the statement was found in a block and removed.
     */
    private static boolean removeStatement(@NotNull Node statement) {
        if (statement.getAstParent() instanceof Block parent && removeFrom(parent, statement)) {
            disconnectEog(statement);
            return true;
        }
        Node root = statement;
        while (root.getAstParent() != null) {
            root = root.getAstParent();
        }
        if (!(root instanceof AstNode astRoot)) {
            return false;
        }
        for (AstNode node : SubgraphWalker.INSTANCE.flattenAST(astRoot, _ -> Boolean.FALSE)) {
            if (node instanceof Block block && removeFrom(block, statement)) {
                disconnectEog(statement);
                return true;
            }
        }
        return false;
    }

    /**
     * Takes a removed subtree out of the evaluation order graph: the edges into and out of it are removed, and every node
     * that led into the subtree is connected to every node the subtree led to, so the paths around it stay intact.
     * @param removed the root of the removed subtree.
     */
    static void disconnectEog(@NotNull Node removed) {
        disconnectEog(removed, null);
    }

    /**
     * Takes a dead statement out of the evaluation order graph and puts an empty block in its place.
     * @param dead the dead statement.
     * @return the empty block, connected like the statement was.
     */
    @NotNull
    private static Block replaceWithEmptyBlock(@NotNull Node dead) {
        Block empty = new Block();
        empty.setLocation(dead.getLocation());
        disconnectEog(dead, empty);
        return empty;
    }

    /**
     * @param removed the root of the removed subtree.
     * @param replacement a node without edges that takes the place of the subtree, or null to connect the predecessors of
     * the subtree to its successors directly.
     */
    private static void disconnectEog(@NotNull Node removed, @Nullable Node replacement) {
        Set<Node> subtree = Collections.newSetFromMap(new IdentityHashMap<>());
        subtree.add(removed);
        if (removed instanceof AstNode astNode) {
            subtree.addAll(SubgraphWalker.INSTANCE.flattenAST(astNode, _ -> Boolean.FALSE));
        }
        List<EvaluationOrder> incoming = new ArrayList<>();
        Map<EvaluationOrder, java.lang.Integer> incomingIndex = new IdentityHashMap<>();   // the order of the edges matters
        List<Node> successors = new ArrayList<>();
        List<EvaluationOrder> toRemove = new ArrayList<>();
        for (Node node : subtree) {
            for (EvaluationOrder edge : new ArrayList<>(node.getPrevEOGEdges())) {
                toRemove.add(edge);
                if (!subtree.contains(edge.getStart())) {
                    incoming.add(edge);
                    incomingIndex.put(edge, edge.getStart().getNextEOGEdges().indexOf(edge));
                }
            }
            for (EvaluationOrder edge : new ArrayList<>(node.getNextEOGEdges())) {
                toRemove.add(edge);
                if (!subtree.contains(edge.getEnd()) && successors.stream().noneMatch(n -> n == edge.getEnd())) {
                    successors.add(edge.getEnd());
                }
            }
        }
        for (EvaluationOrder edge : toRemove) {
            edge.getStart().getNextEOGEdges().remove(edge);
            edge.getEnd().getPrevEOGEdges().remove(edge);
        }
        if (replacement != null) {
            for (EvaluationOrder in : incoming) {
                // at the place of the replaced edge: the walker takes the first edge of an if as its then branch
                List<EvaluationOrder> edges = in.getStart().getNextEOGEdges();
                int index = Math.clamp(incomingIndex.get(in), 0, edges.size());
                edges.add(index, new EvaluationOrder(in.getStart(), replacement, false, in.getBranch()));
            }
            for (Node successor : successors) {
                replacement.getNextEOGEdges().add(new EvaluationOrder(replacement, successor, false, null));
            }
            return;
        }
        for (EvaluationOrder in : incoming) {
            Node predecessor = in.getStart();
            for (Node successor : successors) {
                if (predecessor.getNextEOGEdges().stream().noneMatch(e -> e.getEnd() == successor)) {
                    predecessor.getNextEOGEdges().add(new EvaluationOrder(predecessor, successor, false, in.getBranch()));
                }
            }
        }
    }

    private static boolean removeFrom(@NotNull Block block, @NotNull Node statement) {
        if (block.getStatements().stream().noneMatch(s -> s == statement)) {
            return false;
        }
        List<Expression> statements = new ArrayList<>(block.getStatements());
        statements.removeIf(s -> s == statement);
        block.setStatements(statements);
        return true;
    }

    /**
     * Makes {@code target} the current variable store again, taking over the state of the current store if a nested
     * construct replaced it.
     */
    private void adoptStore(@NotNull VariableStore target) {
        if (variables != target) {
            target.assignFrom(variables);
            variables = target;
        }
        this.object = variables.getThisObject();
    }

    /**
     * Applies a binary operator after Java's binary numeric promotion (JLS 5.6): if one operand is a double the other is
     * converted to double, else if one is a long the other is converted to long, else chars become ints. Shift operators
     * promote each operand on its own. Non-numeric operands are passed through unchanged.
     */
    @NotNull
    static IValue binaryOperation(@NotNull IValue left, @NotNull String operator, @NotNull IValue right) {
        if (left instanceof INumberValue && right instanceof INumberValue) {
            de.jplag.java_cpg.ai.variables.Type.TypeEnum leftType = left.getType().getTypeEnum();
            de.jplag.java_cpg.ai.variables.Type.TypeEnum rightType = right.getType().getTypeEnum();
            de.jplag.java_cpg.ai.variables.Type.TypeEnum charType = de.jplag.java_cpg.ai.variables.Type.TypeEnum.CHAR;
            if (operator.equals("<<") || operator.equals(">>") || operator.equals(">>>")) {
                if (leftType == charType) {
                    left = Value.convertToPrimitive(left, "int");
                }
                if (rightType != de.jplag.java_cpg.ai.variables.Type.TypeEnum.INT) {
                    right = Value.convertToPrimitive(right, "int");
                }
            } else if (leftType != rightType && !(leftType == charType && rightType == charType)) {
                String target;
                if (leftType == de.jplag.java_cpg.ai.variables.Type.TypeEnum.FLOAT
                        || rightType == de.jplag.java_cpg.ai.variables.Type.TypeEnum.FLOAT) {
                    target = "double";
                } else if (leftType == de.jplag.java_cpg.ai.variables.Type.TypeEnum.LONG
                        || rightType == de.jplag.java_cpg.ai.variables.Type.TypeEnum.LONG) {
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

    /**
     * Adds the parameters of a called method or constructor as variables to the current scope. Arguments of a variadic
     * parameter are packed into an array; missing arguments become unknown values.
     * @param parameters the declared parameters.
     * @param arguments the argument values in declaration order.
     */
    private void bindParameters(@NotNull List<Parameter> parameters, @NotNull List<IValue> arguments) {
        for (int i = 0; i < parameters.size(); i++) {
            Parameter parameter = parameters.get(i);
            IValue argument;
            boolean lastParameter = i == parameters.size() - 1;
            if (parameter.isVariadic() && lastParameter && !(arguments.size() == parameters.size() && arguments.get(i) instanceof IJavaArray)) {
                // f(1, 2, 3) for f(int... xs): pack the remaining arguments into an array
                argument = Value.getNewArayValue(new ArrayList<>(arguments.subList(Math.min(i, arguments.size()), arguments.size())));
            } else if (i < arguments.size()) {
                argument = Value.convertToPrimitive(arguments.get(i), parameter.getType().getName().getLocalName());
            } else {
                argument = Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(parameter.getType()));
            }
            variables.addVariable(new Variable(new VariableName(parameter.getName().getLocalName()), copyIfPrimitive(argument)));
        }
    }

    /**
     * @param operatorCode the operator code of an assignment, e.g. "=", "+=" or ">>>=".
     * @return the binary operator of a compound assignment (e.g. "+" for "+="), or null for a plain assignment.
     */
    @Nullable
    static String compoundOperator(@Nullable String operatorCode) {
        if (operatorCode == null || operatorCode.equals("=") || !operatorCode.endsWith("=")) {
            return null;
        }
        return operatorCode.substring(0, operatorCode.length() - 1);
    }

    /**
     * Primitive values are copied when stored so that later in-place changes (e.g. merges) of one variable do not leak into
     * another variable holding the same value object. Objects keep reference semantics.
     */
    @NotNull
    private static IValue copyIfPrimitive(@NotNull IValue value) {
        if (value instanceof IJavaObject) {
            return value;
        }
        return value.copy();
    }

    /**
     * Stores a new value in the location the target expression refers to (local variable, field or array element).
     * @param target the expression that is written, e.g. the operand of ++ or the left-hand side of an assignment.
     * @param targetValue the value the target expression evaluated to; carries the parent object / array position.
     * @param newValue the value to store.
     */
    private void assignToLValue(@NotNull Node target, @NotNull IValue targetValue, @NotNull IValue newValue) {
        // implicit narrowing of ++/--/op= to the variable's type, e.g. short s = 32767; s++ -> -32768
        IValue stored = copyIfPrimitive(
                target instanceof Expression expression ? Value.convertToPrimitive(newValue, expression.getType().getName().getLocalName())
                        : newValue);
        switch (target) {
            case Subscription _ -> {
                Pair<IJavaArray, INumberValue> position = targetValue.getArrayPosition();
                if (position != null) {
                    position.component1().arrayAssign(position.component2(), stored);
                }
            }
            case MemberAccess memberAccess -> {
                IJavaObject parent = targetValue.getParentObject();
                if (parent != null) {
                    parent.changeField(memberAccess.getName().getLocalName(), stored);
                }
            }
            case Reference reference -> {
                Variable variable = localVariable(reference);
                if (variable != null) {
                    variable.setValue(stored);
                } else {
                    IJavaObject parent = targetValue.getParentObject() != null ? targetValue.getParentObject() : object;
                    if (parent != null) {
                        parent.changeField(reference.getName().getLocalName(), stored);
                    }
                }
            }
            default -> {
                // not an assignable expression (e.g. a literal): nothing to store
            }
        }
    }

    private Node walkShortCircuitOperator(@NotNull ShortCircuitOperator scop) {
        assert scop.getPrevEOG().size() == 2;
        if (valueStack.get(valueStack.size() - 2) instanceof VoidValue) {
            valueStack.set(valueStack.size() - 2, new BooleanValue());
        }
        if (!(valueStack.get(valueStack.size() - 2) instanceof BooleanValue)) {
            valueStack.remove(valueStack.size() - 2);
        }
        BooleanValue value1 = (BooleanValue) valueStack.get(valueStack.size() - 2);
        if (valueStack.getLast() instanceof VoidValue) {
            valueStack.removeLast();
            valueStack.add(new BooleanValue());
        }
        BooleanValue value2 = (BooleanValue) valueStack.getLast();
        valueStack.removeLast();
        valueStack.removeLast();
        // like a binary operator: the two operand nodes are replaced by the operator node
        nodeStack.removeLast();
        nodeStack.removeLast();
        nodeStack.add(scop);
        if (Objects.equals(scop.getOperatorCode(), "||")) {
            valueStack.add(value1.binaryOperation("||", value2));
        } else if (Objects.equals(scop.getOperatorCode(), "&&")) {
            valueStack.add(value1.binaryOperation("&&", value2));
        } else {
            throw new JavaLanguageFeatureNotSupportedException(scop.getOperatorCode() + " is not supported in ShortCircuitOperator");
        }
        assert scop.getNextEOG().size() == 1 || scop.getNextEOG().size() == 2;
        return scop.getNextEOG().getFirst();
    }

    private void walkBinaryOperator(@NotNull BinaryOperator bop) {
        assert valueStack.size() >= 2 && !nodeStack.isEmpty();
        String operator = bop.getOperatorCode();
        assert operator != null;
        IValue result = checkedBinaryOperation(valueStack.get(valueStack.size() - 2), operator, valueStack.getLast());
        assert nodeStack.size() >= 2;
        nodeStack.removeLast();
        nodeStack.removeLast();
        nodeStack.add(bop);
        valueStack.removeLast();
        valueStack.removeLast();
        valueStack.add(result);
    }

    private Node walkUnaryOperator(@NotNull UnaryOperator uop) {
        assert !valueStack.isEmpty() && !nodeStack.isEmpty();
        String operator = uop.getOperatorCode();
        assert operator != null;
        IValue operand = valueStack.getLast();
        IValue result = operand.unaryOperation(operator);
        boolean incrementOrDecrement = "++".equals(operator) || "--".equals(operator);
        if (incrementOrDecrement) {
            // values are immutable for ++/--: write the new value back to the operand
            assignToLValue(uop.getInput(), operand, result);
        }
        nodeStack.removeLast();
        nodeStack.add(uop);
        valueStack.removeLast();
        // x++ evaluates to the old value, ++x to the new one
        valueStack.add(incrementOrDecrement && uop.isPostfix() ? operand : result);
        if (uop.getNextEOG().isEmpty()) {      // when throw is the last statement in a block
            Return nextNode = new Return();
            nextNode.setReturnValue(new Expression() {
            });
            return nextNode;
        } else {
            assert uop.getNextEOG().size() == 1 || (uop.getNextEOG().size() == 2
                    && uop.getNextEOG().getLast() instanceof ShortCircuitOperator) : "Unexpected successors of unary operator " + uop.getCode() + ": "
                            + uop.getNextEOG();
            return uop.getNextEOG().getFirst();
        }
    }

    private Node walkThrowExpression(@NotNull Throw te) {
        exceptionTracker().exceptionPoint();
        // The exception's value (e.g. from a New) is on the stack; discard it.
        if (te.getException() != null && !valueStack.isEmpty()) {
            valueStack.removeLast();
        }
        nodeStack.add(te);
        if (te.getNextEOG().isEmpty()) {    // throw at end of method
            Return nextNode = new Return();
            nextNode.setReturnValue(new Expression() {
            });
            return nextNode;
        }
        assert te.getNextEOG().size() == 1;
        return te.getNextEOG().getFirst();
    }

    @Nullable
    private Node walkIfStatement(@NotNull IfElse ifStmt) {
        Node nextNode;
        List<Node> nextEOG = ifStmt.getNextEOG();
        // detect infinite loops when no Block inserted by cpg
        if (!lastVisitedLoopOrIf.isEmpty() && lastVisitedLoopOrIf.contains(ifStmt)) {
            nodeStack.add(null);
            return null;
        }
        lastVisitedLoopOrIf.addLast(ifStmt);
        if (valueStack.getLast() instanceof VoidValue) {
            valueStack.removeLast();
            valueStack.add(new BooleanValue());
        }
        assert valueStack.getLast() instanceof BooleanValue : "Expected BooleanValue on value stack, but found: " + valueStack.getLast().getClass();
        BooleanValue condition = (BooleanValue) valueStack.getLast();
        valueStack.removeLast();
        boolean runThenBranch = true;
        boolean runElseBranch = true;
        Node thenBlock = ifStmt.getThenStatement(); // not always a block
        Node elseBlock = ifStmt.getElseStatement();
        if (thenBlock == null || nextEOG.getFirst() instanceof DummyNeighbor) {
            runThenBranch = false;
        }
        if (elseBlock == null || nextEOG.getLast() instanceof DummyNeighbor) {
            runElseBranch = false;
        }
        if (condition.getInformation() && !recordingChanges.isRecording()) {
            if (condition.getValue()) {
                runElseBranch = false;
                if (ifStmt.getElseStatement() != null) {
                    // Dead code detected: the else branch never runs
                    visitedLinesRecorder.recordDetectedDeadLines(ifStmt.getElseStatement());
                }
                if (ifStmt.getElseStatement() != null) {
                    Node deadElse = ifStmt.getElseStatement();
                    scheduleRemoval(deadElse, () -> {
                        if (ifStmt.getElseStatement() == deadElse) {
                            disconnectEog(deadElse);
                            ifStmt.getElseStatementEdge().clear();     // setElseStatement(null) is ignored by the CPG
                        }
                    });
                }
            } else {
                runThenBranch = false;
                // Dead code detected
                visitedLinesRecorder.recordDetectedDeadLines(ifStmt.getThenStatement());
                Node deadThen = ifStmt.getThenStatement();
                if (deadThen != null) {
                    scheduleRemoval(deadThen, () -> {
                        // the whole if can go if nothing else remains; its condition is evaluated in any case
                        if (ifStmt.getElseStatement() == null && !hasSideEffects(ifStmt.getCondition()) && removeStatement(ifStmt)) {
                            return;
                        }
                        if (ifStmt.getThenStatement() == deadThen) {
                            // an if needs a then statement: keep the condition (it has side effects) with an empty block
                            ifStmt.setThenStatement(replaceWithEmptyBlock(deadThen));
                        }
                    });
                }
            }
        }
        nodeStack.removeLast();     // remove condition
        if (nextEOG.size() != 2) {
            throw new CpgErrorException("Expected 2 statements in if next EOG, found: " + nextEOG.size());
        }
        // Every branch must leave its result in the store it started with (originalVariables), so that references to it stay
        // valid. elseVariables is the state before the if: it is the input of the else branch when both branches run, and the
        // state of the skipped branch otherwise.
        VariableStore originalVariables = variables;
        VariableStore elseVariables = new VariableStore(variables);
        // a branch that ends with a return (graphWalker returns the returned value) does not reach the join
        boolean thenReturned = false;
        boolean elseReturned = false;
        // then statement
        if (runThenBranch) {
            boolean restoreBlock = false;
            if (!(ifStmt.getThenStatement() instanceof Block) && !(ifStmt.getThenStatement() instanceof BranchingNode)) {
                restoreBlock = true;
                Block block = new Block();
                block.setNextEOG(ifStmt.getThenStatement().getNextEOG());
                ifStmt.getThenStatement().setNextEOG(List.of(block));
            }
            variables.newScope();
            thenReturned = graphWalker(nextEOG.getFirst()) != null;
            variables.removeScope();
            adoptStore(originalVariables);
            if (restoreBlock) {
                ifStmt.getThenStatement().setNextEOG(ifStmt.getThenStatement().getNextEOG().getFirst().getNextEOG());
            }
            if (!nodeStack.isEmpty()
                    && (nodeStack.getLast() == null && elseBlock != null && ifStmt.getElseStatement() == null && !elseBlock.getNextEOG().isEmpty())) {
                // special case for dead else branch
                assert elseBlock.getNextEOG().size() == 1;
                nodeStack.add(elseBlock.getNextEOG().getFirst());
            }
            if (nodeStack.isEmpty() || nodeStack.getLast() == null) {
                nodeStack.add(nextEOG.getLast());
            }
        }
        // else statement
        if (runElseBranch) {
            if (ifStmt.getElseStatement() instanceof IfElse) {  // this loop is a loop with if else
                ifElseCounter++;
            }
            boolean restoreBlock = false;
            if (!(ifStmt.getElseStatement() instanceof Block) && !(ifStmt.getElseStatement() instanceof BranchingNode)) {
                restoreBlock = true;
                Block block = new Block();
                block.setNextEOG(ifStmt.getElseStatement().getNextEOG());
                ifStmt.getElseStatement().setNextEOG(List.of(block));
            }
            if (runThenBranch) {
                variables = elseVariables;
                this.object = variables.getThisObject();
            }
            variables.newScope();
            elseReturned = graphWalker(nextEOG.getLast()) != null;
            variables.removeScope();
            if (runThenBranch) {
                elseVariables = variables;      // result of the else branch, merged below
                variables = originalVariables;
                this.object = variables.getThisObject();
            } else {
                adoptStore(originalVariables);
            }
            if (nodeStack.getLast() == null) {
                nodeStack.add(nextEOG.getFirst());
            }
            if (restoreBlock) {
                ifStmt.getElseStatement().setNextEOG(ifStmt.getElseStatement().getNextEOG().getFirst().getNextEOG());
            }
        }
        // merge the states of all paths that reach the join
        boolean conditionKnown = condition.getInformation() && !recordingChanges.isRecording();
        if (runThenBranch && runElseBranch) {
            if (thenReturned && !elseReturned) {
                originalVariables.assignFrom(elseVariables);
            } else if (!thenReturned && !elseReturned) {
                originalVariables.merge(elseVariables);
            }
        } else if (runThenBranch) {
            if (!condition.getInformation()) {
                // the implicit empty else path (state before the if) reaches the join
                if (thenReturned) {
                    originalVariables.assignFrom(elseVariables);
                } else {
                    originalVariables.merge(elseVariables);
                }
                nodeStack.add(nextEOG.getLast());
            }
        } else if (runElseBranch) {
            if (!condition.getInformation()) {
                if (elseReturned) {
                    originalVariables.assignFrom(elseVariables);
                } else {
                    originalVariables.merge(elseVariables);
                }
            }
        } else {    // no branch is run
            nodeStack.add(nextEOG.getLast());
        }
        // no path reaches the code after the if: every path that can be taken returned
        boolean terminates;
        if (runThenBranch && runElseBranch) {
            terminates = thenReturned && elseReturned;
        } else if (runThenBranch) {
            terminates = thenReturned && conditionKnown && condition.getValue();
        } else if (runElseBranch) {
            terminates = elseReturned && conditionKnown && !condition.getValue();
        } else {
            terminates = false;
        }
        variables = originalVariables;
        this.object = variables.getThisObject(); // Update object reference
        nextNode = nodeStack.getLast();
        lastVisitedLoopOrIf.remove(ifStmt);
        if (ifElseCounter > 0) {
            ifElseCounter--;
            if (!terminates) {
                return null;
            }
        }
        if (terminates && !returnStorage.isEmpty()) {
            // return in every branch: continue with a return of the (merged) returned values
            valueStack.add(returnStorage.getLast());
            nextNode = new Return();
            ((Return) nextNode).setReturnValue(new Expression() {
            });
        }
        return nextNode;
    }

    private IValue walkReturnStatement(@NotNull Return rs) {
        IValue result;
        if (rs.getReturnValues().isEmpty() || valueStack.isEmpty()) {
            result = new VoidValue();
        } else if (rs.getReturnValue() instanceof ProblemExpression problem) {
            // CPG does not translate return switch (...) {...}: no EOG, the value stack holds values of earlier statements
            result = Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(problem.getType()));
        } else {
            result = valueStack.getLast();
            valueStack.removeLast();
        }
        if (!lastVisitedLoopOrIf.isEmpty()) {
            // we are inside a loop or if statement
            returnStorage.addLast(result);
        } else {
            result = mergeStoredReturns(result, rs.getReturnValues().isEmpty());
        }
        nodeStack.add(null);
        return result;
    }

    @NotNull
    private Node walkConstructExpression(@NotNull Construction ce) {
        // inside Constructors, no New nodes come after Construction nodes
        if (inConstructor && !(ce.getNextEOG().getFirst() instanceof New)) {
            Constructor constructor = ce.getConstructor();
            if (constructor == null) {
                if (ce.getName().toString().equals("java.lang.Exception") || ce.getName().toString().equals("java.lang.RuntimeException")
                        || ce.getName().toString().equals("java.lang.Throwable")
                        || ce.getName().toString().equals("java.lang.IllegalArgumentException")) {
                    // skip exception
                    assert ce.getNextEOG().size() == 1;
                    return ce.getNextEOG().getFirst();
                }
                throw new CpgErrorException("Constructor not present in Construction");
            }
            List<Node> eog = constructor.getNextEOG();
            if (!(eog.isEmpty())) { // Constructor has a body
                List<IValue> arguments = new ArrayList<>();
                if (!ce.getArguments().isEmpty()) {
                    int size = ce.getArguments().size();
                    for (int i = 0; i < size; i++) {
                        arguments.add(valueStack.getLast());
                        valueStack.removeLast();
                        nodeStack.removeLast();
                    }
                }
                Collections.reverse(arguments);
                // own scope, so that the parameters of the called constructor do not overwrite the caller's variables
                visitedLinesRecorder.recordMethodEntered(constructor);
                int previousFrame = variables.enterFrame();
                bindParameters(constructor.getParameters(), arguments);
                graphWalker(eog.getFirst());
                variables.exitFrame(previousFrame);
            }
        } else {
            nodeStack.add(ce);
        }
        assert ce.getNextEOG().size() == 1;
        return ce.getNextEOG().getFirst();
    }

    private Node walkSwitchStatement(@NotNull Switch sw) { // ToDo delete dead Code in switch
        Node nextNode;
        assert !valueStack.isEmpty();
        IValue selector = valueStack.getLast();
        VariableStore entryStore = variables;
        VariableStore originalVariables = new VariableStore(variables);
        VariableStore result = null;
        nodeStack.removeLast();
        // only the entries whose label may match the selector run; the default only if no label matches for sure
        List<Node> entries = sw.getNextEOG();
        List<java.lang.Boolean> matches = new ArrayList<>();
        for (Node entry : entries) {
            matches.add(caseOf(entry) instanceof Case caseNode ? caseMatches(selector, caseNode) : null);
        }
        boolean someCaseMatches = matches.contains(java.lang.Boolean.TRUE);
        List<Node> runEntries = new ArrayList<>();
        List<Node> deadEntries = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            Node label = caseOf(entries.get(i));
            boolean dead = (label instanceof Case && java.lang.Boolean.FALSE.equals(matches.get(i)))
                    || (someCaseMatches && !java.lang.Boolean.TRUE.equals(matches.get(i)) && (label instanceof Case || label instanceof Default));
            (dead ? deadEntries : runEntries).add(entries.get(i));
        }
        if (runEntries.isEmpty()) {     // no label matches and there is no default: keep the walk simple
            runEntries = entries;
            deadEntries = List.of();
        }
        if (!recordingChanges.isRecording()) {
            for (Node deadEntry : deadEntries) {
                recordDeadCase(sw, caseOf(deadEntry));
            }
        }
        for (Node branch : runEntries) {
            variables = new VariableStore(originalVariables);
            this.object = variables.getThisObject();
            variables.newScope();
            graphWalker(branch);
            variables.removeScope();
            if (result == null) {
                result = variables;
            } else {
                result.merge(variables);
            }
        }
        variables = result;
        assert variables != null;
        adoptStore(entryStore);     // keep the store of the caller: references to it stay valid
        nextNode = nodeStack.getLast();
        if (nextNode != null && sw.getStatement() instanceof Block body && body.getNextEOG().size() == 1) {
            // the walk of the last entry may stop at the label of the next case (the CPG models fall-through between cases):
            // continue after the switch
            nextNode = body.getNextEOG().getFirst();
        } else if (nextNode instanceof Block block) {  // scoped switch statements have an extra block
            assert block.getNextEOG().size() == 1;
            nextNode = block.getNextEOG().getFirst();
        }
        return nextNode;
    }

    /**
     * @param entry an EOG successor of a switch statement.
     * @return the case or default label the entry leads to, null if not found.
     */
    @Nullable
    private static Node caseOf(@NotNull Node entry) {
        Node node = entry;
        for (int i = 0; i < 10 && node != null; i++) {
            if (node instanceof Case || node instanceof Default) {
                return node;
            }
            node = node.getNextEOG().size() == 1 ? node.getNextEOG().getFirst() : null;
        }
        return null;
    }

    /**
     * @param selector the value of the switch selector.
     * @param caseNode a case label.
     * @return whether the label equals the selector: TRUE or FALSE if known, null if unknown.
     */
    @Nullable
    private static java.lang.Boolean caseMatches(@NotNull IValue selector, @NotNull Case caseNode) {
        if (!(caseNode.getCaseExpression() instanceof Literal<?> literal) || literal.getValue() == null) {
            return null;    // e.g. enum constants, several labels
        }
        IValue label = Value.valueFactory(literal.getValue());
        if (selector instanceof IStringValue string && label instanceof IStringValue labelString) {
            if (string.getInformation() && labelString.getInformation()) {
                return Objects.equals(string.getValue(), labelString.getValue());
            }
            return null;
        }
        if ((selector instanceof INumberValue || selector instanceof ICharValue) && (label instanceof INumberValue || label instanceof ICharValue)) {
            if (selector.binaryOperation("==", label) instanceof BooleanValue equal && equal.getInformation()) {
                return equal.getValue();
            }
        }
        return null;
    }

    /**
     * Records the statements of a case that is never selected as dead. Statements reached by fall-through from a previous
     * case are visited and therefore not reported.
     */
    private void recordDeadCase(@NotNull Switch sw, @Nullable Node label) {
        if (label == null || !(sw.getStatement() instanceof Block body)) {
            return;
        }
        boolean inCase = false;
        for (Node statement : body.getStatements()) {
            if (statement == label) {
                inCase = true;
            } else if (statement instanceof Case || statement instanceof Default) {
                inCase = false;
            } else if (inCase) {
                visitedLinesRecorder.recordDetectedDeadLines(statement);
            }
        }
    }

    private void walkNewExpression(@NotNull New ne) {
        Construction ce = (Construction) nodeStack.getLast();
        Record classNode = (Record) ce.getInstantiates();
        if (exceptionTracker().isTracking() && (classNode == null || classNode.getConstructors().stream().allMatch(c -> c.getBody() == null))
                && !NO_THROW_CONSTRUCTIONS.contains(ce.getName().getLocalName()) && !isThrowableName(ce.getName().getLocalName())) {
            exceptionTracker().exceptionPoint();    // a constructor that is not analyzed
        }
        List<IValue> arguments = new ArrayList<>();
        nodeStack.removeLast();     // remove Construction
        if (!ce.getArguments().isEmpty()) {
            if (ce.getArguments().stream().anyMatch(ProblemExpression.class::isInstance)) {
                throw new CpgErrorException("ProblemExpression found in constructor arguments");
            }
            int size = ce.getArguments().size();
            for (int i = 0; i < size; i++) {
                arguments.add(valueStack.getLast());
                valueStack.removeLast();
                nodeStack.removeLast();
            }
        }
        Collections.reverse(arguments);
        IJavaObject newObject = createNewObject(ce, arguments);
        valueStack.add(newObject);
        if (classNode == null) {        // cpg has not found it, try to restore it
            try {
                ObjectType classType = (ObjectType) ce.getType();
                classNode = classType.getRecordDeclaration();
            } catch (Exception _) {
                // give up
            }
        }
        // run constructor
        if (classNode != null && !methodAnalysisMode) {
            AbstractInterpretation classAi = new AbstractInterpretation(visitedLinesRecorder, removeDeadCode, recordingChanges);
            assert classNode != null;
            classAi.runClass(classNode, newObject, arguments, ce.getConstructor());
        }
        nodeStack.add(ne);
    }

    /**
     * Walks the iterations of a loop body that runs at least once more. The body runs in up to three phases: with
     * everything unknown to find the variables it changes, then with only those unknown; after the loop they are unknown.
     * @param loop the loop node.
     * @param bodyStart the first node of the body.
     * @param body the body statement.
     */
    private void walkLoopIterations(@NotNull Node loop, @NotNull Node bodyStart, @Nullable Node body) {
        if (recordingChanges.isRecording()) {     // higher level loop wants to know which variables change
            variables.recordChanges();
            variables.newScope();
            walkLoopIteration(loop, bodyStart, body);
            variables.removeScope();
            Set<Variable> changedVariables = variables.stopRecordingChanges();
            setChangedUnknown(changedVariables, variables.getLastChangedFields());
            return;
        }
        VariableStore originalVariables = this.variables;
        // 1: first loop run: detect variables that change in loop -> run loop with completely unknown variables + record
        // changes
        this.variables = new VariableStore(variables);
        this.object = variables.getThisObject();
        variables.setEverythingUnknown();
        variables.recordChanges();
        recordingChanges.setRecording(true);
        variables.newScope();
        List<IValue> returnStorageBefore = returnStorage;
        returnStorage = new ArrayList<>();
        walkLoopIteration(loop, bodyStart, body);
        variables.removeScope();
        recordingChanges.setRecording(false);
        Set<Variable> changedVariables = variables.stopRecordingChanges();
        Set<VariableName> changedFields = variables.getLastChangedFields();
        // 2: second loop run with only changed variables unknown
        this.variables = new VariableStore(originalVariables);
        this.object = variables.getThisObject();
        setChangedUnknown(changedVariables, changedFields);
        variables.newScope();
        returnStorage = returnStorageBefore;
        walkLoopIteration(loop, bodyStart, body);
        variables.removeScope();
        // 3: restore variables and set changed variables to unknown
        this.variables = originalVariables;
        this.object = variables.getThisObject();
        setChangedUnknown(changedVariables, changedFields);
    }

    /**
     * Walks one iteration of a loop: the body, then the update and the condition of the loop, whose side effects happen in
     * every iteration (the iterable of a for each is evaluated once).
     */
    private void walkLoopIteration(@NotNull Node loop, @NotNull Node bodyStart, @Nullable Node body) {
        IValue returned = graphWalker(bodyStart);
        if (returned != null || nodeStack.isEmpty() || loop instanceof ForEach) {
            return;
        }
        Node next = nodeStack.getLast();
        if (next != null && isInside(next, loop) && (body == null || !isInside(next, body))) {
            nodeStack.removeLast();
            graphWalker(next);      // ends at the loop node, which detects the end of the iteration
        }
    }

    /**
     * Sets the variables and fields of this that changed in a loop or try block to unknown in the current store.
     */
    private void setChangedUnknown(@NotNull Set<Variable> changedVariables, @NotNull Set<VariableName> changedFields) {
        for (Variable variable : changedVariables) {
            Variable current = variables.getVariable(variable.getName());
            if (current != null) {
                current.setToUnknown();
            }
        }
        variables.setFieldsOfThisUnknown(changedFields);
    }

    /**
     * Removes the value of a loop condition that is evaluated at the end of an iteration.
     */
    private void dropConditionValue(@Nullable Node condition) {
        if (condition != null && !valueStack.isEmpty()) {
            valueStack.removeLast();
            if (!nodeStack.isEmpty()) {
                nodeStack.removeLast();
            }
        }
    }

    /**
     * @return whether the node is the root or a node in its AST subtree.
     */
    private static boolean isInside(@NotNull Node node, @NotNull Node root) {
        Node current = node;
        while (current != null) {
            if (current == root) {
                return true;
            }
            current = current.getAstParent();
        }
        return false;
    }

    /**
     * @return whether the walk goes on after the end of the block: the block is not the body of a branch or loop that its
     * own walker runs, but a nested block, the body of a do while or of a synchronized statement.
     */
    private static boolean continuesAfterBlock(@NotNull Block block) {
        Node parent = block.getAstParent();
        if (parent instanceof DoWhile || parent instanceof Synchronized) {
            return true;
        }
        // blocks in a switch body are the cases, the switch walker runs them
        return parent instanceof Block outer && !(outer.getAstParent() instanceof Switch);
    }

    /**
     * The do while body has run once when the walk reaches the DoWhile node after the condition.
     */
    @Nullable
    private Node walkDoWhileStatement(@NotNull DoWhile doWhile) {
        List<Node> nextEOG = doWhile.getNextEOG();
        if (lastVisitedLoopOrIf.contains(doWhile)) {    // the end of an iteration
            dropConditionValue(doWhile.getCondition());
            nodeStack.add(null);
            return null;
        }
        if (nextEOG.size() == 1) {     // a constant false condition: CPG has no edge back to the body
            dropConditionValue(doWhile.getCondition());
            return nextEOG.getFirst();
        }
        if (nextEOG.size() != 2) {
            throw new CpgErrorException("Expected 2 successors of a do while after EOG normalization, found: " + nextEOG.size());
        }
        lastVisitedLoopOrIf.addLast(doWhile);
        if (valueStack.isEmpty() || !(valueStack.getLast() instanceof BooleanValue)) {
            if (!valueStack.isEmpty()) {
                valueStack.removeLast();
            }
            valueStack.add(new BooleanValue());
        }
        BooleanValue condition = (BooleanValue) valueStack.getLast();
        valueStack.removeLast();
        nodeStack.removeLast();
        if (!condition.getInformation() || condition.getValue()) {     // more iterations
            walkLoopIterations(doWhile, nextEOG.getFirst(), doWhile.getStatement());
        }
        lastVisitedLoopOrIf.removeLast();
        return nextEOG.getLast();
    }

    /**
     * Primitive type names: casts to them convert numbers and cannot throw.
     */
    private static final Set<String> PRIMITIVE_TYPES = Set.of("int", "long", "short", "byte", "char", "float", "double", "boolean");

    /**
     * Library classes whose constructors cannot throw when called without invalid arguments.
     */
    private static final Set<String> NO_THROW_CONSTRUCTIONS = Set.of("Object", "StringBuilder", "ArrayList", "LinkedList", "HashMap", "HashSet",
            "TreeMap", "TreeSet", "LinkedHashMap", "LinkedHashSet", "ArrayDeque", "Random");

    /**
     * Library methods that cannot throw on a receiver that is not null: string queries, printing, Math functions.
     */
    private static final Set<String> NO_THROW_METHODS = Set.of("length", "isEmpty", "isBlank", "equals", "equalsIgnoreCase", "contentEquals",
            "contains", "startsWith", "endsWith", "indexOf", "lastIndexOf", "toUpperCase", "toLowerCase", "trim", "strip", "hashCode", "toString",
            "concat", "compareTo", "compareToIgnoreCase", "toCharArray", "print", "println", "max", "min", "abs", "sqrt", "pow", "floor", "ceil",
            "round", "random", "signum", "hypot", "cbrt", "log", "log10", "exp", "sin", "cos", "tan", "toRadians", "toDegrees", "size");

    @NotNull
    private ExceptionTracker exceptionTracker() {
        return recordingChanges.getExceptionTracker();
    }

    /**
     * @return whether a call can throw: a call of a method that is not analyzed (no body walked), or of a library method
     * that is not known not to throw. Null receivers throw. A library call with a known result had valid arguments.
     */
    private boolean callMayThrow(@NotNull IValue receiver, @NotNull String name, @NotNull IValue result, int walkedBefore) {
        if (java.lang.Boolean.TRUE.equals(Value.nullness(receiver))) {
            return true;    // NullPointerException
        }
        if (receiver instanceof JavaObject && !(receiver instanceof de.jplag.java_cpg.ai.variables.objects.ISpecialObject)) {
            return exceptionTracker().getWalkedMethodBodies() == walkedBefore;     // analyzed if a body was walked
        }
        if (NO_THROW_METHODS.contains(name)) {
            return false;
        }
        boolean knownResult = result instanceof INumberValue number && number.getInformation()
                || result instanceof BooleanValue bool && bool.getInformation() || result instanceof IStringValue string && string.getInformation();
        return !knownResult;
    }

    /**
     * @return whether the index is in the bounds of the array.
     */
    private static boolean isInBounds(@NotNull INumberValue index, @NotNull IJavaArray array) {
        IValue length = array.accessField("length", new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.INT));
        if (!(length instanceof INumberValue)) {
            return false;
        }
        return isTrue(index.binaryOperation(">=", Value.valueFactory(0))) && isTrue(index.binaryOperation("<", length));
    }

    private static boolean isTrue(IValue value) {
        return value instanceof BooleanValue bool && bool.getInformation() && bool.getValue();
    }

    /**
     * @return whether a dimension of the new array on the value stack can be negative.
     */
    private boolean mayHaveNegativeDimension(@NotNull ArrayConstruction construction) {
        int dimensions = construction.getDimensions().size();
        for (int i = 1; i <= dimensions && i <= valueStack.size(); i++) {
            IValue dimension = valueStack.get(valueStack.size() - i);
            if (dimension instanceof INumberValue && !isTrue(dimension.binaryOperation(">=", Value.valueFactory(0)))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isThrowableName(@NotNull String name) {
        return name.endsWith("Exception") || name.endsWith("Error") || name.equals("Throwable");
    }

    /**
     * {@link #binaryOperation}, and an exception point for an integer division or remainder by a divisor that can be zero.
     */
    @NotNull
    private IValue checkedBinaryOperation(@NotNull IValue left, @NotNull String operator, @NotNull IValue right) {
        if (exceptionTracker().isTracking() && (operator.equals("/") || operator.equals("%")) && isIntegral(left) && isIntegral(right)
                && !isTrue(right.binaryOperation("!=", Value.valueFactory(0)))) {
            exceptionTracker().exceptionPoint();    // ArithmeticException
        }
        return binaryOperation(left, operator, right);
    }

    private static boolean isIntegral(@NotNull IValue value) {
        de.jplag.java_cpg.ai.variables.Type.TypeEnum type = value.getType().getTypeEnum();
        return type == de.jplag.java_cpg.ai.variables.Type.TypeEnum.INT || type == de.jplag.java_cpg.ai.variables.Type.TypeEnum.LONG
                || type == de.jplag.java_cpg.ai.variables.Type.TypeEnum.CHAR;
    }

    /**
     * Dynamic dispatch: the method that a call of the given method runs on the object of this interpretation, the most
     * specific override in its class and superclasses. CPG lists the candidates of a call in no fixed order (an interface
     * default method or its override).
     */
    @NotNull
    private Method dispatch(@NotNull Method method) {
        if (method.isStatic() || objectClass == null) {
            return method;
        }
        Record current = objectClass;
        Set<Record> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        while (current != null && seen.add(current)) {
            if (current == method.getRecordDeclaration()) {
                return method;
            }
            for (Method candidate : current.getMethods()) {
                if (!candidate.isStatic() && candidate.getName().getLocalName().equals(method.getName().getLocalName())
                        && sameParameterTypes(candidate, method)) {
                    return candidate;
                }
            }
            current = superClass(current);
        }
        return method;
    }

    private static boolean sameParameterTypes(@NotNull Method a, @NotNull Method b) {
        if (a.getParameters().size() != b.getParameters().size()) {
            return false;
        }
        for (int i = 0; i < a.getParameters().size(); i++) {
            if (!a.getParameters().get(i).getType().getName().equals(b.getParameters().get(i).getType().getName())) {
                return false;
            }
        }
        return true;
    }

    /**
     * @return the superclass of the class (not an interface), null if there is none or it is not part of the analyzed code.
     */
    @Nullable
    private static Record superClass(@NotNull Record record) {
        List<Type> superClassTypes = record.getSuperClasses();
        return record.getSuperTypeDeclarations().stream().filter(x -> superClassTypes.stream().anyMatch(t -> x.toType().equals(t))).findFirst()
                .orElse(null);
    }

    /**
     * The result of walking a try statement.
     * @param next the node after the try statement, null if no path reaches it.
     * @param returned the returned value when no path reaches the node after the try statement, null after a throw.
     */
    private record TryOutcome(@Nullable Node next, @Nullable IValue returned) {
    }

    /**
     * Walks a try statement whose Try node comes first (see {@link EogNormalizer}). The catch clauses start with the join
     * of the states at the points of the try block where an exception can be thrown ({@link ExceptionTracker}); exception
     * types are not modeled. The finally block runs on every path.
     */
    @NotNull
    private TryOutcome walkTryStatement(@NotNull Try tryStatement) {
        Node entry = tryStatement.getNextEOG().getFirst();
        Block tryBlock = tryStatement.getTryBlock();
        // the successor of the try block: the start of the finally block or the code after the try statement
        Node afterTryBlock = tryBlock == null || tryBlock.getNextEOG().size() != 1 ? null : tryBlock.getNextEOG().getFirst();
        List<CatchClause> catchClauses = tryStatement.getCatchClauses().stream().filter(clause -> clause.getNextEOG().size() == 1).toList();
        VariableStore originalVariables = variables;
        lastVisitedLoopOrIf.addLast(tryStatement);     // returns inside are collected like returns inside branches
        ExceptionTracker.TryContext context = catchClauses.isEmpty() ? null
                : exceptionTracker().enter(() -> this.variables, variables.getCurrentScopeIndex(), variables.getFrameStart());
        variables.newScope();
        boolean tryCompletes;
        try {
            tryCompletes = walkCompletes(entry);
        } finally {
            if (context != null) {
                exceptionTracker().exit(context);
            }
        }
        variables.removeScope();
        // the catch clauses start with the states where an exception can be thrown, they do not run if there is none
        VariableStore exceptionState = context == null ? null : context.getExceptionState();
        List<VariableStore> completedCatches = new ArrayList<>();
        for (CatchClause catchClause : exceptionState == null ? List.<CatchClause>of() : catchClauses) {
            this.variables = new VariableStore(exceptionState);
            this.object = variables.getThisObject();
            variables.newScope();
            de.fraunhofer.aisec.cpg.graph.declarations.Variable parameter = catchClause.getParameter();
            if (parameter != null) {
                variables.addVariable(new Variable(new VariableName(parameter.getName().toString()),
                        Value.valueFactory(de.jplag.java_cpg.ai.variables.Type.fromCpgType(parameter.getType()))));
            }
            boolean completes = walkCompletes(catchClause);
            variables.removeScope();
            if (completes) {
                completedCatches.add(variables);
            }
        }
        this.variables = originalVariables;
        this.object = variables.getThisObject();
        boolean completes = tryCompletes || !completedCatches.isEmpty();
        if (!tryCompletes && !completedCatches.isEmpty()) {
            originalVariables.assignFrom(completedCatches.removeFirst());
        }
        for (VariableStore catchVariables : completedCatches) {
            originalVariables.merge(catchVariables);
        }
        this.object = variables.getThisObject();
        lastVisitedLoopOrIf.removeLast();
        Node continuation = afterTryBlock;
        if (tryStatement.getFinallyBlock() != null && afterTryBlock != null) {
            variables.newScope();
            IValue returned = graphWalker(afterTryBlock);
            variables.removeScope();
            continuation = nodeStack.isEmpty() ? null : nodeStack.removeLast();
            if (returned != null) {     // a return in the finally block
                return new TryOutcome(null, returned);
            }
        }
        if (!completes || continuation == null) {
            return new TryOutcome(null, returnOfEndedPaths());
        }
        return new TryOutcome(continuation, null);
    }

    /**
     * Walks a block of a try statement.
     * @return whether the walk reaches the end of the block (no return or throw).
     */
    private boolean walkCompletes(@NotNull Node start) {
        IValue returned = graphWalker(start);
        Node next = nodeStack.isEmpty() ? null : nodeStack.removeLast();
        return returned == null && next != null;
    }

    /**
     * @return the value to return when all paths of a statement have ended: null if none returned (all threw).
     */
    @Nullable
    private IValue returnOfEndedPaths() {
        if (returnStorage.isEmpty()) {
            return null;
        }
        if (!lastVisitedLoopOrIf.isEmpty()) {
            return returnStorage.getLast();     // stays collected for the enclosing statement
        }
        return mergeStoredReturns(returnStorage.removeLast(), false);
    }

    /**
     * Merges the collected returns into the result and clears them.
     * @param withoutValue whether the result comes from a return without value: the one that CPG adds at the end of a
     * method, unreachable in a method that returns a value.
     */
    @NotNull
    private IValue mergeStoredReturns(@NotNull IValue result, boolean withoutValue) {
        if (withoutValue && result instanceof VoidValue && !returnStorage.isEmpty() && !(returnStorage.getFirst() instanceof VoidValue)) {
            // the implicit return that CPG adds at the end of a method, unreachable in a method that returns a value
            result = returnStorage.removeFirst();
        }
        for (IValue value : returnStorage) {
            if (result instanceof NullValue || result instanceof JavaObject javaObject && javaObject.isNull()) {
                result = Value.valueFactory(value.getType());
                result.setInitialValue();
            }
            result.merge(value);
        }
        returnStorage.clear();
        return result;
    }

    @Nullable
    private Node walkWhileStatement(@NotNull While ws) {
        Node nextNode;
        List<Node> nextEOG = ws.getNextEOG();
        assert nextEOG.size() == 2;
        // detect infinite loops when no Block inserted by cpg
        if (!lastVisitedLoopOrIf.isEmpty() && lastVisitedLoopOrIf.contains(ws)) {
            // the end of an iteration: the condition was evaluated again for its side effects
            dropConditionValue(ws.getCondition());
            nodeStack.add(null);
            return null;
        }
        lastVisitedLoopOrIf.addLast(ws);
        // evaluate condition
        if (valueStack.getLast() instanceof VoidValue) {
            valueStack.removeLast();
            valueStack.add(new BooleanValue());
        }
        assert !valueStack.isEmpty() && valueStack.getLast() instanceof BooleanValue;
        BooleanValue condition = (BooleanValue) valueStack.getLast();
        valueStack.removeLast();
        nodeStack.removeLast();
        if (!condition.getInformation() || condition.getValue()) {  // run body if the condition is true or unknown
            walkLoopIterations(ws, nextEOG.getFirst(), ws.getStatement());
        } else if (!recordingChanges.isRecording()) {
            // Dead code detected, loop never runs
            scheduleLoopRemoval(ws, ws.getCondition());
            visitedLinesRecorder.recordDetectedDeadLines(ws.getStatement());
        }
        // continue with the next node after the while loop
        lastVisitedLoopOrIf.removeLast();
        nextNode = nextEOG.getLast();
        return nextNode;
    }

    @Nullable
    private Node walkForStatement(@NotNull For ws) {
        Node nextNode;
        List<Node> nextEOG = ws.getNextEOG();
        assert nextEOG.size() == 2;
        // detect infinite loops when no Block inserted by cpg
        if (!lastVisitedLoopOrIf.isEmpty() && lastVisitedLoopOrIf.contains(ws)) {
            // the end of an iteration: the condition was evaluated again for its side effects
            dropConditionValue(ws.getCondition());
            nodeStack.add(null);
            return null;
        }
        lastVisitedLoopOrIf.addLast(ws);
        // evaluate condition
        if (valueStack.getLast() instanceof VoidValue) {
            valueStack.removeLast();
            valueStack.add(new BooleanValue());
        }
        assert !valueStack.isEmpty() && valueStack.getLast() instanceof BooleanValue;
        BooleanValue condition = (BooleanValue) valueStack.getLast();
        valueStack.removeLast();
        nodeStack.removeLast();
        if (!condition.getInformation() || condition.getValue()) {  // run body if the condition is true or unknown
            walkLoopIterations(ws, nextEOG.getFirst(), ws.getStatement());
        } else if (!recordingChanges.isRecording()) {
            // Dead code detected, loop never runs
            scheduleLoopRemoval(ws, ws.getInitializerStatement(), ws.getCondition());
            visitedLinesRecorder.recordDetectedDeadLines(ws.getStatement());
        }
        // continue with the next node after the for loop
        lastVisitedLoopOrIf.removeLast();
        nextNode = nextEOG.getLast();
        return nextNode;
    }

    @Nullable
    private Node walkForEachStatement(@NotNull ForEach fes) {
        Node nextNode;
        List<Node> nextEOG = fes.getNextEOG();
        assert nextEOG.size() == 2;
        if (!lastVisitedLoopOrIf.isEmpty() && fes == lastVisitedLoopOrIf.getLast()) {
            nodeStack.add(null);
            return null;
        }
        lastVisitedLoopOrIf.addLast(fes);
        assert !valueStack.isEmpty();
        if (valueStack.getLast() instanceof VoidValue) {
            valueStack.removeLast();
            assert fes.getIterable() != null;
            de.jplag.java_cpg.ai.variables.Type arrayType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(((HasType) fes.getIterable()).getType());
            if (arrayType.getTypeEnum() == de.jplag.java_cpg.ai.variables.Type.TypeEnum.ARRAY
                    || arrayType.getTypeEnum() == de.jplag.java_cpg.ai.variables.Type.TypeEnum.LIST) {
                valueStack.add(Value.valueFactory(arrayType));
            } else {
                valueStack.add(Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.LIST,
                        new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.UNKNOWN))));
            }
        }
        assert valueStack.getLast() instanceof IJavaArray : "Expected array value in for each, but got: " + valueStack.getLast();
        IJavaArray collection = (IJavaArray) valueStack.getLast();
        valueStack.removeLast();
        assert fes.getVariable() != null;
        String varName = fes.getVariable().getName().toString();
        // the loop variable takes every element: their join (was element 0 only)
        Variable variable1 = new Variable(new VariableName(varName), collection.elementJoin());
        variables.addVariable(variable1);
        if (collection.accessField("length",
                new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.INT)) instanceof INumberValue length
                && length.getInformation() && (length.getValue() == 0)) {
            if (!recordingChanges.isRecording()) {
                // Dead code detected, loop never runs
                scheduleLoopRemoval(fes, fes.getIterable());
                visitedLinesRecorder.recordDetectedDeadLines(fes.getStatement());
            }
        } else {
            walkLoopIterations(fes, nextEOG.getFirst(), fes.getStatement());
        }
        // continue with the next node after for each
        lastVisitedLoopOrIf.removeLast();
        nextNode = nextEOG.getLast();
        return nextNode;
    }

    /**
     * Creates the arrays of {@code new T[d0][d1]...}: every given dimension is kept, the elements of the innermost given
     * dimension get Java's default values.
     * @param dimensions the given dimensions.
     * @param level the dimension to create.
     * @param elementType the element type T.
     * @param depth the number of array levels of the type, at least the number of given dimensions.
     */
    @NotNull
    private static IJavaArray newMultiArray(@NotNull List<INumberValue> dimensions, int level,
            @Nullable de.jplag.java_cpg.ai.variables.Type elementType, int depth) {
        de.jplag.java_cpg.ai.variables.Type levelInnerType = elementType;
        for (int i = level + 1; i < depth; i++) {
            levelInnerType = new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.ARRAY, levelInnerType);
        }
        INumberValue dimension = dimensions.get(level);
        if (level == dimensions.size() - 1 || !dimension.getInformation() || dimension.getValue() < 0) {
            return Value.getNewArayValue(levelInnerType, dimension);
        }
        List<IValue> innerArrays = new ArrayList<>();
        for (int j = 0; j < dimension.getValue(); j++) {
            innerArrays.add(newMultiArray(dimensions, level + 1, elementType, depth));
        }
        if (innerArrays.isEmpty()) {
            return Value.getNewArayValue(levelInnerType, dimension);
        }
        return Value.getNewArayValue(innerArrays);
    }

    @NotNull
    private IJavaArray walkInitializerListExpression(@NotNull InitializerList ile) {
        IJavaArray list;
        if (ile.getInitializers().stream().anyMatch(ProblemExpression.class::isInstance)) { // catch cpg issues
            list = Value.getNewArayValue();
        } else {
            assert valueStack.size() >= ile.getInitializers().size();
            assert nodeStack.size() >= ile.getInitializers().size();
            List<IValue> arguments = new ArrayList<>();
            for (int i = 0; i < ile.getInitializers().size(); i++) {
                nodeStack.removeLast();
                arguments.addFirst(valueStack.getLast());   // values are popped in reverse order
                valueStack.removeLast();
            }
            list = Value.getNewArayValue(arguments);
        }
        return list;
    }

    private void walkNewArrayExpression(@NotNull ArrayConstruction nae) {
        // either dimension or initializer is present
        if (!nae.getDimensions().isEmpty()) {
            List<INumberValue> dimensions = new ArrayList<>();
            for (int i = 0; i < nae.getDimensions().size(); i++) {
                if (valueStack.getLast() instanceof VoidValue) {
                    dimensions.add((INumberValue) Value
                            .valueFactory(new de.jplag.java_cpg.ai.variables.Type(de.jplag.java_cpg.ai.variables.Type.TypeEnum.INT)));
                } else {
                    dimensions.add((INumberValue) valueStack.getLast());
                }
                valueStack.removeLast();
                nodeStack.removeLast();
            }
            Collections.reverse(dimensions);  // Dimensions are popped in reverse order
            // recover the element type and the number of array levels, e.g. int and 3 for new int[2][3][]
            de.fraunhofer.aisec.cpg.graph.types.Type arrayType = nae.getType();
            if (!(arrayType instanceof PointerType) && nae.getTypeObservers().iterator().hasNext()) {
                arrayType = ((HasType) nae.getTypeObservers().iterator().next()).getType();
            }
            de.jplag.java_cpg.ai.variables.Type elementType = null;
            int depth = dimensions.size();
            if (arrayType instanceof PointerType pointerType) {
                de.fraunhofer.aisec.cpg.graph.types.Type type = pointerType;
                depth = 0;
                while (type instanceof PointerType pt) {
                    type = pt.getElementType();
                    depth++;
                }
                elementType = de.jplag.java_cpg.ai.variables.Type.fromCpgType(type);
            }
            IJavaArray newArray = newMultiArray(dimensions, 0, elementType, Math.max(depth, dimensions.size()));
            valueStack.add(newArray);
        } else if (nae.getInitializer() != null) {
            if (nae.getPrevEOG().getFirst() instanceof InitializerList) {
                // initializer has already been processed
                assert valueStack.getLast() instanceof IJavaArray;
                assert nodeStack.getLast() instanceof InitializerList;
            } else {
                throw new IllegalStateException("Unexpected value: " + nae);
            }
        } else {
            throw new IllegalStateException("Unexpected value: " + nae);
        }
    }

    @NotNull
    @TestOnly
    protected VariableStore getVariables() {
        return variables;
    }

    private @NotNull Function restoreFunctionDeclaration(Record recordDeclaration, Function original, List<Function> candidates) {
        try {
            assert recordDeclaration != null;
            // match on name and arguments
            for (Function candidate : candidates) {
                if (candidate.getName().getLocalName().equals(original.getName().getLocalName())
                        && candidate.getParameters().size() == original.getParameters().size()) {
                    boolean parametersMatch = true;
                    for (int i = 0; i < original.getParameters().size(); i++) {
                        Type candidateType = candidate.getParameters().get(i).getType();
                        Type methodType = original.getParameters().get(i).getType();
                        // some of them can be wrong, but this is necessary
                        boolean typesMatch = candidateType.equals(methodType)
                                || (candidateType instanceof ParameterizedType && methodType instanceof ObjectType)
                                || (candidateType instanceof ObjectType && methodType instanceof ObjectType
                                        && methodType.getTypeOrigin() == Type.Origin.UNRESOLVED)
                                || (candidateType instanceof ObjectType && methodType instanceof ObjectType
                                        && methodType.getName().getLocalName().equals("E"))
                                || (candidateType.getTypeName().contains("List") && methodType.getTypeName().contains("List"))
                                || (candidateType instanceof IntegerType && methodType instanceof IntegerType)
                                || (candidateType instanceof FloatingPointType && methodType instanceof FloatingPointType)
                                || (candidateType instanceof FloatingPointType && methodType instanceof IntegerType);
                        if (!typesMatch) {
                            parametersMatch = false;
                            break;
                        }
                    }
                    if (parametersMatch && candidate.getBody() != null) {
                        visitedLinesRecorder.recordFirstLineVisited(candidate);
                        return candidate;
                    }
                }
            }
        } catch (Exception _) {
            // cannot restore method body -> give up
        }
        return original;
    }

    /**
     * Runs a method in this abstract interpretation engine context with the given name and parameters.
     * @param name the name of the method to run.
     * @param paramVars the parameters to pass to the method.
     * @param method the cpg method declaration to this method.
     * @param expectedType the expected return type of the method; used for type checking and to determine the return type
     * of this method.
     * @return null if the method is not known.
     */
    public IValue runMethod(@NotNull String name, List<IValue> paramVars, @Nullable Method method,
            @NotNull de.jplag.java_cpg.ai.variables.Type expectedType) {
        if (method == null) {
            return Value.valueFactory(expectedType);
        }
        method = dispatch(method);
        if (method.getBody() == null) {     // cpg has lost the method body -> try to restore
            assert method.getRecordDeclaration() != null;
            method = (Method) restoreFunctionDeclaration(method.getRecordDeclaration(), method,
                    new ArrayList<>(method.getRecordDeclaration().getMethods()));
        }
        EogNormalizer.normalize(method);
        if (lastVisitedMethod.contains(method)) {
            // recursive call detected
            // ToDo: just set all changed variables to unknown like in loops
            this.variables.setEverythingUnknown();
            return Value.valueFactory(expectedType);
        }
        lastVisitedMethod.add(method);
        try {
            visitedLinesRecorder.recordFirstLineVisited(method);
            for (Function subMethod : method.getOverriddenBy()) {
                visitedLinesRecorder.recordFirstLineVisited(subMethod);
            }
            boolean removeDeadCodeBackup = this.removeDeadCode;
            int numberOfCalls = method.getUsages().size();
            if (numberOfCalls > 1) {
                // method is called multiple times
                removeDeadCode = false;
                // ToDo: collect dead code in this methods and only remove if dead in all calls
            }
            ArrayList<Node> oldNodeStack = this.nodeStack;      // Save stack
            ArrayList<IValue> oldValueStack = this.valueStack;
            List<Node> oldLastVisitedLoopOrIf = this.lastVisitedLoopOrIf;
            int oldIfElseCounter = this.ifElseCounter;
            List<IValue> oldReturnStorage = this.returnStorage;
            this.returnStorage = new ArrayList<>();
            this.ifElseCounter = 0;
            this.nodeStack = new ArrayList<>();
            this.valueStack = new ArrayList<>();
            this.lastVisitedLoopOrIf = new ArrayList<>();
            visitedLinesRecorder.recordFirstLineVisited(method);
            visitedLinesRecorder.recordMethodEntered(method);
            int previousFrame = variables.enterFrame();     // the callee must not see the caller's local variables
            bindParameters(method.getParameters(), paramVars == null ? List.of() : paramVars);
            IValue result;
            assert method.getNextEOG().size() <= 1;
            if (method.getNextEOG().size() == 1) {
                exceptionTracker().methodBodyWalked();
                if (continueOnError) {
                    try {
                        result = graphWalker(method.getNextEOG().getFirst());
                    } catch (Exception _) {
                        exceptionTracker().exceptionPoint();
                        variables.setEverythingUnknown();
                        result = Value.valueFactory(expectedType);
                    }
                } else {
                    result = graphWalker(method.getNextEOG().getFirst());
                }
            } else {
                result = Value.valueFactory(expectedType);
            }
            variables.exitFrame(previousFrame);
            this.removeDeadCode = removeDeadCodeBackup;
            this.nodeStack = oldNodeStack;      // restore stack
            this.valueStack = oldValueStack;
            this.lastVisitedLoopOrIf = oldLastVisitedLoopOrIf;
            ifElseCounter = oldIfElseCounter;
            this.returnStorage = oldReturnStorage;
            return result;
        } finally {
            // also on exceptions: otherwise later analyses see a recursive call
            lastVisitedMethod.removeLast();
        }
    }

    protected void setMethodAnalysisMode() {
        this.methodAnalysisMode = true;
    }

    /**
     * @return true if this abstract interpretation engine is currently only analyzing a method without running any other
     * methods or constructors, false otherwise.
     */
    public boolean isMethodAnalysisMode() {
        return this.methodAnalysisMode;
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
