package de.jplag.java_cpg.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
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
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import de.fraunhofer.aisec.cpg.graph.ExtensionsKt;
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
        assertEquals(List.of(), problems);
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
        for (Input input : INPUTS) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            // a new class loader for every run: static fields start again with their initial values
            try (URLClassLoader loader = new URLClassLoader(new URL[] {classes.toUri().toURL()}, ClassLoader.getPlatformClassLoader())) {
                loader.setDefaultAssertionStatus(false);    // like the java command
                System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
                System.setIn(new ByteArrayInputStream(input.standardInput().getBytes(StandardCharsets.UTF_8)));
                loader.loadClass("Main").getMethod("main", String[].class).invoke(null, (Object) input.arguments().toArray(String[]::new));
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
        return markers;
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
