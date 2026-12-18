package de.jplag.java_cpg.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.jplag.java_cpg.ai.variables.VariableStore;

/**
 * The try statements whose try block is being walked, shared by all interpretations of one analysis. At every point
 * where an exception can be thrown, each of them keeps the state of its variables: its catch clauses start with the
 * join of these states, and do not run if no such point is reached. Exception types are not modeled.
 * @author ujiqk
 * @version 1.0
 */
public class ExceptionTracker {

    private final List<TryContext> activeTries = new ArrayList<>();
    private int walkedMethodBodies;

    /**
     * A try statement whose try block is being walked.
     */
    public static final class TryContext {
        private final Supplier<VariableStore> store;
        private final int scopeIndex;
        private final int frameStart;
        private VariableStore exceptionState;

        private TryContext(@NotNull Supplier<VariableStore> store, int scopeIndex, int frameStart) {
            this.store = store;
            this.scopeIndex = scopeIndex;
            this.frameStart = frameStart;
        }

        /**
         * @return the join of the states at the points where an exception can be thrown in the try block, null if there is no
         * such point.
         */
        @Nullable
        public VariableStore getExceptionState() {
            return exceptionState;
        }
    }

    /**
     * Starts tracking the try block of a try statement.
     * @param store the current variables of the interpretation that walks the try statement, read at every exception point.
     * @param scopeIndex the scope of the try statement: deeper scopes (of the try block and of called methods) are left
     * out.
     * @param frameStart the frame of the method that contains the try statement.
     * @return the context, to pass to {@link #exit(TryContext)}.
     */
    @NotNull
    public TryContext enter(@NotNull Supplier<VariableStore> store, int scopeIndex, int frameStart) {
        TryContext context = new TryContext(store, scopeIndex, frameStart);
        activeTries.add(context);
        return context;
    }

    /**
     * Ends tracking the try block: exceptions in the catch clauses and the finally block belong to enclosing try
     * statements.
     * @param context the context {@link #enter} returned.
     */
    public void exit(@NotNull TryContext context) {
        activeTries.remove(context);
    }

    /**
     * An exception can be thrown here: every active try statement keeps the current state of its variables. An exception
     * that the innermost try statement does not catch reaches the enclosing ones.
     */
    public void exceptionPoint() {
        for (TryContext context : activeTries) {
            VariableStore snapshot = context.store.get().snapshotAt(context.scopeIndex, context.frameStart);
            if (context.exceptionState == null) {
                context.exceptionState = snapshot;
            } else {
                context.exceptionState.merge(snapshot);
            }
        }
    }

    /**
     * Takes the states for an exception point now, to commit them later with {@link #commit(List)}: a call that throws does
     * not change its receiver, but whether it can throw is known after the call.
     * @return the states of the active try statements, empty if none is active.
     */
    @NotNull
    public List<VariableStore> prepareExceptionPoint() {
        List<VariableStore> snapshots = new ArrayList<>();
        for (TryContext context : activeTries) {
            snapshots.add(context.store.get().snapshotAt(context.scopeIndex, context.frameStart));
        }
        return snapshots;
    }

    /**
     * Adds the states taken by {@link #prepareExceptionPoint()} to the try statements that are still active.
     * @param snapshots the prepared states, in the order of the active try statements when they were taken.
     */
    public void commit(@NotNull List<VariableStore> snapshots) {
        for (int i = 0; i < snapshots.size() && i < activeTries.size(); i++) {
            TryContext context = activeTries.get(i);
            if (context.exceptionState == null) {
                context.exceptionState = snapshots.get(i);
            } else {
                context.exceptionState.merge(snapshots.get(i));
            }
        }
    }

    /**
     * @return whether a try block is being walked.
     */
    public boolean isTracking() {
        return !activeTries.isEmpty();
    }

    /**
     * Counts a method or constructor body that is walked: a call that walks no body is a call of code that is not analyzed,
     * which can throw.
     */
    public void methodBodyWalked() {
        walkedMethodBodies++;
    }

    /**
     * @return the number of method and constructor bodies walked so far.
     */
    public int getWalkedMethodBodies() {
        return walkedMethodBodies;
    }

}
