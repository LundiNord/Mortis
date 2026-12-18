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
import de.jplag.java_cpg.ai.variables.values.numbers.ILongNumber;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;
import de.jplag.java_cpg.ai.variables.values.string.IStringValue;

/**
 * Representation of the static java.lang.Long class.
 * @author ujiqk
 * @version 1.0
 */
public class Long extends JavaObject implements ISpecialObject {

    private static final java.lang.String PATH = "java.lang";
    private static final java.lang.String NAME = "Long";

    /**
     * Representation of the static java.lang.Long class.
     */
    public Long() {
        super(new Type(Type.TypeEnum.OBJECT, getName().toString()));
    }

    /**
     * @return The variable name representing java.lang.Long.
     */
    @NotNull
    @Pure
    public static VariableName getName() {
        return new VariableName(PATH + "." + NAME);
    }

    @Override
    public IValue callMethod(@NotNull java.lang.String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        switch (methodName) {
            case "parseLong", "valueOf" -> {
                IValue value = paramVars.getFirst();
                if (value instanceof IStringValue str) {
                    if (str.getInformation() && paramVars.size() == 1) {
                        try {
                            return Value.getNewLongValue(java.lang.Long.parseLong(str.getValue()));
                        } catch (NumberFormatException e) {
                            // Java throws: the result is never used
                        }
                    }
                    return Value.getNewLongValue();
                }
                return Value.convertToPrimitive(value, "long");
            }
            case "max", "min", "sum", "compare" -> {
                assert paramVars.size() == 2;
                IValue first = Value.convertToPrimitive(paramVars.get(0), "long");
                IValue second = Value.convertToPrimitive(paramVars.get(1), "long");
                return first.binaryOperation(switch (methodName) {
                    case "sum" -> "+";
                    case "compare" -> "compareTo";
                    default -> methodName;
                }, second);
            }
            case "abs" -> {
                return Value.convertToPrimitive(paramVars.getFirst(), "long").unaryOperation("abs");
            }
            case "signum" -> {
                if (Value.convertToPrimitive(paramVars.getFirst(), "long") instanceof ILongNumber number && number.getInformation()) {
                    return Value.valueFactory(java.lang.Long.signum(number.getLongValue()));
                }
                return Value.valueFactory(new Type(Type.TypeEnum.INT));
            }
            case "toString" -> {
                if (paramVars.size() == 1 && Value.convertToPrimitive(paramVars.getFirst(), "long") instanceof INumberValue number
                        && number.getInformation()) {
                    return Value.valueFactory(Value.numberToJavaString(number));
                }
                return Value.valueFactory(new Type(Type.TypeEnum.STRING));
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public IValue accessField(@NotNull java.lang.String fieldName, @NotNull Type expectedType) {
        return switch (fieldName) {
            case "MAX_VALUE" -> (Value) Value.getNewLongValue(java.lang.Long.MAX_VALUE);
            case "MIN_VALUE" -> (Value) Value.getNewLongValue(java.lang.Long.MIN_VALUE);
            case "SIZE" -> Value.valueFactory(java.lang.Long.SIZE);
            case "BYTES" -> Value.valueFactory(java.lang.Long.BYTES);
            default -> Value.valueFactory(expectedType);
        };
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return new Long();
    }

    @NotNull
    @Override
    public JavaObject copy(Map<JavaObject, JavaObject> copiedObjects) {
        return copy();
    }

    @Override
    public void merge(@NotNull IValue other) {
        // Nothing to merge
    }

}
