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
import de.fraunhofer.aisec.cpg.graph.expressions.ShortCircuitOperator;
import de.fraunhofer.aisec.cpg.graph.expressions.Switch;
import de.fraunhofer.aisec.cpg.helpers.SubgraphWalker;

/**
 * Adapts the evaluation order graph (EOG) emitted by CPG 11 to the shape expected by
 * {@link de.jplag.java_cpg.ai.AbstractInterpretation}.
 * <p>
 * Since CPG 11, branch edges are attached to the condition of a branching statement instead of the branching node
 * itself (e.g. {@code IfElse}, {@code While}, ...). The control flow node has become the merge point of the branches.
 * The analysis, however, expects the branches to start at the branching node, so we move the branch edges back onto the
 * control flow node and redirect the ends of the branches to the continuation of the statement.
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
            if (branching instanceof Node controlFlowNode) {
                normalizeBranching(controlFlowNode, branching);
            }
        }
        NORMALIZED.put(translationUnit, new WeakReference<>(translationUnit));
    }

    private static void normalizeBranching(@NotNull Node controlFlowNode, @NotNull BranchingNode branching) {
        AstNode branchedBy = branching.getBranchedBy();
        if (branchedBy == null) {
            return;
        }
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
