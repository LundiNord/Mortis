package de.jplag.java_cpg.ai.variables.objects;

import java.util.List;
import java.util.Map;

import org.checkerframework.dataflow.qual.Pure;
import org.jetbrains.annotations.NotNull;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.VariableName;
import de.jplag.java_cpg.ai.variables.values.BooleanValue;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Representation of the static java.lang.Boolean class.
 * @author ujiqk
 * @version 1.0
 * @see <a href="https://docs.oracle.com/javase/8/docs/api/java/lang/Boolean.html">Oracle Docs</a>
 */
public class Boolean extends JavaObject implements ISpecialObject {

    private static final java.lang.String PATH = "java.lang";
    private static final java.lang.String NAME = "Boolean";

    /**
     * Representation of the static java.lang.Boolean class.
     */
    public Boolean() {
        super(new Type(Type.TypeEnum.OBJECT, getName().toString()));
    }

    /**
     * @return The variable name representing java.lang.Boolean.
     */
    @NotNull
    @Pure
    public static VariableName getName() {
        return new VariableName(PATH + "." + NAME);
    }

    @Override
    public IValue callMethod(@NotNull java.lang.String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        switch (methodName) {
            case "parseBoolean" -> {
                assert paramVars.size() == 1;
                if (paramVars.getFirst() instanceof IStringValue str && str.getInformation()) {
                    return Value.valueFactory(java.lang.Boolean.parseBoolean(str.getValue()));
                }
                return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
            }
            case "valueOf" -> {     // Boolean valueOf(boolean) || Boolean valueOf(String)
                assert paramVars.size() == 1;
                if (paramVars.getFirst() instanceof BooleanValue bool) {
                    return bool.copy();
                }
                return callMethod("parseBoolean", paramVars, method, expectedType);
            }
            case "toString" -> {    // static String toString(boolean)
                if (paramVars.size() == 1 && paramVars.getFirst() instanceof BooleanValue bool && bool.getInformation()) {
                    return Value.valueFactory(java.lang.Boolean.toString(bool.getValue()));
                }
                return Value.valueFactory(new Type(Type.TypeEnum.STRING));
            }
            case "logicalAnd", "logicalOr", "logicalXor" -> {
                assert paramVars.size() == 2;
                java.lang.String operator = switch (methodName) {
                    case "logicalAnd" -> "&";
                    case "logicalOr" -> "|";
                    default -> "^";
                };
                return paramVars.getFirst().binaryOperation(operator, paramVars.get(1));
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return new Boolean();
    }

    @NotNull
    @Override
    public JavaObject copy(Map<JavaObject, JavaObject> copiedObjects) {
        return copy();
    }

    @Override
    public void merge(@NotNull IValue other) {
        assert other instanceof Boolean;
        // nothing to merge
    }

}
