package de.jplag.java_cpg.cpgUtil;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.AstNode;
import de.fraunhofer.aisec.cpg.graph.BranchingNode;
import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.declarations.TranslationUnit;
import de.fraunhofer.aisec.cpg.graph.edges.flows.EvaluationOrder;
import de.fraunhofer.aisec.cpg.graph.expressions.CatchClause;
import de.fraunhofer.aisec.cpg.graph.expressions.DoWhile;
import de.fraunhofer.aisec.cpg.graph.expressions.ShortCircuitOperator;
import de.fraunhofer.aisec.cpg.graph.expressions.Switch;
import de.fraunhofer.aisec.cpg.graph.expressions.Try;
import de.fraunhofer.aisec.cpg.helpers.SubgraphWalker;

/**
 * Adapts the evaluation order graph (EOG) emitted by CPG 11 to the shape expected by
 * {@link de.jplag.java_cpg.ai.AbstractInterpretation}.
 * <p>
 * Since CPG 11, branch edges are attached to the condition of a branching statement instead of the branching node
 * itself (e.g. {@code IfElse}, {@code While}, ...). The control flow node has become the merge point of the branches.
 * The analysis, however, expects the branches to start at the branching node, so we move the branch edges back onto the
 * control flow node and redirect the ends of the branches to the continuation of the statement.
 * <p>
 * A {@code DoWhile} gets the shape of a {@code While}: condition, then the {@code DoWhile} node with the body as first
 * and the code after the loop as second successor. The body still runs once before the condition.
 * <p>
 * The {@code Try} node is moved from the end of the try statement to its start, so that the analysis knows where the
 * try block starts: catch clauses have no incoming EOG edges, the analysis walks them from there.
 */
public final class EogNormalizer {

    /**
     * Translation units that are already normalized: normalizing walks the whole unit, and it is requested for every call.
     * CPG nodes override equals, so the value checks the identity.
     */
    private static final Map<TranslationUnit, WeakReference<TranslationUnit>> NORMALIZED = Collections.synchronizedMap(new WeakHashMap<>());

    private EogNormalizer() {
        /* should not be instantiated */
    }

    /**
     * Normalizes the EOG of the translation unit containing the given node.
     * @param node a node of the translation unit to normalize
     */
    public static void normalize(@NotNull Node node) {
        AstNode current = node instanceof AstNode astNode ? astNode : null;
        while (current != null && !(current instanceof TranslationUnit)) {
            current = current.getAstParent();
        }
        if (current instanceof TranslationUnit translationUnit) {
            normalize(translationUnit);
        }
    }

    /**
     * Normalizes the EOG of all branching statements in the given translation unit.
     * @param translationUnit the translation unit to normalize
     */
    public static void normalize(@NotNull TranslationUnit translationUnit) {
        WeakReference<TranslationUnit> normalized = NORMALIZED.get(translationUnit);
        if (normalized != null && normalized.get() == translationUnit) {
            return;
        }
        List<AstNode> astNodes = SubgraphWalker.INSTANCE.flattenAST(translationUnit, node -> false);
        List<BranchingNode> branchingNodes = astNodes.stream().filter(BranchingNode.class::isInstance).map(BranchingNode.class::cast)
                // short-circuit operators already have the expected shape and must keep their two successors
                .filter(branching -> !(branching instanceof ShortCircuitOperator) && !(branching instanceof CatchClause)).toList();
        for (BranchingNode branching : branchingNodes) {
            if (branching instanceof Node controlFlowNode && branching.getBranchedBy() != null) {
                normalizeBranching(controlFlowNode, branching.getBranchedBy());
            }
        }
        for (AstNode astNode : astNodes) {
            if (astNode instanceof DoWhile doWhile && doWhile.getCondition() != null) {
                normalizeBranching(doWhile, doWhile.getCondition());
            } else if (astNode instanceof Try tryStatement) {
                normalizeTry(tryStatement);
            }
        }
        NORMALIZED.put(translationUnit, new WeakReference<>(translationUnit));
    }

    private static void normalizeBranching(@NotNull Node controlFlowNode, @NotNull AstNode branchedBy) {
        Node branchSource = findBranchSource(branchedBy);
        if (branchSource == null) {
            return;
        }

        List<EvaluationOrder> outgoing = new ArrayList<>(branchSource.getNextEOGEdges());
        List<EvaluationOrder> branchEdges;
        if (controlFlowNode instanceof Switch) {
            // switch branch edges are not marked with a branch flag
            branchEdges = outgoing;
        } else {
            branchEdges = outgoing.stream().filter(edge -> edge.getBranch() != null).toList();
        }
        if (branchEdges.size() < 2) {
            // already normalized (or not a branching node we can handle)
            return;
        }

        List<Node> continuation = controlFlowNode.getNextEOG();
        Node continuationNode = continuation.isEmpty() ? null : continuation.getFirst();

        // The ends of all branches point to the control flow node in the new EOG shape. They have to point to the
        // continuation of the statement instead.
        Set<Node> predecessors = Collections.newSetFromMap(new IdentityHashMap<>());
        predecessors.addAll(controlFlowNode.getPrevEOG());
        for (Node predecessor : predecessors) {
            if (predecessor == branchSource) {
                continue;
            }
            List<EvaluationOrder> predecessorEdges = new ArrayList<>(predecessor.getNextEOGEdges());
            boolean changed = predecessorEdges.removeIf(edge -> edge.getEnd() == controlFlowNode);
            if (changed) {
                if (continuationNode != null) {
                    predecessorEdges.add(new EvaluationOrder(predecessor, continuationNode, false, null));
                }
                replaceEdges(predecessor, predecessorEdges);
            }
        }

        List<Node> targets = new ArrayList<>();
        for (EvaluationOrder edge : branchEdges) {
            if (edge.getEnd() == controlFlowNode) {
                // the false branch of an if without else and the exit branch of a loop point to the control flow node
                if (continuationNode != null) {
                    targets.add(continuationNode);
                }
            } else {
                targets.add(edge.getEnd());
            }
        }
        if (targets.size() < 2) {
            return;
        }

        List<EvaluationOrder> sourceEdges = new ArrayList<>(branchSource.getNextEOGEdges());
        sourceEdges.removeAll(branchEdges);
        sourceEdges.add(new EvaluationOrder(branchSource, controlFlowNode, false, null));
        replaceEdges(branchSource, sourceEdges);

        List<EvaluationOrder> controlFlowEdges = new ArrayList<>();
        for (Node target : targets) {
            controlFlowEdges.add(new EvaluationOrder(controlFlowNode, target, false, null));
        }
        replaceEdges(controlFlowNode, controlFlowEdges);
    }

    /**
     * Finds the EOG node that actually has the branch edges. This is normally the last node of the condition, but for
     * {@code ForEach} the branching is done by the declaration of the loop variable, which follows the iterable returned by
     * {@link BranchingNode#getBranchedBy()}.
     */
    @Nullable
    private static Node findBranchSource(@NotNull AstNode branchedBy) {
        List<AstNode> exits = new ArrayList<>(SubgraphWalker.INSTANCE.getEOGPathEdges(branchedBy).getExits());
        if (exits.isEmpty() && branchedBy instanceof Node) {
            exits.add(branchedBy);
        }
        for (AstNode exit : exits) {
            Node current = (Node) exit;
            Set<Node> visited = Collections.newSetFromMap(new IdentityHashMap<>());
            while (current != null && visited.add(current)) {
                List<EvaluationOrder> next = current.getNextEOGEdges();
                if (next.size() >= 2) {
                    return current;
                }
                if (next.isEmpty()) {
                    break;
                }
                current = next.getFirst().getEnd();
            }
        }
        return null;
    }

    /**
     * Moves the {@code Try} node from the end of the try statement to its start: the edges into the statement go to the
     * {@code Try} node, which leads to the first node of the statement, and the edges to the {@code Try} node go to the
     * code after the statement.
     */
    private static void normalizeTry(@NotNull Try tryStatement) {
        Set<Node> inside = Collections.newSetFromMap(new IdentityHashMap<>());
        inside.addAll(SubgraphWalker.INSTANCE.flattenAST(tryStatement, node -> false));
        List<EvaluationOrder> entryEdges = new ArrayList<>();
        Set<Node> entries = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Node node : inside) {
            if (node == tryStatement) {
                continue;
            }
            for (EvaluationOrder edge : node.getPrevEOGEdges()) {
                if (!inside.contains(edge.getStart())) {
                    entryEdges.add(edge);
                    entries.add(node);
                }
            }
        }
        if (entries.size() != 1) {
            return;     // already normalized (the Try node is the only entry) or a shape we cannot handle
        }
        Node entry = entries.iterator().next();
        List<Node> continuation = new ArrayList<>(tryStatement.getNextEOG());
        Set<Node> ends = Collections.newSetFromMap(new IdentityHashMap<>());
        ends.addAll(tryStatement.getPrevEOG());
        for (Node end : ends) {
            List<EvaluationOrder> edges = new ArrayList<>();
            for (EvaluationOrder edge : end.getNextEOGEdges()) {
                if (edge.getEnd() == tryStatement) {
                    for (Node next : continuation) {
                        edges.add(new EvaluationOrder(end, next, false, edge.getBranch()));
                    }
                } else {
                    edges.add(edge);
                }
            }
            replaceEdges(end, edges);
        }
        Set<Node> predecessors = Collections.newSetFromMap(new IdentityHashMap<>());
        entryEdges.forEach(edge -> predecessors.add(edge.getStart()));
        for (Node predecessor : predecessors) {
            List<EvaluationOrder> edges = new ArrayList<>();
            for (EvaluationOrder edge : predecessor.getNextEOGEdges()) {
                edges.add(edge.getEnd() == entry ? new EvaluationOrder(predecessor, tryStatement, false, edge.getBranch()) : edge);
            }
            replaceEdges(predecessor, edges);
        }
        replaceEdges(tryStatement, List.of(new EvaluationOrder(tryStatement, entry, false, null)));
    }

    private static void replaceEdges(@NotNull Node node, @NotNull List<EvaluationOrder> edges) {
        List<EvaluationOrder> currentEdges = new ArrayList<>(node.getNextEOGEdges());
        if (currentEdges.equals(edges)) {
            return;
        }
        node.getNextEOGEdges().clear();
        for (EvaluationOrder edge : new LinkedHashSet<>(edges)) {
            node.getNextEOGEdges().add(edge);
        }
    }
}
