package de.jplag.java_cpg.ai;

import java.util.Map;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import de.fraunhofer.aisec.cpg.graph.types.PointerType;
import de.fraunhofer.aisec.cpg.graph.types.Type;
import de.jplag.java_cpg.ai.variables.Type.TypeEnum;
import de.jplag.java_cpg.ai.variables.values.IValue;
import de.jplag.java_cpg.ai.variables.values.ReferenceValue;
import de.jplag.java_cpg.ai.variables.values.Value;

/**
 * Questions about the static types of the CPG.
 */
final class Types {

    static final Map<String, String> PRIMITIVE_OF_BOXED = Map.of("Integer", "int", "Long", "long", "Short", "short", "Byte", "byte", "Character",
            "char", "Float", "float", "Double", "double", "Boolean", "boolean");

    private Types() {
    }

    @NotNull
    static String name(@Nullable Type type) {
        return type == null ? "" : ClassHierarchy.withoutGenerics(type.getName().toString());
    }

    /**
     * @return int, long, boolean, ... for a primitive type, null for other types.
     */
    @Nullable
    static String primitiveName(@Nullable Type type) {
        String name = name(type);
        return PRIMITIVE_OF_BOXED.containsValue(name) ? name : null;
    }

    /**
     * @return the primitive type of a boxed type like Integer, null for other types.
     */
    @Nullable
    static String unboxedName(@Nullable Type type) {
        String name = name(type);
        if (name.startsWith("java.lang.")) {
            name = name.substring("java.lang.".length());
        }
        return PRIMITIVE_OF_BOXED.get(name);
    }

    static boolean isString(@Nullable Type type) {
        String name = name(type);
        return name.equals("java.lang.String") || name.equals("String");
    }

    /**
     * @return whether the CPG does not know the type, or it is a type parameter.
     */
    static boolean isUnknown(@Nullable Type type) {
        String name = name(type);
        return name.isEmpty() || name.equals("UNKNOWN") || name.length() <= 2 && name.equals(name.toUpperCase(java.util.Locale.ROOT));
    }

    static boolean isArray(@Nullable Type type) {
        return type instanceof PointerType || name(type).endsWith("]");
    }

    static boolean isVoid(@Nullable Type type) {
        return name(type).equals("void");
    }

    /**
     * @return the type in the domains of the analysis.
     */
    @NotNull
    static de.jplag.java_cpg.ai.variables.Type toDomainType(@Nullable Type type) {
        String primitive = primitiveName(type) != null ? primitiveName(type) : unboxedName(type);
        if (primitive != null) {
            return new de.jplag.java_cpg.ai.variables.Type(domainOf(primitive));
        }
        if (type == null) {
            return new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN);
        }
        try {
            return de.jplag.java_cpg.ai.variables.Type.fromCpgType(type);
        } catch (IllegalArgumentException | AssertionError _) {     // a type the domains do not know
            return new de.jplag.java_cpg.ai.variables.Type(TypeEnum.UNKNOWN);
        }
    }

    @NotNull
    private static TypeEnum domainOf(@NotNull String primitive) {
        return switch (primitive) {
            case "long" -> TypeEnum.LONG;
            case "char" -> TypeEnum.CHAR;
            case "boolean" -> TypeEnum.BOOLEAN;
            case "float", "double" -> TypeEnum.FLOAT;
            default -> TypeEnum.INT;
        };
    }

    @NotNull
    static IValue unknownPrimitive(@NotNull String primitive) {
        return Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(domainOf(primitive)));
    }

    /**
     * @return a value about which only the static type is known.
     */
    @NotNull
    static IValue unknown(@Nullable Type type) {
        String primitive = primitiveName(type);
        if (primitive != null) {
            return unknownPrimitive(primitive);
        }
        if (isString(type)) {
            return Value.valueFactory(new de.jplag.java_cpg.ai.variables.Type(TypeEnum.STRING));
        }
        return unboxedName(type) != null ? ReferenceValue.plainValueOrNull() : ReferenceValue.anything();
    }

    /**
     * @return the value of a field or array element that was not assigned yet.
     */
    @NotNull
    static IValue defaultValue(@Nullable Type type) {
        String primitive = primitiveName(type);
        if (primitive != null) {
            IValue value = unknownPrimitive(primitive);
            value.setInitialValue();
            return value;
        }
        if (isString(type)) {
            return Value.getNewStringValue(null);
        }
        return ReferenceValue.nullReference();
    }

}
