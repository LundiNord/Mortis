package de.jplag.java_cpg.ai.variables.objects;

import java.util.List;
import java.util.Map;

import org.checkerframework.dataflow.qual.Pure;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.declarations.Method;
import de.jplag.java_cpg.ai.variables.Type;
import de.jplag.java_cpg.ai.variables.VariableName;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.JavaObject;
import de.jplag.java_cpg.ai.variables.values.Value;
import de.jplag.java_cpg.ai.variables.values.chars.ICharValue;
import de.jplag.java_cpg.ai.variables.values.numbers.INumberValue;

/**
 * Representation of the static java.lang.Character class.
 * @author ujiqk
 * @version 1.0
 */
public class Character extends JavaObject implements ISpecialObject {

    private static final java.lang.String PATH = "java.lang";
    private static final java.lang.String NAME = "Character";

    /**
     * Representation of the static java.lang.Character class.
     */
    public Character() {
        super(new Type(Type.TypeEnum.OBJECT, getName().toString()));
    }

    /**
     * @return The variable name representing java.lang.Character.
     */
    @NotNull
    @Pure
    public static VariableName getName() {
        return new VariableName(PATH + "." + NAME);
    }

    /**
     * @param value a char or int (code point) argument.
     * @return the exact code point, or null if unknown.
     */
    @Nullable
    private static java.lang.Integer knownCodePoint(@NotNull IValue value) {
        if (value instanceof ICharValue character && character.getInformation()) {
            return (int) character.getValue();
        }
        if (value instanceof INumberValue number && number.getInformation()) {
            return (int) number.getValue();
        }
        return null;
    }

    @Override
    public IValue callMethod(@NotNull java.lang.String methodName, List<IValue> paramVars, Method method, @NotNull Type expectedType) {
        java.lang.Integer c = paramVars == null || paramVars.isEmpty() ? null : knownCodePoint(paramVars.getFirst());
        switch (methodName) {
            case "isDigit", "isLetter", "isLetterOrDigit", "isAlphabetic", "isUpperCase", "isLowerCase", "isWhitespace", "isSpaceChar" -> {
                if (c == null) {
                    return Value.valueFactory(new Type(Type.TypeEnum.BOOLEAN));
                }
                return Value.valueFactory(switch (methodName) {
                    case "isDigit" -> java.lang.Character.isDigit(c);
                    case "isLetter" -> java.lang.Character.isLetter(c);
                    case "isLetterOrDigit" -> java.lang.Character.isLetterOrDigit(c);
                    case "isAlphabetic" -> java.lang.Character.isAlphabetic(c);
                    case "isUpperCase" -> java.lang.Character.isUpperCase(c);
                    case "isLowerCase" -> java.lang.Character.isLowerCase(c);
                    case "isWhitespace" -> java.lang.Character.isWhitespace(c);
                    default -> java.lang.Character.isSpaceChar(c);
                });
            }
            case "toUpperCase", "toLowerCase" -> {
                boolean charArgument = paramVars.getFirst() instanceof ICharValue;
                if (c == null) {
                    return Value.valueFactory(new Type(charArgument ? Type.TypeEnum.CHAR : Type.TypeEnum.INT));
                }
                int result = methodName.equals("toUpperCase") ? java.lang.Character.toUpperCase(c) : java.lang.Character.toLowerCase(c);
                return charArgument ? Value.valueFactory((char) result) : Value.valueFactory(result);
            }
            case "getNumericValue" -> {
                return c == null ? Value.valueFactory(new Type(Type.TypeEnum.INT)) : Value.valueFactory(java.lang.Character.getNumericValue(c));
            }
            case "digit" -> {   // int digit(char ch, int radix)
                java.lang.Integer radix = paramVars.size() == 2 ? knownCodePoint(paramVars.get(1)) : null;
                if (c == null || radix == null) {
                    return Value.valueFactory(new Type(Type.TypeEnum.INT));
                }
                return Value.valueFactory(java.lang.Character.digit(c, radix));
            }
            case "valueOf" -> {
                return c == null ? Value.valueFactory(new Type(Type.TypeEnum.CHAR)) : Value.valueFactory((char) (int) c);
            }
            case "toString" -> {
                return c == null ? Value.valueFactory(new Type(Type.TypeEnum.STRING)) : Value.valueFactory(java.lang.String.valueOf((char) (int) c));
            }
            case "compare" -> {
                java.lang.Integer other = paramVars.size() == 2 ? knownCodePoint(paramVars.get(1)) : null;
                if (c == null || other == null) {
                    return Value.valueFactory(new Type(Type.TypeEnum.INT));
                }
                return Value.valueFactory(java.lang.Character.compare((char) (int) c, (char) (int) other));
            }
            default -> {
                return Value.valueFactory(expectedType);
            }
        }
    }

    @Override
    public IValue accessField(@NotNull java.lang.String fieldName, @NotNull Type expectedType) {
        return switch (fieldName) {
            case "MAX_VALUE" -> Value.valueFactory(java.lang.Character.MAX_VALUE);
            case "MIN_VALUE" -> Value.valueFactory(java.lang.Character.MIN_VALUE);
            default -> Value.valueFactory(expectedType);
        };
    }

    @NotNull
    @Override
    public JavaObject copy() {
        return new Character();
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
