package de.jplag.java_cpg.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;

import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.fraunhofer.aisec.cpg.graph.ExtensionsKt;
import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.Declaration;
import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit;
import de.jplag.java_cpg.ai.variables.values.Value;

/**
 * Compares the analysis with real Java: every program in {@code java/ai/soundness} is compiled and run with several
 * inputs, and no line that Java executed may be reported as dead. The executed lines are found by the markers
 * ({@code MARK1}, {@code MARK2}, ...) the programs print.
 */
class SoundnessTest {

    private static final Pattern MARKER = Pattern.compile("MARK\\d+");

    /**
     * The command line arguments and the standard input of one run.
     */
    private record Input(List<String> arguments, String standardInput) {
    }

    private static final List<Input> INPUTS = List.of(new Input(List.of(), "\n"), new Input(List.of("1"), "q\nz\n"), new Input(List.of("a"), "7\n"),
            new Input(List.of("a", "b"), "x\n"), new Input(List.of("5", "6", "7"), "q"));

    /**
     * The value domains the programs are analyzed with.
     */
    private enum Domains {
        DEFAULT(IntAiType.DEFAULT, FloatAiType.DEFAULT, StringAiType.DEFAULT, CharAiType.DEFAULT, ArrayAiType.DEFAULT),
        INTERVALS(IntAiType.INTERVALS, FloatAiType.DEFAULT, StringAiType.CHAR_INCLUSION, CharAiType.DEFAULT, ArrayAiType.DEFAULT),
        SETS(IntAiType.SET, FloatAiType.SET, StringAiType.REGEX, CharAiType.SET, ArrayAiType.DEFAULT),
        ARRAY_LENGTHS(IntAiType.DEFAULT, FloatAiType.DEFAULT, StringAiType.DEFAULT, CharAiType.DEFAULT, ArrayAiType.LENGTH);

        private final IntAiType intType;
        private final FloatAiType floatType;
        private final StringAiType stringType;
        private final CharAiType charType;
        private final ArrayAiType arrayType;

        Domains(IntAiType intType, FloatAiType floatType, StringAiType stringType, CharAiType charType, ArrayAiType arrayType) {
            this.intType = intType;
            this.floatType = floatType;
            this.stringType = stringType;
            this.charType = charType;
            this.arrayType = arrayType;
        }

        private void use() {
            Value.setUsedIntAiType(intType);
            Value.setUsedFloatAiType(floatType);
            Value.setUsedStringAiType(stringType);
            Value.setUsedCharAiType(charType);
            Value.setUsedArrayAiType(arrayType);
        }
    }

    @TempDir
    Path classes;

    @AfterEach
    void resetDomains() {
        Domains.DEFAULT.use();
    }

    static Stream<String> programs() throws Exception {
        URL root = Objects.requireNonNull(SoundnessTest.class.getClassLoader().getResource("java/ai/soundness"));
        try (Stream<Path> directories = Files.list(Path.of(root.toURI()))) {
            return directories.map(directory -> directory.getFileName().toString()).sorted().toList().stream();
        }
    }

    @ParameterizedTest
    @MethodSource("programs")
    void testExecutedLinesAreNotDead(String program) throws Exception {
        URL directory = Objects.requireNonNull(getClass().getClassLoader().getResource("java/ai/soundness/" + program));
        Path source = Path.of(directory.toURI()).resolve("Main.java");
        Set<Integer> executed = markedLines(source, executedMarkers(source));
        assertFalse(executed.isEmpty(), "the program should reach a marker");

        TranslationUnit translationUnit = DeadCodeDetectionTest.translate(Set.of(source.getParent().toFile())).getComponents().getFirst()
                .getTranslationUnits().getFirst();
        List<String> problems = new ArrayList<>();
        for (Domains domains : Domains.values()) {
            domains.use();
            VisitedLinesRecorder recorder = new VisitedLinesRecorder();
            try {
                new AbstractInterpretation(recorder, false).runMain(translationUnit);
            } catch (Exception | AssertionError e) {
                StackTraceElement[] trace = e.getStackTrace();
                problems.add(domains + ": " + e + (trace.length == 0 ? "" : " at " + trace[0]));
                continue;
            }
            recorder.registerCode(translationUnit);
            Set<Integer> wronglyDead = new TreeSet<>();
            recorder.getDeadLines().values().forEach(wronglyDead::addAll);
            wronglyDead.retainAll(executed);
            if (!wronglyDead.isEmpty()) {
                problems.add(domains + ": lines " + wronglyDead + " are executed, but reported as dead");
            }
        }
        Domains.DEFAULT.use();
        Set<Integer> wronglyDead = deadLinesOfSingleMethods(translationUnit);
        wronglyDead.retainAll(executed);
        if (!wronglyDead.isEmpty()) {
            problems.add("single methods: lines " + wronglyDead + " are executed, but reported as dead");
        }
        problems.addAll(problemsAfterErrors(translationUnit, executed));
        assertEquals(List.of(), problems);
    }

    /**
     * Lets the analysis fail at a line, like an error in the analysis would.
     */
    private static final class FailingRecorder extends VisitedLinesRecorder {
        private final int failingLine;
        private final boolean failsOnce;
        private int failures;

        private FailingRecorder(int failingLine, boolean failsOnce) {
            this.failingLine = failingLine;
            this.failsOnce = failsOnce;
        }

        @Override
        public void recordLinesVisited(@NotNull Node node) {
            super.recordLinesVisited(node);
            boolean isFailingLine = node.getLocation() != null && node.getLocation().getRegion().startLine == failingLine;
            if (isFailingLine && !(failsOnce && failures > 0)) {
                failures++;
                throw new IllegalStateException("test: the analysis fails at line " + failingLine);
            }
        }
    }

    /**
     * Lets the analysis fail at every line it visits and continue after the error.
     */
    @NotNull
    private static List<String> problemsAfterErrors(@NotNull TranslationUnit translationUnit, @NotNull Set<Integer> executed) {
        VisitedLinesRecorder complete = new VisitedLinesRecorder();
        new AbstractInterpretation(complete, false).runMain(translationUnit);
        Set<Integer> visited = new TreeSet<>();
        complete.getVisitedLines().values().forEach(visited::addAll);
        List<String> problems = new ArrayList<>();
        AbstractInterpretation.setContinueOnError(true);
        try {
            for (int line : visited) {
                for (boolean failsOnce : new boolean[] {true, false}) {
                    FailingRecorder recorder = new FailingRecorder(line, failsOnce);
                    new AbstractInterpretation(recorder, false).runMain(translationUnit);
                    recorder.registerCode(translationUnit);
                    Set<Integer> wronglyDead = new TreeSet<>();
                    recorder.getDeadLines().values().forEach(wronglyDead::addAll);
                    wronglyDead.retainAll(executed);
                    if (!wronglyDead.isEmpty()) {
                        problems.add("error at line " + line + ": lines " + wronglyDead + " are executed, but reported as dead");
                    }
                    if (recorder.failures > 0) {
                        problems.addAll(removedDeclarations(translationUnit, recorder, line));
                    }
                }
            }
        } finally {
            AbstractInterpretation.setContinueOnError(false);
        }
        return problems;
    }

    /**
     * @return the classes and methods that {@link AiPass} would remove: none after an error, as everything may be used.
     */
    @NotNull
    private static List<String> removedDeclarations(@NotNull TranslationUnit translationUnit, @NotNull VisitedLinesRecorder recorder, int line) {
        List<Declaration> declarations = new ArrayList<>(ExtensionsKt.getRecords(translationUnit));
        ExtensionsKt.getMethods(translationUnit).stream().filter(Method::hasBody).forEach(declarations::add);
        return declarations.stream().filter(declaration -> !declaration.isInferred() && declaration.getLocation() != null).filter(declaration -> {
            var location = declaration.getLocation();
            return recorder.checkIfCompletelyDead(location.getArtifactLocation().getUri(), location.getRegion().startLine,
                    location.getRegion().getEndLine());
        }).map(declaration -> "error at line " + line + ": " + declaration.getName() + " would be removed").toList();
    }

    /**
     * Analyzes every method on its own, like {@link AiMethodPass}.
     */
    @NotNull
    private static Set<Integer> deadLinesOfSingleMethods(@NotNull TranslationUnit translationUnit) {
        VisitedLinesRecorder recorder = new VisitedLinesRecorder();
        for (Method method : ExtensionsKt.getMethods(translationUnit)) {
            if (method.hasBody()) {
                new AbstractInterpretation(recorder, false).runSingleMethod(method);
            }
        }
        recorder.registerCode(translationUnit);
        Set<Integer> dead = new TreeSet<>();
        recorder.getDeadLines().values().forEach(dead::addAll);
        return dead;
    }

    @Test
    void testErrorsAreReportedByDefault() throws Exception {
        URL directory = Objects.requireNonNull(getClass().getClassLoader().getResource("java/ai/soundness/methodStaticBranch"));
        TranslationUnit translationUnit = DeadCodeDetectionTest.translate(Set.of(Path.of(directory.toURI()).toFile())).getComponents().getFirst()
                .getTranslationUnits().getFirst();
        int line = 5;   // the if in the called method
        AbstractInterpretation interpretation = new AbstractInterpretation(new FailingRecorder(line, true), false);
        assertThrows(IllegalStateException.class, () -> interpretation.runMain(translationUnit));
    }

    /**
     * Compiles the program and runs it with all inputs.
     * @return the markers it printed.
     */
    @NotNull
    private Set<String> executedMarkers(@NotNull Path source) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler, "the test needs a JDK");
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        int exitCode = compiler.run(null, messages, messages, "-nowarn", "-proc:none", "-d", classes.toString(), source.toString());
        assertEquals(0, exitCode, () -> messages.toString(StandardCharsets.UTF_8));

        Set<String> markers = new HashSet<>();
        PrintStream originalOut = System.out;
        InputStream originalIn = System.in;
        for (String mainClass : mainClasses()) {
            for (Input input : INPUTS) {
                ByteArrayOutputStream output = new ByteArrayOutputStream();
                // a new class loader for every run: static fields start again with their initial values
                try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
                    loader.setDefaultAssertionStatus(false);    // like the java command
                    System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
                    System.setIn(new ByteArrayInputStream(input.standardInput().getBytes(StandardCharsets.UTF_8)));
                    java.lang.reflect.Method main = loader.loadClass(mainClass).getDeclaredMethod("main", String[].class);
                    main.setAccessible(true);   // the class does not have to be public
                    main.invoke(null, (Object) input.arguments().toArray(String[]::new));
                } catch (InvocationTargetException _) {
                    // the program ended with an exception: the lines before it were executed
                } finally {
                    System.setOut(originalOut);
                    System.setIn(originalIn);
                }
                Matcher matcher = MARKER.matcher(output.toString(StandardCharsets.UTF_8));
                while (matcher.find()) {
                    markers.add(matcher.group());
                }
            }
        }
        return markers;
    }

    /**
     * @return the names of the compiled classes that the java command can start.
     */
    @NotNull
    private List<String> mainClasses() throws Exception {
        List<String> names;
        try (Stream<Path> files = Files.walk(classes)) {
            names = files.map(file -> classes.relativize(file).toString()).filter(name -> name.endsWith(".class"))
                    .map(name -> name.substring(0, name.length() - ".class".length()).replace(File.separatorChar, '.')).sorted().toList();
        }
        List<String> mainClasses = new ArrayList<>();
        try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
            for (String name : names) {
                for (java.lang.reflect.Method method : loader.loadClass(name).getDeclaredMethods()) {
                    int modifiers = method.getModifiers();
                    if (method.getName().equals("main") && Modifier.isStatic(modifiers) && Modifier.isPublic(modifiers)
                            && List.of(method.getParameterTypes()).equals(List.of(String[].class))) {
                        mainClasses.add(name);
                    }
                }
            }
        }
        return mainClasses;
    }

    @NotNull
    private static Set<Integer> markedLines(@NotNull Path source, @NotNull Set<String> markers) throws Exception {
        Set<Integer> lines = new TreeSet<>();
        List<String> code = Files.readAllLines(source);
        for (int i = 0; i < code.size(); i++) {
            Matcher matcher = MARKER.matcher(code.get(i));
            if (matcher.find() && markers.contains(matcher.group())) {
                lines.add(i + 1);
            }
        }
        return lines;
    }

}
