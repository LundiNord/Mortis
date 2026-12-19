package de.jplag.java_cpg.ai.variables;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The variables an analysis exports.
 * @author ujiqk
 * @version 1.0
 */
public class VariableStore {

    private final Scope variables = new Scope();

    /**
     * @param variable the variable to add; replaces a variable of the same name.
     */
    public void addVariable(@NotNull Variable variable) {
        variables.addVariable(variable);
    }

    /**
     * @param name the name of the variable.
     * @return the variable, null if it does not exist.
     */
    @Nullable
    public Variable getVariable(@NotNull String name) {
        return variables.getVariable(new VariableName(name));
    }

}
