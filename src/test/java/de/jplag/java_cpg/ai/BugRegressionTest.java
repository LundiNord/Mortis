package de.jplag.java_cpg.ai;

import static de.jplag.java_cpg.ai.DeadCodeDetectionTest.getMainObject;
import static de.jplag.java_cpg.ai.DeadCodeDetectionTest.interpretFromResource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import de.jplag.java_cpg.ParsingException;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.numbers.ILongNumber;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Regression tests for bugs listed in ToDo.md. Each test runs a small program from {@code java/ai/bugs/<name>} and
 * checks the computed values and that no live code is reported as dead.
 */
class BugRegressionTest {

    @BeforeEach
    void resetDomains() {
        Value.setUsedIntAiType(IntAiType.DEFAULT);
        Value.setUsedFloatAiType(FloatAiType.DEFAULT);
        Value.setUsedStringAiType(StringAiType.DEFAULT);
        Value.setUsedCharAiType(CharAiType.DEFAULT);
        Value.setUsedArrayAiType(ArrayAiType.DEFAULT);
    }

    private static AbstractInterpretation run(String name) throws ParsingException, InterruptedException {
        return interpretFromResource("java/ai/bugs/" + name);
    }

    private static double intField(@NotNull AbstractInterpretation interpretation, String field) {
        INumberValue value = (INumberValue) getMainObject(interpretation).accessField(field, new Type(Type.TypeEnum.INT));
        assertTrue(value.getInformation(), field + " should be known");
        return value.getValue();
    }

    private static double numberField(@NotNull AbstractInterpretation interpretation, String field) {
        INumberValue value = (INumberValue) getMainObject(interpretation).accessField(field, new Type(Type.TypeEnum.UNKNOWN));
        assertTrue(value.getInformation(), field + " should be known");
        return value.getValue();
    }

    private static long longField(@NotNull AbstractInterpretation interpretation, String field) {
        ILongNumber value = (ILongNumber) getMainObject(interpretation).accessField(field, new Type(Type.TypeEnum.LONG));
        assertTrue(value.getInformation(), field + " should be known");
        return value.getLongValue();
    }

    private static boolean isUnknownNumber(@NotNull AbstractInterpretation interpretation, String field) {
        IValue value = getMainObject(interpretation).accessField(field, new Type(Type.TypeEnum.UNKNOWN));
        return !(value instanceof INumberValue number) || !number.getInformation();
    }

    private static String stringField(@NotNull AbstractInterpretation interpretation, String field) {
        IStringValue value = (IStringValue) getMainObject(interpretation).accessField(field, new Type(Type.TypeEnum.STRING));
        assertTrue(value.getInformation(), field + " should be known");
        return value.getValue();
    }

    private static boolean booleanField(@NotNull AbstractInterpretation interpretation, String field) {
        BooleanValue value = (BooleanValue) getMainObject(interpretation).accessField(field, new Type(Type.TypeEnum.BOOLEAN));
        assertTrue(value.getInformation(), field + " should be known");
        return value.getValue();
    }

    private static VisitedLinesRecorder recorder(@NotNull AbstractInterpretation interpretation) {
        try {
            java.lang.reflect.Field field = AbstractInterpretation.class.getDeclaredField("visitedLinesRecorder");
            field.setAccessible(true);
            return (VisitedLinesRecorder) field.get(interpretation);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }

    private static Map<URI, Set<Integer>> deadLines(@NotNull AbstractInterpretation interpretation) {
        return recorder(interpretation).getDetectedDeadLines();
    }

    private static void assertDeadLines(@NotNull AbstractInterpretation interpretation, Set<Integer> expected) {
        Set<Integer> actual = new java.util.TreeSet<>();
        deadLines(interpretation).values().forEach(actual::addAll);
        assertEquals(new java.util.TreeSet<>(expected), actual);
    }

    private static void assertNoDeadCode(@NotNull AbstractInterpretation interpretation) {
        assertTrue(deadLines(interpretation).values().stream().allMatch(Set::isEmpty), "no dead code expected, got " + deadLines(interpretation));
    }

    /** Compound assignments other than += / -= used to be treated as plain assignments. */
    @Test
    void testCompoundAssignment() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("compoundAssign");
        assertEquals(6, intField(interpretation, "result"));
        assertEquals(5, intField(interpretation, "result2"));
        assertEquals(2, intField(interpretation, "result3"));
        assertEquals(8, intField(interpretation, "result4"));
        assertEquals(6, intField(interpretation, "result5"));
        assertEquals(6, intField(interpretation, "result6"));
        assertNoDeadCode(interpretation);
    }

    /** ++, -- and unary minus used to mutate the operand value in place, leaking into aliased variables. */
    @Test
    void testUnaryOperatorsDoNotMutateOperand() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("unaryNoAlias");
        assertEquals(5, intField(interpretation, "result"));
        assertEquals(-5, intField(interpretation, "result2"));
        assertEquals(0, intField(interpretation, "result3"));
        assertEquals(1, intField(interpretation, "result4"));
        assertEquals(7, intField(interpretation, "result5"));
        assertEquals(9, intField(interpretation, "result6"));
        assertNoDeadCode(interpretation);
    }

    /** Array elements used to be shared value objects, so changing one element changed another. */
    @Test
    void testArrayElementsNotAliased() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("arrayElementAlias");
        assertEquals(2, intField(interpretation, "result"));
        assertEquals(1, intField(interpretation, "result2"));
        assertNoDeadCode(interpretation);
    }

    /** Array initializer lists used to be stored in reverse order. */
    @Test
    void testInitializerListOrder() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("initializerOrder");
        assertEquals(1, intField(interpretation, "result"));
        assertEquals(2, intField(interpretation, "result2"));
        assertEquals(3, intField(interpretation, "result3"));
    }

    /** int/double promotion, widening, casts, overflow and long literals. */
    @Test
    void testNumericPromotion() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("numericPromotion");
        assertEquals(3.5, numberField(interpretation, "result"));
        assertEquals(3.5, numberField(interpretation, "result2"));
        assertEquals(3, numberField(interpretation, "result3"));
        assertEquals(Integer.MIN_VALUE, numberField(interpretation, "result4"), "int overflow wraps around");
        assertEquals(Math.sqrt(2), numberField(interpretation, "result5"), 1e-9);
        assertEquals(5, numberField(interpretation, "result6"));
        assertTrue(isUnknownNumber(interpretation, "result7"));
        assertEquals(3, numberField(interpretation, "result8"));
        assertNoDeadCode(interpretation);
    }

    /** Bitwise operators on ints and ^ on booleans used to throw. */
    @Test
    void testBitwiseOperators() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("bitwise");
        assertEquals(2, numberField(interpretation, "result"));
        assertEquals(7, numberField(interpretation, "result2"));
        assertEquals(15, numberField(interpretation, "result3"));
        assertEquals(-7, numberField(interpretation, "result4"));
        assertEquals(3, numberField(interpretation, "result5"));
        assertEquals(false, booleanField(interpretation, "result6"));
        assertNoDeadCode(interpretation);
    }

    /** char arithmetic is int arithmetic; chars compare with ints; ++ on chars. */
    @Test
    void testCharArithmetic() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("charArithmetic");
        assertEquals(-16, numberField(interpretation, "result"));
        assertEquals(5, numberField(interpretation, "result2"));
        assertEquals(195, numberField(interpretation, "result3"));
        assertEquals('b', numberField(interpretation, "result4"));
        assertNoDeadCode(interpretation);
    }

    /** String conversion of numbers, chars and booleans and the operand order of concatenation. */
    @Test
    void testStringConcatenation() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("stringConcat");
        assertEquals("x5", stringField(interpretation, "result"));
        assertEquals("5x", stringField(interpretation, "result2"));
        assertEquals("ab", stringField(interpretation, "result3"));
        assertEquals("truex", stringField(interpretation, "result4"));
        assertEquals("5", stringField(interpretation, "result5"));
        assertEquals("v1.5", stringField(interpretation, "result6"));
        assertNoDeadCode(interpretation);
    }

    /** Math functions on doubles and -- on doubles used to throw. */
    @Test
    void testMathFunctions() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("mathFunctions");
        assertEquals(3, numberField(interpretation, "result"));
        assertEquals(2.5, numberField(interpretation, "result2"));
        assertEquals(0.0, numberField(interpretation, "result3"));
        assertEquals(1.0, numberField(interpretation, "result4"));
        assertEquals(1.5, numberField(interpretation, "result5"));
    }

    /** Assigning the result of && / || used to corrupt the node stack (IndexOutOfBoundsException). */
    @Test
    void testShortCircuitAssignment() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("shortCircuitAssign");
        assertTrue(booleanField(interpretation, "result"));
        assertTrue(booleanField(interpretation, "result2"));
        assertEquals(1, numberField(interpretation, "result3"));
    }

    /** Calls of variadic methods used to throw IndexOutOfBoundsException. */
    @Test
    void testVarargs() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("varargs");
        assertEquals(3, numberField(interpretation, "result"));
        assertEquals(7, numberField(interpretation, "result2"));
        assertEquals(0, numberField(interpretation, "result3"));
    }

    /** The parameters of a super(...) call used to overwrite the parameters of the calling constructor. */
    @Test
    void testSuperCallDoesNotOverwriteParameters() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("superArgs");
        assertEquals(5, numberField(interpretation, "result"));
    }

    /** long is tracked as its own 64-bit type; int arithmetic wraps at 32 bit. */
    @ParameterizedTest
    @EnumSource(IntAiType.class)
    void testLongValues(IntAiType intAiType) throws ParsingException, InterruptedException {
        Value.setUsedIntAiType(intAiType);
        AbstractInterpretation interpretation = run("longValues");
        assertEquals(6000000000L, longField(interpretation, "result"));
        assertEquals(2147483648L, longField(interpretation, "result2"));
        assertEquals((int) 3000000000L, numberField(interpretation, "result3"));
        assertEquals(Long.MIN_VALUE, longField(interpretation, "result4"));
        assertEquals(5000000000L, longField(interpretation, "result5"));
        assertEquals(Integer.MIN_VALUE, longField(interpretation, "result6"));
        assertEquals(2147483648L, longField(interpretation, "result7"));
        assertEquals("v3000000000", stringField(interpretation, "result8"));
        assertEquals(3L, longField(interpretation, "result9"));
        assertEquals(-32768, numberField(interpretation, "result10"));
        assertEquals(-128, numberField(interpretation, "result11"));
        assertNoDeadCode(interpretation);
    }

    /** An if/else nested in a then-branch used to lose the merge with the skipped branch at the outer join. */
    @Test
    void testNestedIfMerge() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("nestedIfMerge");
        assertTrue(isUnknownNumber(interpretation, "result"));
        assertTrue(isUnknownNumber(interpretation, "result2"));
        assertNoDeadCode(interpretation);
    }

    /** Strings and arrays used to keep the value of one branch at joins; aliases used to be split by copies. */
    @Test
    void testJoinOfStringsAndArrays() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("joinStringsArrays");
        IValue joined = getMainObject(interpretation).accessField("result", new Type(Type.TypeEnum.STRING));
        assertTrue(!((IStringValue) joined).getInformation(), "string must be unknown after the join");
        assertTrue(isUnknownNumber(interpretation, "result2"));
        assertEquals(8, numberField(interpretation, "result3"));
        assertEquals(1, numberField(interpretation, "result4"));
        assertNoDeadCode(interpretation);
    }

    /** A called method used to see (and write) the local variables of its caller instead of the fields. */
    @Test
    void testLexicalScoping() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("lexicalScoping");
        assertEquals(5, numberField(interpretation, "result"));
        assertEquals(1, numberField(interpretation, "result2"));
        assertEquals(0, numberField(interpretation, "result3"));
        assertEquals(6, numberField(interpretation, "x"));
        assertNoDeadCode(interpretation);
    }

    /** Returns of earlier ifs used to make later ifs end the method; returning branches used to be merged into the join. */
    @Test
    void testReturnInBranches() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("returnInBranches");
        assertTrue(isUnknownNumber(interpretation, "result"));
        // only the fall-through path reaches the assignment: a = length + 1 + 2 with length <= 0 -> unknown int but reached
        assertTrue(getMainObject(interpretation).accessField("result2", new Type(Type.TypeEnum.INT)) instanceof INumberValue);
        assertEquals(-1, numberField(interpretation, "result3"));
        assertTrue(isUnknownNumber(interpretation, "result4"));
        // g is only called with -1: the body of its if (but not the evaluated condition) is dead
        assertDeadLines(interpretation, Set.of(24, 25));
        // each dead line and region is counted once (the if without else used to be counted twice)
        assertEquals(2, recorder(interpretation).getDeadLinesCount());
        assertEquals(1, recorder(interpretation).getDeadCodeCount());
    }

    /** A branch that is dead in one call but live in another call of the same method used to be reported dead. */
    @Test
    void testMultipleCallSites() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("multipleCallSites");
        assertEquals(30, numberField(interpretation, "result"));
        assertNoDeadCode(interpretation);
    }

    /** The else branch of an always-true condition used to be recorded as visited instead of dead. */
    @Test
    void testAlwaysTrueConditionReportsElse() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("alwaysTrueElse");
        assertEquals(1, numberField(interpretation, "result"));
        // line 8 "} else {" also closes the executed then-block
        assertDeadLines(interpretation, Set.of(9, 10));
    }

    /**
     * String.equals was a regex match, char arguments of indexOf/replace crashed, contentEquals was misspelled and repeat
     * with an unknown count crashed.
     */
    @Test
    void testStringMethods() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("stringMethods");
        assertEquals(false, booleanField(interpretation, "result"));
        assertEquals(true, booleanField(interpretation, "result2"));
        assertEquals(1, numberField(interpretation, "result3"));
        assertEquals("xbc", stringField(interpretation, "result4"));
        assertEquals("42", stringField(interpretation, "result5"));
        assertEquals(2, numberField(interpretation, "result6"));
        assertEquals(true, booleanField(interpretation, "result7"));
        assertFalse(((IStringValue) getMainObject(interpretation).accessField("result8", new Type(Type.TypeEnum.STRING))).getInformation());
        assertEquals("abcd", stringField(interpretation, "result9"));
        assertEquals(12, numberField(interpretation, "result10"));
        assertEquals(false, booleanField(interpretation, "result11"));
    }

    /** Methods of library classes that are not modelled used to throw and abort the analysis instead of being unknown. */
    @Test
    void testLibraryMethods() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("libraryMethods");
        assertEquals(true, booleanField(interpretation, "result"));
        assertEquals(true, booleanField(interpretation, "result2"));
        assertEquals(7, numberField(interpretation, "result3"));
        assertEquals(-1, numberField(interpretation, "result4"));
        assertEquals("42", stringField(interpretation, "result5"));
        assertEquals(255, numberField(interpretation, "result7"));
        assertEquals(-1, numberField(interpretation, "result8"));
        assertEquals(2.5, numberField(interpretation, "result9"));
        assertEquals(2, numberField(interpretation, "result10"));
    }

    /**
     * Collections compared elements by identity, used stack order for queues, returned the argument of toArray, changed the
     * list in stream operations and ignored unknown changing methods such as removeIf.
     */
    @Test
    void testCollections() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("collections");
        assertTrue(isUnknownNumber(interpretation, "result"));
        assertEquals(true, booleanField(interpretation, "result2"));
        assertEquals(1, numberField(interpretation, "result3"));
        assertEquals(1, numberField(interpretation, "result4"));
        assertEquals(2, numberField(interpretation, "result5"));
        assertEquals(3, numberField(interpretation, "result6"));
        assertEquals(false, booleanField(interpretation, "result7"));
        assertEquals(2, numberField(interpretation, "result8"));
        assertFalse(((BooleanValue) getMainObject(interpretation).accessField("result9", new Type(Type.TypeEnum.BOOLEAN))).getInformation());
        assertEquals(1, numberField(interpretation, "result10"));
    }

    /** The length-only array domain ignored push/offer/addFirst, add(index, e), clear and removeIf. */
    @Test
    void testCollectionLengths() throws ParsingException, InterruptedException {
        Value.setUsedArrayAiType(ArrayAiType.LENGTH);
        AbstractInterpretation interpretation = run("collectionLengths");
        assertEquals(3, numberField(interpretation, "result"));
        assertEquals(2, numberField(interpretation, "result2"));
        assertEquals(0, numberField(interpretation, "result3"));
        assertEquals(2, numberField(interpretation, "result4"));
        assertTrue(isUnknownNumber(interpretation, "result5"));
    }

    /**
     * The interval and set domains inverted >=, saturated on overflow, truncated doubles to int, crashed with longs and did
     * not support %, string concatenation or bitwise operators; == of sets of different sizes was false.
     */
    @ParameterizedTest
    @EnumSource(value = IntAiType.class, names = {"INTERVALS", "SET"})
    void testNumericDomains(IntAiType intAiType) throws ParsingException, InterruptedException {
        Value.setUsedIntAiType(intAiType);
        AbstractInterpretation interpretation = run("numericDomains");
        assertEquals(false, booleanField(interpretation, "result"));
        assertEquals(true, booleanField(interpretation, "result2"));
        assertEquals(true, booleanField(interpretation, "result3"));
        assertFalse(((IStringValue) getMainObject(interpretation).accessField("result4", new Type(Type.TypeEnum.STRING))).getInformation());
        assertEquals(2.5, numberField(interpretation, "result5"));
        assertEquals(10000000002L, longField(interpretation, "result6"));
        assertEquals(Integer.MIN_VALUE, numberField(interpretation, "result7"));
        assertFalse(((BooleanValue) getMainObject(interpretation).accessField("result8", new Type(Type.TypeEnum.BOOLEAN))).getInformation());
        assertEquals(false, booleanField(interpretation, "result9"));
        assertEquals(2, numberField(interpretation, "result10"));
        if (intAiType == IntAiType.SET) {
            // {0, 5} == {1, 3}: no overlap; intervals [0, 5] and [1, 3] overlap
            assertEquals(false, booleanField(interpretation, "result11"));
            assertEquals(true, booleanField(interpretation, "result12"));
        }
    }

    /** Constants of library classes were unknown and calls of Character methods crashed. */
    @Test
    void testLibraryConstants() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("libraryConstants");
        assertEquals(Integer.MAX_VALUE, numberField(interpretation, "result"));
        assertEquals(Long.MIN_VALUE, longField(interpretation, "result2"));
        assertEquals(Math.PI, numberField(interpretation, "result3"));
        assertEquals(true, booleanField(interpretation, "result4"));
        assertEquals(false, booleanField(interpretation, "result5"));
        assertEquals('A', (char) numberField(interpretation, "result6"));
        assertEquals(12345678901L, longField(interpretation, "result7"));
        assertEquals(Double.POSITIVE_INFINITY, numberField(interpretation, "result8"));
        assertEquals(10, numberField(interpretation, "result9"));
    }

    /**
     * Dead code was removed while the analysis was still running: code dead in one call was removed before another call
     * executed it. Removing an if statement also removed side effects of its condition.
     */
    @Test
    void testDeadCodeRemoval() throws ParsingException, InterruptedException {
        java.io.File directory = new java.io.File(
                java.util.Objects.requireNonNull(getClass().getClassLoader().getResource("java/ai/bugs/removal")).getFile());
        de.fraunhofer.aisec.cpg.TranslationResult result = DeadCodeDetectionTest.translate(Set.of(directory));
        de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit translationUnit = result.getComponents().getFirst().getTranslationUnits()
                .getFirst();
        AbstractInterpretation interpretation = new AbstractInterpretation(new VisitedLinesRecorder(), true);
        interpretation.runMain(translationUnit);
        assertEquals(30, numberField(interpretation, "result"));
        assertEquals(1, numberField(interpretation, "result2"));

        java.util.List<de.fraunhofer.aisec.cpg.graph.AstNode> nodes = de.fraunhofer.aisec.cpg.helpers.SubgraphWalker.INSTANCE
                .flattenAST(translationUnit, _ -> Boolean.FALSE);
        java.util.List<de.fraunhofer.aisec.cpg.graph.expressions.IfElse> ifs = nodes.stream()
                .filter(de.fraunhofer.aisec.cpg.graph.expressions.IfElse.class::isInstance)
                .map(de.fraunhofer.aisec.cpg.graph.expressions.IfElse.class::cast).toList();
        // g: the then branch runs in g(1) and must stay
        assertTrue(ifs.stream().anyMatch(ifElse -> ifElse.getLocation().getRegion().startLine == 6 && ifElse.getThenStatement() != null));
        // i++ > 5: the condition has a side effect, only the then branch is removed (an empty block keeps the if valid)
        assertTrue(ifs.stream().anyMatch(ifElse -> ifElse.getLocation().getRegion().startLine == 16
                && ifElse.getThenStatement() instanceof de.fraunhofer.aisec.cpg.graph.expressions.Block block && block.getStatements().isEmpty()));
        // j > 5: removed completely, like the loop that never runs
        assertTrue(ifs.stream().noneMatch(ifElse -> ifElse.getLocation().getRegion().startLine == 20));
        assertTrue(nodes.stream().noneMatch(de.fraunhofer.aisec.cpg.graph.expressions.While.class::isInstance));

        // the EOG was not updated: edges led into removed code and the code after it was cut off
        java.util.Set<de.fraunhofer.aisec.cpg.graph.Node> remaining = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        remaining.addAll(nodes);
        for (de.fraunhofer.aisec.cpg.graph.Node node : nodes) {
            assertTrue(remaining.containsAll(node.getNextEOG()), () -> "EOG edge into removed code from " + node);
            assertTrue(remaining.containsAll(node.getPrevEOG()), () -> "EOG edge from removed code into " + node);
        }
        de.fraunhofer.aisec.cpg.graph.Node main = nodes.stream()
                .filter(n -> n instanceof de.fraunhofer.aisec.cpg.graph.declarations.Method m && m.getName().getLocalName().equals("main"))
                .findFirst().orElseThrow();
        java.util.Set<de.fraunhofer.aisec.cpg.graph.Node> reachable = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        java.util.ArrayDeque<de.fraunhofer.aisec.cpg.graph.Node> work = new java.util.ArrayDeque<>(java.util.List.of(main));
        while (!work.isEmpty()) {
            de.fraunhofer.aisec.cpg.graph.Node node = work.removeFirst();
            if (reachable.add(node)) {
                work.addAll(node.getNextEOG());
            }
        }
        assertTrue(reachable.stream().anyMatch(n -> n instanceof de.fraunhofer.aisec.cpg.graph.expressions.Assign && n.getLocation() != null
                && n.getLocation().getRegion().startLine == 26), "the end of main is no longer reachable in the EOG");

        // the changed graph can be analysed again
        AbstractInterpretation again = new AbstractInterpretation(new VisitedLinesRecorder(), false);
        again.runMain(translationUnit);
        assertEquals(1, numberField(again, "result2"));
    }

    /**
     * The code that is dead for the main method of one file was removed before the main methods of the other files were
     * analyzed.
     */
    @Test
    void testMainsInSeveralFiles() throws ParsingException, InterruptedException {
        java.io.File directory = new java.io.File(
                java.util.Objects.requireNonNull(getClass().getClassLoader().getResource("java/ai/bugs/mainsInSeveralFiles")).getFile());
        java.util.List<de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit> files = DeadCodeDetectionTest.translate(Set.of(directory))
                .getComponents().getFirst().getTranslationUnits();
        AbstractInterpretation interpretation = new AbstractInterpretation(new VisitedLinesRecorder(), true);
        assertTrue(interpretation.runMains(files));
        java.util.List<String> texts = files.stream()
                .flatMap(file -> de.fraunhofer.aisec.cpg.helpers.SubgraphWalker.INSTANCE.flattenAST(file, _ -> Boolean.FALSE).stream())
                .filter(de.fraunhofer.aisec.cpg.graph.expressions.Literal.class::isInstance)
                .map(node -> ((de.fraunhofer.aisec.cpg.graph.expressions.Literal<?>) node).getValue()).filter(String.class::isInstance)
                .map(String.class::cast).sorted().toList();
        assertEquals(java.util.List.of("first", "second"), texts);
    }

    /** A case label was compared with itself, so every case of a switch ran; the switch replaced the caller's store. */
    @Test
    void testSwitchCases() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("switchCases");
        assertEquals(502, numberField(interpretation, "result"));
        assertTrue(isUnknownNumber(interpretation, "result2"));
        assertEquals(0, numberField(interpretation, "result3"));
        assertEquals("B", stringField(interpretation, "result4"));
        // case 100 and default of the first switch, case 1 and 2 of the third, case "a" and default of the last
        assertDeadLines(interpretation, Set.of(11, 12, 13, 17, 18, 19, 36, 37, 38, 39, 40, 41, 47, 48, 49, 53, 54, 55));
    }

    /**
     * The char set domain said false for == of multi-element sets, computed char + char as char, did not support
     * comparisons or ++ and shared sets between copies.
     */
    @Test
    void testCharSets() throws ParsingException, InterruptedException {
        Value.setUsedCharAiType(CharAiType.SET);
        AbstractInterpretation interpretation = run("charSets");
        assertEquals(false, booleanField(interpretation, "result"));
        assertFalse(((BooleanValue) getMainObject(interpretation).accessField("result2", new Type(Type.TypeEnum.BOOLEAN))).getInformation());
        assertEquals(195, numberField(interpretation, "result3"));
        assertEquals(true, booleanField(interpretation, "result4"));
        assertEquals('z', (char) numberField(interpretation, "result5"));
        assertEquals(false, booleanField(interpretation, "result6"));
        assertEquals("k", stringField(interpretation, "result7"));
    }

    /**
     * The char inclusion string domain kept stale exact values, lost exact values in concatenation and toUpperCase/charAt,
     * never reported exact values, and returned VoidValue for == and for + with booleans. The regex domain dropped merge
     * results, shared mutable items between values and compared positions after optional chars.
     */
    @ParameterizedTest
    @EnumSource(StringAiType.class)
    void testStringDomains(StringAiType stringAiType) throws ParsingException, InterruptedException {
        Value.setUsedStringAiType(stringAiType);
        AbstractInterpretation interpretation = run("stringDomains");
        assertEquals(3, numberField(interpretation, "result"));
        assertEquals(false, booleanField(interpretation, "result2"));
        assertEquals("abc1", stringField(interpretation, "result3"));
        assertEquals('B', (char) numberField(interpretation, "result5"));
        assertEquals("abctrue", stringField(interpretation, "result6"));
        if (stringAiType != StringAiType.DEFAULT) {     // the default domain knows nothing about a merged string
            assertEquals(false, booleanField(interpretation, "result4"));
            assertEquals(false, booleanField(interpretation, "result7"));
        }
    }

    /** Regex string domain: merges, positions after optional chars, indexOf and parsing. */
    @Test
    void testRegexStrings() throws ParsingException, InterruptedException {
        Value.setUsedStringAiType(StringAiType.REGEX);
        AbstractInterpretation interpretation = run("regexStrings");
        assertEquals("b", stringField(interpretation, "result"));
        assertTrue(isUnknownBoolean(interpretation, "result2"));
        assertTrue(isUnknownBoolean(interpretation, "result3"));
        assertEquals(2, numberField(interpretation, "result4"));
        assertEquals(false, booleanField(interpretation, "result5"));
        assertEquals(false, booleanField(interpretation, "result6"));
        assertEquals("x1y", stringField(interpretation, "result7"));
        assertEquals(42, numberField(interpretation, "result8"));
    }

    private static boolean isUnknownBoolean(AbstractInterpretation interpretation, String field) {
        return !((BooleanValue) getMainObject(interpretation).accessField(field, new Type(Type.TypeEnum.BOOLEAN))).getInformation();
    }

    /** The variable of a for-each loop was bound to element 0 only: code for later elements was reported dead. */
    @Test
    void testForEachElements() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("forEachElements");
        assertTrue(isUnknownNumber(interpretation, "result"));
        assertTrue(isUnknownNumber(interpretation, "result4"));
        assertDeadLines(interpretation, Set.of());
    }

    /**
     * New arrays had unknown elements instead of Java's defaults and lost dimensions beyond the second;
     * {@code null == null} was unknown; calls on null crashed the analysis.
     */
    @Test
    void testArraysAndNull() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("arraysAndNull");
        assertEquals(0, numberField(interpretation, "result"));
        assertEquals(2, numberField(interpretation, "result2"));
        assertEquals(3, numberField(interpretation, "result3"));
        assertEquals(4, numberField(interpretation, "result4"));
        assertEquals(false, booleanField(interpretation, "result5"));
        assertEquals(2, numberField(interpretation, "result6"));
        assertEquals(true, booleanField(interpretation, "result7"));
        assertTrue(isUnknownNumber(interpretation, "result8"));
        assertFalse(recorder(interpretation).getDetectedDeadLines().values().stream().anyMatch(lines -> lines.contains(28)));
    }

    /** The graph walker recursed once per node: a long method overflowed the stack. */
    @Test
    void testLongMethod(@org.junit.jupiter.api.io.TempDir java.nio.file.Path directory) throws Exception {
        StringBuilder source = new StringBuilder("public class Main {\n    static int result;\n    public static void main(String[] args) {\n");
        source.append("        int x = 0;\n");
        source.append("        x = x + 1;\n".repeat(3000));
        source.append("        result = x;\n    }\n}\n");
        java.nio.file.Files.writeString(directory.resolve("Main.java"), source);
        de.fraunhofer.aisec.cpg.TranslationResult result = DeadCodeDetectionTest.translate(Set.of(directory.toFile()));
        AbstractInterpretation interpretation = new AbstractInterpretation(new VisitedLinesRecorder(), false);
        interpretation.runMain(result.getComponents().getFirst().getTranslationUnits().getFirst());
        assertEquals(3000, numberField(interpretation, "result"));
    }

    /**
     * Every element of a huge array was an object of its own, copied at every branch; above a limit only the length is
     * tracked.
     */
    @Test
    void testHugeArray() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("hugeArray");
        assertEquals(1_000_001, numberField(interpretation, "result"));
        assertEquals(0, numberField(interpretation, "result3"));
        assertTrue(isUnknownBoolean(interpretation, "result4"));
        assertTrue(isUnknownNumber(interpretation, "result2"));
        assertDeadLines(interpretation, Set.of(15, 16));
    }

    /**
     * Reading the this object for bookkeeping and joining the branches of an if recorded every variable as changed: after a
     * loop containing an if, all fields and variables were unknown.
     */
    @Test
    void testLoopPrecision() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("loopPrecision");
        assertEquals(7, numberField(interpretation, "result"));
        assertEquals(3, numberField(interpretation, "result2"));
        assertTrue(isUnknownNumber(interpretation, "result3"));
        assertTrue(isUnknownNumber(interpretation, "result4"));
        assertTrue(isUnknownNumber(interpretation, "result5"));
    }

    /** Fields changed in loops are recorded per field: changes through aliases, nested loops and called methods count. */
    @Test
    void testLoopFieldSoundness() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("loopFieldSoundness");
        for (String field : java.util.List.of("result", "result2", "result3", "result4", "result5")) {
            assertTrue(isUnknownNumber(interpretation, field), field);
        }
    }

    /**
     * Longs had no interval or set domain: a long was exact or unknown. Bounds above 2^53 must not be compared as doubles,
     * results wrap around like Java's long arithmetic, and (int) casts keep the low 32 bits of every possible value.
     */
    @ParameterizedTest
    @EnumSource(IntAiType.class)
    void testLongDomains(IntAiType intAiType) throws ParsingException, InterruptedException {
        Value.setUsedIntAiType(intAiType);
        AbstractInterpretation interpretation = run("longDomains");
        if (intAiType == IntAiType.DEFAULT) {   // exact or unknown: nothing is known, nothing is dead
            assertTrue(isUnknownBoolean(interpretation, "result"));
            assertNoDeadCode(interpretation);
            return;
        }
        assertEquals(true, booleanField(interpretation, "result"));
        assertEquals(true, booleanField(interpretation, "result2"));    // [MIN, MIN + 7] after the wrap
        assertEquals(true, booleanField(interpretation, "result3"));    // MAX - 1 < MAX although equal as doubles
        assertEquals(0, longField(interpretation, "result4"));
        assertDeadLines(interpretation, java.util.Set.of(16, 17, 25, 26, 29, 30, 34, 35));
        if (intAiType == IntAiType.SET) {
            // (int) (m + 2^32) is m: {0, 7}
            assertEquals(java.util.List.of(0, 0, 7, 7),
                    ((de.jplag.java_cpg.ai.variables.values.numbers.IntSetValue) getMainObject(interpretation).accessField("result5",
                            new Type(Type.TypeEnum.INT))).getIntervals().stream()
                                    .flatMap(i -> java.util.stream.Stream.of(i.getLowerBound(), i.getUpperBound())).toList());
        }
    }

    /** Static and instance initializer blocks were ignored: their fields kept 0 and code depending on them was dead. */
    @Test
    void testInitializerBlocks() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("initializerBlocks");
        assertEquals(1, numberField(interpretation, "result"));
        assertEquals(1, numberField(interpretation, "result2"));
        assertEquals(1, numberField(interpretation, "result3"));    // blocks and field initializers run in source order
        assertNoDeadCode(interpretation);
    }

    /**
     * The walk stopped at the end of a do while body: nothing after the loop was analyzed, and a field set after it in a
     * called method kept its old value, so the caller's check was dead.
     */
    @Test
    void testDoWhile() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("doWhile");
        assertEquals(1, numberField(interpretation, "result"));
        assertEquals(5, numberField(interpretation, "result2"));     // do { } while (false) runs once
        assertNoDeadCode(interpretation);
    }

    /**
     * A do while (true) left by a return inside: CPG gives the DoWhile node both successors itself. Guards the do while
     * handling against an endless walk; the implicit return CPG adds after the loop must not hide the returned value.
     */
    @Test
    void testDoWhileTrue() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("doWhileTrue");
        assertTrue(isUnknownNumber(interpretation, "result"));
        assertNoDeadCode(interpretation);
    }

    /** The walk stopped at the end of a nested block and of a synchronized body. */
    @Test
    void testNestedBlocks() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("nestedBlocks");
        assertEquals(3, numberField(interpretation, "result"));
        assertEquals(4, numberField(interpretation, "result2"));
        assertNoDeadCode(interpretation);
    }

    /** The walk stopped at the end of the try block of a try/finally. */
    @Test
    void testTryFinally() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("tryFinally");
        assertEquals(2, numberField(interpretation, "result"));
        assertEquals(5, numberField(interpretation, "result2"));
        assertNoDeadCode(interpretation);
    }

    /**
     * Catch clauses were never analyzed, so code that only a catch clause makes reachable was dead. They run from the
     * states where an exception can be thrown: a library call, a throw in a called method, an array access out of bounds, a
     * division by zero; a try block without such a point keeps its values.
     */
    @Test
    void testCatchFlow() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("catchFlow");
        assertTrue(isUnknownNumber(interpretation, "result"));
        assertEquals(7, numberField(interpretation, "result2"));     // nothing in the try block can throw
        assertTrue(isUnknownNumber(interpretation, "result3"));
        assertTrue(isUnknownNumber(interpretation, "result4"));
        assertTrue(isUnknownNumber(interpretation, "result5"));
        assertTrue(isUnknownNumber(interpretation, "result6"));    // a return in the try block and in the catch clause
        assertNoDeadCode(interpretation);
    }

    /**
     * Loop conditions and for updates were evaluated once: their side effects in later iterations were lost (i == 2 was
     * dead), and a for with two updates was not supported. Variables only read in a condition keep their values.
     */
    @Test
    void testLoopConditionEffects() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("loopConditionEffects");
        assertTrue(isUnknownNumber(interpretation, "result"));
        assertTrue(isUnknownNumber(interpretation, "result2"));
        assertEquals(10, numberField(interpretation, "result3"));
        assertNoDeadCode(interpretation);
    }

    /**
     * CPG does not translate switch expressions: a declaration took a value left on the stack by an earlier statement (the
     * length of a string, the value of an initializer block), an assignment stopped the analysis.
     */
    @Test
    void testSwitchExpressions() throws ParsingException, InterruptedException {
        AbstractInterpretation interpretation = run("switchExpressions");
        assertTrue(isUnknownNumber(interpretation, "result"));
        assertTrue(isUnknownNumber(interpretation, "result2"));
        assertTrue(isUnknownNumber(interpretation, "result3"));
        assertNoDeadCode(interpretation);
    }

    /**
     * A call ran the method CPG resolved: inside a superclass method, the superclass's version instead of the override of
     * the object's class; for an interface default method, the default or the override, in no fixed order between runs.
     */
    @Test
    void testDynamicDispatch() throws ParsingException, InterruptedException {
        for (int i = 0; i < 3; i++) {
            AbstractInterpretation interpretation = run("dynamicDispatch");
            assertEquals(4, numberField(interpretation, "result"));
            assertEquals(8, numberField(interpretation, "result2"));
            assertDeadLines(interpretation, Set.of(9, 10));
        }
    }
}
