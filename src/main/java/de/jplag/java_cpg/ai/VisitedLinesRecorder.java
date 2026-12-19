package de.jplag.java_cpg.ai;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.TestOnly;

import de.fraunhofer.aisec.cpg.graph.AstNode;
import de.fraunhofer.aisec.cpg.graph.BranchingNode;
import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.Declaration;
import de.fraunhofer.aisec.cpg.graph.declarations.Function;
import de.fraunhofer.aisec.cpg.graph.declarations.Record;
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit;
import de.fraunhofer.aisec.cpg.graph.expressions.Block;
import de.fraunhofer.aisec.cpg.graph.expressions.Case;
import de.fraunhofer.aisec.cpg.graph.expressions.CatchClause;
import de.fraunhofer.aisec.cpg.graph.expressions.Default;
import de.fraunhofer.aisec.cpg.graph.expressions.Lambda;
import de.fraunhofer.aisec.cpg.graph.expressions.Try;
import de.fraunhofer.aisec.cpg.helpers.SubgraphWalker;
import de.fraunhofer.aisec.cpg.sarif.PhysicalLocation;

/**
 * Records visited code lines in source files and code regions detected to be dead.
 * <p>
 * A line is reported as dead only if no execution visited it: a branch that is dead in one call of a method but live in
 * another is not dead. Compound statements (if, loops, blocks, ...) only mark their first line as visited; their bodies
 * are recorded when they are executed.
 * @author ujiqk
 * @version 1.0
 */
public class VisitedLinesRecorder {

    /**
     * Methods that may be called implicitly by the Java library (e.g. toString by string conversion); when such a method is
     * never called by the analyzed code it is not reported as dead.
     */
    private static final Set<String> IMPLICITLY_CALLED_METHODS = Set.of("toString", "equals", "hashCode", "compareTo", "compare", "run", "call",
            "iterator", "hasNext", "next", "close", "accept", "apply", "test", "get", "main", "clone", "finalize");

    private final Map<URI, Set<Integer>> visitedLines;
    private final Map<URI, Set<Integer>> possibleLines;
    private final Set<Region> deadRegions = new LinkedHashSet<>();
    private final Map<Region, List<Node>> deadRegionNodes = new HashMap<>();
    private final Set<Node> visitedNodes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Node> removalCandidates = new ArrayList<>();
    private final Map<Node, Runnable> scheduledRemovals = new IdentityHashMap<>();
    private final List<MethodCode> registeredMethods = new ArrayList<>();
    private final Set<Function> enteredMethods = Collections.newSetFromMap(new IdentityHashMap<>());

    /**
     * A range of lines in a file.
     */
    private record Region(URI uri, int startLine, int endLine) {
        boolean contains(Region other) {
            return uri.equals(other.uri) && startLine <= other.startLine && other.endLine <= endLine;
        }
    }

    /**
     * The statement lines of a method, see {@link #registerCode(TranslationUnit)}.
     */
    private record MethodCode(Function method, URI uri, Set<Integer> statementLines, boolean implicitlyCallable) {
    }

    /**
     * Creates a new VisitedLinesRecorder.
     */
    public VisitedLinesRecorder() {
        visitedLines = new HashMap<>();
        possibleLines = new HashMap<>();
    }

    /**
     * @param node record lines visited in the given node; for compound statements only the first line.
     */
    public void recordLinesVisited(@NotNull Node node) {
        visitedNodes.add(node);
        if (isCompound(node)) {
            recordFirstLineVisited(node);
            if (node instanceof Block && node.getLocation() != null) {
                // a block is visited when it is left: its closing brace was reached as well
                visitedLines.get(node.getLocation().getArtifactLocation().getUri()).add(node.getLocation().getRegion().getEndLine());
            }
            return;
        }
        PhysicalLocation location = node.getLocation();
        if (location == null) {
            return;
        }
        URI uri = location.getArtifactLocation().getUri();
        Set<Integer> alreadyVisitedLines = visitedLines.computeIfAbsent(uri, _ -> new HashSet<>());
        // Only line numbers and not full regions are stored
        int startLine = location.getRegion().startLine;
        int endLine = location.getRegion().getEndLine();
        for (int line = startLine; line <= endLine; line++) {
            alreadyVisitedLines.add(line);
        }
        // check if file information is already present
        possibleLines.computeIfAbsent(uri, VisitedLinesRecorder::countLinesInFile);
    }

    /**
     * Records that the node and everything inside it may be executed: for code that was not analyzed.
     * @param code the code.
     */
    public void recordCodeVisited(@NotNull AstNode code) {
        visitedNodes.addAll(SubgraphWalker.INSTANCE.flattenAST(code, _ -> Boolean.FALSE));
        visitedNodes.add(code);
        if (code.getLocation() == null) {
            return;
        }
        Region region = regionOf(code);
        Set<Integer> lines = visitedLines.computeIfAbsent(region.uri(), _ -> new HashSet<>());
        for (int line = region.startLine(); line <= region.endLine(); line++) {
            lines.add(line);
        }
        possibleLines.computeIfAbsent(region.uri(), VisitedLinesRecorder::countLinesInFile);
    }

    /**
     * @param node record the first line visited in the given node
     */
    public void recordFirstLineVisited(@Nullable Node node) {
        if (node == null) {
            return;
        }
        PhysicalLocation location = node.getLocation();
        if (location == null) {
            return;
        }
        URI uri = location.getArtifactLocation().getUri();
        Set<Integer> alreadyVisitedLines = visitedLines.computeIfAbsent(uri, _ -> new HashSet<>());
        // Only line numbers and not full regions are stored
        int startLine = location.getRegion().startLine;
        alreadyVisitedLines.add(startLine);
        // check if file information is already present
        possibleLines.computeIfAbsent(uri, VisitedLinesRecorder::countLinesInFile);
    }

    /**
     * Records that the body of a method or constructor is executed by the analysis. Statements of entered methods that are
     * never visited are dead (e.g. code after a return).
     * @param method the method.
     */
    public void recordMethodEntered(@Nullable Function method) {
        if (method != null) {
            enteredMethods.add(method);
        }
    }

    /**
     * Records that lines are detected to be dead code.
     * @param uri the file URI
     * @param startLine the start line of the dead code region (inclusive)
     * @param endLine the end line of the dead code region (inclusive)
     */
    public void recordDetectedDeadLines(@NotNull URI uri, int startLine, int endLine) {
        assert startLine <= endLine;
        assert startLine >= 0;
        deadRegions.add(new Region(uri, startLine, endLine));
    }

    /**
     * Records that lines are detected to be dead code.
     * @param node the node representing the dead code region
     */
    public void recordDetectedDeadLines(Node node) {
        if (node == null)
            return;
        PhysicalLocation location = node.getLocation();
        if (location == null) {
            return;
        }
        URI uri = location.getArtifactLocation().getUri();
        int startLine = location.getRegion().startLine;
        int endLine = location.getRegion().getEndLine();
        recordDetectedDeadLines(uri, startLine, endLine);
        deadRegionNodes.computeIfAbsent(new Region(uri, startLine, endLine), _ -> new ArrayList<>()).add(node);
    }

    /**
     * Registers the code of a translation unit, so that {@link #getDeadLines()} also reports statements that are never
     * reached: statements after a return in executed methods and methods that are never called.
     * @param translationUnit the translation unit.
     */
    public void registerCode(@NotNull TranslationUnit translationUnit) {
        for (AstNode node : SubgraphWalker.INSTANCE.flattenAST(translationUnit, _ -> Boolean.FALSE)) {
            if (!(node instanceof Function function) || function.getBody() == null || function.getLocation() == null) {
                continue;
            }
            URI uri = function.getLocation().getArtifactLocation().getUri();
            List<AstNode> subtree = SubgraphWalker.INSTANCE.flattenAST(function.getBody(), _ -> Boolean.FALSE);
            // code in lambdas, catch clauses and local/anonymous classes is not executed by the analysis
            List<Region> excluded = new ArrayList<>();
            for (AstNode child : subtree) {
                if ((child instanceof Lambda || child instanceof CatchClause || child instanceof Record) && child.getLocation() != null) {
                    excluded.add(regionOf(child));
                }
            }
            Set<Integer> statementLines = new TreeSet<>();
            for (AstNode child : subtree) {
                if (child instanceof Block block) {
                    for (Node statement : block.getStatements()) {
                        if (statement.getLocation() == null) {
                            continue;
                        }
                        Region region = regionOf(statement);
                        if (excluded.stream().noneMatch(e -> e.contains(region))) {
                            statementLines.add(region.startLine());
                        }
                    }
                }
            }
            boolean implicitlyCallable = IMPLICITLY_CALLED_METHODS.contains(function.getName().getLocalName()) || !function.getOverrides().isEmpty();
            registeredMethods.add(new MethodCode(function, uri, statementLines, implicitlyCallable));
            possibleLines.computeIfAbsent(uri, VisitedLinesRecorder::countLinesInFile);
        }
    }

    /**
     * @return the lines detected to be dead per file: lines of dead regions that no execution visited. Includes statements
     * that are never reached if code was registered with {@link #registerCode(TranslationUnit)}.
     */
    @NotNull
    public Map<URI, Set<Integer>> getDeadLines() {
        Map<URI, Set<Integer>> dead = getDetectedDeadLines();
        for (MethodCode method : registeredMethods) {
            boolean entered = enteredMethods.contains(method.method());
            if (!entered && method.implicitlyCallable()) {
                continue;
            }
            Set<Integer> visited = visitedLines.getOrDefault(method.uri(), Set.of());
            if (!entered && !visited.isEmpty() && method.statementLines().stream().anyMatch(visited::contains)) {
                continue;   // executed through a path that does not record the method (e.g. another analysis instance)
            }
            for (int line : method.statementLines()) {
                if (!visited.contains(line)) {
                    dead.computeIfAbsent(method.uri(), _ -> new TreeSet<>()).add(line);
                }
            }
        }
        dead.values().removeIf(Set::isEmpty);
        return dead;
    }

    /**
     * @return the lines of detected dead regions (dead branches, loops that never run, unused methods) that no execution
     * visited, per file.
     */
    @NotNull
    public Map<URI, Set<Integer>> getDetectedDeadLines() {
        Map<URI, Set<Integer>> dead = new HashMap<>();
        for (Region region : deadRegions) {
            if (executedElsewhere(region)) {
                continue;
            }
            Set<Integer> visited = visitedLines.getOrDefault(region.uri(), Set.of());
            for (int line = region.startLine(); line <= region.endLine(); line++) {
                if (!visited.contains(line)) {
                    dead.computeIfAbsent(region.uri(), _ -> new TreeSet<>()).add(line);
                }
            }
        }
        return dead;
    }

    /**
     * @return a map of URIs to sets of line numbers that have not been visited
     */
    @NotNull
    @TestOnly
    public Map<URI, Set<Integer>> getNonVisitedLines() {
        Map<URI, Set<Integer>> nonVisitedLines = new HashMap<>();
        for (Map.Entry<URI, Set<Integer>> entry : possibleLines.entrySet()) {
            URI uri = entry.getKey();
            Set<Integer> possible = entry.getValue();
            Set<Integer> visited = visitedLines.getOrDefault(uri, new HashSet<>());
            Set<Integer> nonVisited = new HashSet<>(possible);
            nonVisited.removeAll(visited);
            nonVisitedLines.put(uri, nonVisited);
        }
        return nonVisitedLines;
    }

    /**
     * Checks if the given lines in the file are completely dead (not visited).
     * @param uri the file URI
     * @param startLine the start line of the region (inclusive)
     * @param endLine the end line of the region (inclusive)
     * @return true if all lines in the given range are not visited, false otherwise
     */
    public boolean checkIfCompletelyDead(@NotNull URI uri, int startLine, int endLine) {
        if (startLine == -1 || endLine == -1) {
            return false;
        }
        assert startLine <= endLine;
        assert startLine >= 0;
        Set<Integer> visited = visitedLines.getOrDefault(uri, new HashSet<>());
        for (int line = startLine; line <= endLine; line++) {
            if (visited.contains(line)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Schedules the removal of code detected as dead. It is removed by {@link #applyRemovals()} only if no execution
     * reached it: code that is dead in one call of a method may be live in another.
     * @param deadCode the code detected as dead.
     * @param removal removes the code from the graph.
     */
    public void scheduleRemoval(@NotNull Node deadCode, @NotNull Runnable removal) {
        if (scheduledRemovals.putIfAbsent(deadCode, removal) == null) {
            removalCandidates.add(deadCode);
        }
    }

    /**
     * Removes the code scheduled with {@link #scheduleRemoval(Node, Runnable)} that was never executed. Call after the
     * analysis.
     */
    public void applyRemovals() {
        for (Node deadCode : removalCandidates) {
            if (!wasExecuted(deadCode)) {
                scheduledRemovals.get(deadCode).run();
            }
        }
        removalCandidates.clear();
        scheduledRemovals.clear();
    }

    /**
     * @param node an AST node.
     * @return whether the node or any node inside it was visited by the analysis.
     */
    private boolean wasExecuted(@NotNull Node node) {
        if (visitedNodes.contains(node)) {
            return true;
        }
        if (node instanceof AstNode astNode) {
            for (AstNode child : SubgraphWalker.INSTANCE.flattenAST(astNode, _ -> Boolean.FALSE)) {
                if (visitedNodes.contains(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * @return whether code inside a region detected as dead was executed in another context (e.g. another call of the same
     * method): then the region is not dead.
     */
    private boolean executedElsewhere(@NotNull Region region) {
        for (Node node : deadRegionNodes.getOrDefault(region, List.of())) {
            if (!(node instanceof AstNode astNode)) {
                continue;
            }
            for (AstNode child : SubgraphWalker.INSTANCE.flattenAST(astNode, _ -> Boolean.FALSE)) {
                // the node itself may be a compound statement whose header is evaluated anyway (e.g. an if without else)
                if (child != node && visitedNodes.contains(child)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isCompound(@NotNull Node node) {
        // case labels: the CPG gives them the region up to the end of the file
        return node instanceof BranchingNode || node instanceof Block || node instanceof Try || node instanceof CatchClause
                || node instanceof Declaration || node instanceof Case || node instanceof Default;
    }

    @NotNull
    private static Region regionOf(@NotNull Node node) {
        PhysicalLocation location = node.getLocation();
        assert location != null;
        return new Region(location.getArtifactLocation().getUri(), location.getRegion().startLine, location.getRegion().getEndLine());
    }

    @NotNull
    private static Set<Integer> countLinesInFile(@NotNull URI uri) {
        Set<Integer> lines = new HashSet<>();
        if (!"file".equals(uri.getScheme())) {
            return lines;   // e.g. code from an archive: line information is not available
        }
        try (var reader = new java.io.BufferedReader(new java.io.FileReader(new java.io.File(uri)))) {
            int lineNumber = 1;
            while (reader.readLine() != null) {
                lines.add(lineNumber++);
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Could not read file: " + uri, e);
        }
        return lines;
    }

    /**
     * @return the map of visited lines. For testing purposes only.
     */
    @TestOnly
    public Map<URI, Set<Integer>> getVisitedLines() {
        return visitedLines;
    }

    /**
     * @return the number of lines that have been detected to be dead code (each line counted once).
     */
    public int getDeadLinesCount() {
        return getDetectedDeadLines().values().stream().mapToInt(Set::size).sum();
    }

    /**
     * @return the number of code regions that have been detected to be dead code; regions inside other dead regions and
     * regions without any dead line left are not counted.
     */
    public int getDeadCodeCount() {
        int count = 0;
        for (Region region : deadRegions) {
            if (executedElsewhere(region)) {
                continue;
            }
            Set<Integer> visited = visitedLines.getOrDefault(region.uri(), Set.of());
            boolean hasDeadLine = false;
            for (int line = region.startLine(); line <= region.endLine() && !hasDeadLine; line++) {
                hasDeadLine = !visited.contains(line);
            }
            boolean nested = deadRegions.stream().anyMatch(other -> other != region && other.contains(region) && !region.contains(other));
            if (hasDeadLine && !nested) {
                count++;
            }
        }
        return count;
    }

}
