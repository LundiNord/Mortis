package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.AstNode;
import de.fraunhofer.aisec.cpg.graph.Node;
import de.fraunhofer.aisec.cpg.graph.edges.flows.EvaluationOrder;
import de.fraunhofer.aisec.cpg.graph.expressions.Assign;
import de.fraunhofer.aisec.cpg.graph.expressions.Block;
import de.fraunhofer.aisec.cpg.graph.expressions.Call;
import de.fraunhofer.aisec.cpg.graph.expressions.Construction;
import de.fraunhofer.aisec.cpg.graph.expressions.Expression;
import de.fraunhofer.aisec.cpg.graph.expressions.IfElse;
import de.fraunhofer.aisec.cpg.graph.expressions.Loop;
import de.fraunhofer.aisec.cpg.graph.expressions.New;
import de.fraunhofer.aisec.cpg.graph.expressions.ProblemExpression;
import de.fraunhofer.aisec.cpg.graph.expressions.UnaryOperator;
import de.fraunhofer.aisec.cpg.helpers.SubgraphWalker;

/**
 * Records dead branches and schedules their removal from the graph. Nothing is removed before the end of the analysis:
 * another execution of the same code may still reach it.
 */
final class DeadCodeRemover {

    private final VisitedLinesRecorder visitedLinesRecorder;
    private final boolean removeDeadCode;

    DeadCodeRemover(@NotNull VisitedLinesRecorder visitedLinesRecorder, boolean removeDeadCode) {
        this.visitedLinesRecorder = visitedLinesRecorder;
        this.removeDeadCode = removeDeadCode;
    }

    /**
     * The condition is always true: the else branch never runs.
     */
    void deadElse(@NotNull IfElse ifStmt) {
        Node deadElse = ifStmt.getElseStatement();
        if (deadElse == null) {
            return;
        }
        visitedLinesRecorder.recordDetectedDeadLines(deadElse);
        scheduleRemoval(deadElse, () -> {
            if (ifStmt.getElseStatement() == deadElse) {
                disconnectEog(deadElse);
                ifStmt.getElseStatementEdge().clear();     // setElseStatement(null) is ignored by the CPG
            }
        });
    }

    /**
     * The condition is always false: the then branch never runs.
     */
    void deadThen(@NotNull IfElse ifStmt) {
        Node deadThen = ifStmt.getThenStatement();
        if (deadThen == null) {
            return;
        }
        visitedLinesRecorder.recordDetectedDeadLines(deadThen);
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

    /**
     * The body of the loop never runs.
     * @param header the expressions evaluated even if the body never runs (initializer, condition, iterable).
     */
    void deadLoop(@NotNull Loop loop, Node... header) {
        visitedLinesRecorder.recordDetectedDeadLines(loop.getStatement());
        scheduleLoopRemoval(loop, header);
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
        if (loop.getStatement() == null || java.util.Arrays.stream(header).anyMatch(DeadCodeRemover::hasSideEffects)) {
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
                    || child instanceof ProblemExpression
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

}
