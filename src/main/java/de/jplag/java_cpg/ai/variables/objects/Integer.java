package de.jplag.java_cpg.ai.variables.objects;

import java.util.List;
import java.util.Map;

import org.checkerframework.dataflow.qual.Pure;
import org.jetbrains.annotations.NotNull;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.VariableName;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.VoidValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Representation of the static java.lang.Integer class.
 * @author ujiqk
 * @version 1.0
 * @see <a href="https://docs.oracle.com/javase/8/docs/api/java/lang/Integer.html">Oracle Docs</a>
 */
public class Integer extends JavaObject implements ISpecialObject {

    private static final java.lang.String PATH = "java.lang";
    private static final java.lang.String NAME = "Integer";

    /**
     * Representation of the static java.lang.Integer class.
     */
    public Integer() {
        super(new Type(Type.TypeEnum.OBJECT, getName().toString()));
    }

    /**
     * @return The variable name representing java.lang.Integer.
     */
    @NotNull
    @Pure
    public static VariableName getName() {
        return new VariableName(PATH + "." + NAME);
    }

    @Override
    public IValue callMethod(@NotNull java.lang.String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        switch (methodName) {
            case "parseInt", "valueOf" -> {
                IValue value = paramVars.getFirst();
                if (paramVars.size() == 2) {    // with radix
                    if (value instanceof IStringValue str && str.getInformation() && paramVars.get(1) instanceof INumberValue radix
                            && radix.getInformation()) {
                        try {
                            return Value.valueFactory(java.lang.Integer.parseInt(str.getValue(), (int) radix.getValue()));
                        } catch (NumberFormatException e) {
                            // Java throws: the result is never used
                        }
                    }
                    return Value.valueFactory(new Type(Type.TypeEnum.INT));
                }
                switch (value) {
                    case IStringValue str -> {
                        return str.callMethod("parseInt", paramVars, null, expectedType);
                    }
                    case VoidValue _ -> {
                        return Value.valueFactory(new Type(Type.TypeEnum.INT));
                    }
                    default -> {
                        // Integer.valueOf(int) or Integer.valueOf(char): the int value
                        return Value.convertToPrimitive(value, "int");
                    }
                }
            }
            case "max", "min", "sum", "compare" -> {
                assert paramVars.size() == 2;
                IValue first = Value.convertToPrimitive(paramVars.get(0), "int");
                IValue second = Value.convertToPrimitive(paramVars.get(1), "int");
                return first.binaryOperation(switch (methodName) {
                    case "sum" -> "+";
                    case "compare" -> "compareTo";
                    default -> methodName;
                }, second);
            }
            case "abs", "signum" -> {
                assert paramVars.size() == 1;
                IValue value = Value.convertToPrimitive(paramVars.getFirst(), "int");
                if (methodName.equals("abs")) {
                    return value.unaryOperation("abs");
                }
                if (value instanceof INumberValue number && number.getInformation()) {
                    return Value.valueFactory(java.lang.Integer.signum((int) number.getValue()));
                }
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "toString" -> {
                if (paramVars.size() == 2) {    // with radix
                    return Value.valueFactory(new Type(Type.TypeEnum.STRING));
                }
                assert paramVars.size() == 1 : "toString method of Integer expects exactly one parameter but got " + paramVars.size();
                IValue value = paramVars.getFirst();
                switch (value) {
                    case INumberValue intValue -> {
                        if (intValue.getInformation()) {
                            return Value.valueFactory(java.lang.Integer.toString((int) intValue.getValue()));
                        } else {
                            return Value.valueFactory(new Type(Type.TypeEnum.STRING));
                        }
                    }
                    case VoidValue _ -> {
                        return Value.valueFactory(new Type(Type.TypeEnum.STRING));
                    }
                    default -> {
                        return Value.valueFactory(new Type(Type.TypeEnum.STRING));
                    }
                }
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public IValue accessField(@NotNull java.lang.String fieldName, @NotNull Type expectedType) {
        return switch (fieldName) {
            case "MAX_VALUE" -> Value.valueFactory(java.lang.Integer.MAX_VALUE);
            case "MIN_VALUE" -> Value.valueFactory(java.lang.Integer.MIN_VALUE);
            case "SIZE" -> Value.valueFactory(java.lang.Integer.SIZE);
            case "BYTES" -> Value.valueFactory(java.lang.Integer.BYTES);
            default -> Value.valueFactory(expectedType);
        };
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return new Integer();
    }

    @NotNull
    @Override
    public JavaObject copy(Map<JavaObject, JavaObject> copiedObjects) {
        return copy();
    }

    @Override
    public void merge(@NotNull IValue other) {
        // Nothing to merge
        assert other instanceof Integer;
    }

}
