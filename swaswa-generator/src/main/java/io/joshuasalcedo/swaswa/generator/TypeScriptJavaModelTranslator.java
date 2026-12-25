package io.joshuasalcedo.swaswa.generator;

import io.joshuasalcedo.swaswa.generator.model.JavaClassModel;
import io.joshuasalcedo.swaswa.generator.model.JavaEnumConstantModel;
import io.joshuasalcedo.swaswa.generator.model.JavaFieldModel;
import io.joshuasalcedo.swaswa.generator.model.JavaMethodModel;
import io.joshuasalcedo.swaswa.generator.model.JavaParameterModel;
import io.joshuasalcedo.swaswa.generator.model.JavaSourcePlan;
import io.joshuasalcedo.swaswa.generator.model.JavaSourceUnit;
import io.joshuasalcedo.swaswa.generator.model.JavaTypeModel;
import io.joshuasalcedo.swaswa.generator.model.TypeScriptAnalysisModel;
import io.joshuasalcedo.swaswa.generator.model.TypeScriptComponentModel;
import io.joshuasalcedo.swaswa.generator.model.TypeScriptJavaTranslationOptions;
import io.joshuasalcedo.swaswa.generator.model.TypeScriptPropModel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Translates the supported, typed TS component contract into the shared Java source models. */
public final class TypeScriptJavaModelTranslator {
    private static final Set<String> JAVA_KEYWORDS = Set.of("abstract", "assert", "boolean", "break", "byte", "case",
            "catch", "char", "class", "const", "continue", "default", "do", "double", "else", "enum", "exports",
            "extends", "final", "finally", "float", "for", "if", "implements", "import", "instanceof", "int",
            "interface", "long", "module", "native", "new", "open", "opens", "package", "permits", "private",
            "protected", "provides", "public", "record", "requires", "return", "sealed", "short", "static",
            "strictfp", "super", "switch", "synchronized", "this", "throw", "throws", "to", "transient", "transitive",
            "try", "uses", "var", "void", "volatile", "when", "while", "with", "yield", "true", "false", "null");
    private static final Pattern JAVA_TYPE = Pattern.compile("(?:[A-Za-z_$][A-Za-z0-9_$]*\\.)*[A-Za-z_$][A-Za-z0-9_$]*(?:<.*>)?(?:\\[\\])?");

    /** Translates all analyzed components. Naming and dependency decisions remain with the consumer. */
    public JavaSourcePlan translate(TypeScriptAnalysisModel analysis,
            Function<TypeScriptComponentModel, TypeScriptJavaTranslationOptions> optionsFor) {
        Objects.requireNonNull(analysis, "analysis");
        Objects.requireNonNull(optionsFor, "optionsFor");
        var errors = analysis.diagnostics().stream().filter(item -> "Error".equals(item.category())).toList();
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("TypeScript analysis contains compiler errors: " + errors.stream()
                    .map(item -> item.sourceFile() + (item.line() == null ? "" : ":" + item.line()) + " TS" + item.code() + " " + item.message())
                    .reduce((left, right) -> left + System.lineSeparator() + right).orElse("unknown compiler error"));
        }
        var units = analysis.components().stream()
                .map(component -> {
                    var options = Objects.requireNonNull(optionsFor.apply(component), "translation options");
                    return new JavaSourceUnit(translate(component, options), options.dependencies());
                })
                .sorted(Comparator.comparing(JavaSourceUnit::qualifiedName))
                .toList();
        return new JavaSourcePlan(units);
    }

    /** Translates one TypeScript component to the shared Java class model. */
    public JavaClassModel translate(TypeScriptComponentModel component, TypeScriptJavaTranslationOptions options) {
        Objects.requireNonNull(component, "component");
        Objects.requireNonNull(options, "options");
        if (!options.typeName().matches("[A-Za-z_$][A-Za-z0-9_$]*")) {
            throw new IllegalArgumentException("Invalid Java type name for " + component.exportName() + ": " + options.typeName());
        }
        if (!Set.of("class", "interface").contains(options.declarationKind())) {
            throw new IllegalArgumentException("Unsupported Java declaration kind: " + options.declarationKind());
        }

        Set<String> selectedPropNames = Set.copyOf(options.includedProps());
        if (!selectedPropNames.isEmpty()) {
            Set<String> available = component.props().stream().map(TypeScriptPropModel::name).collect(java.util.stream.Collectors.toSet());
            List<String> missing = selectedPropNames.stream().filter(name -> !available.contains(name)).sorted().toList();
            if (!missing.isEmpty()) throw new IllegalArgumentException("Configured props are absent from TypeScript component "
                    + component.exportName() + ": " + String.join(", ", missing));
        }

        var fields = new ArrayList<JavaFieldModel>();
        var methods = new ArrayList<JavaMethodModel>();
        var nestedTypes = new LinkedHashMap<String, JavaTypeModel>();
        var imports = new LinkedHashSet<>(options.imports());
        var fieldNames = new LinkedHashSet<String>();
        var methodNames = new LinkedHashSet<>(Set.of("getClass", "hashCode", "equals", "toString", "wait", "notify", "notifyAll"));
        for (TypeScriptPropModel prop : component.props().stream()
                .filter(value -> selectedPropNames.isEmpty() || selectedPropNames.contains(value.name())).toList()) {
            ResolvedType resolved = resolveType(component, prop, options);
            String fieldName = javaIdentifier(prop.name());
            if (!fieldNames.add(fieldName)) throw new IllegalArgumentException("Props collide after Java naming in " + component.exportName() + ": " + prop.name());
            String fieldType = prop.optional() ? boxed(resolved.javaType()) : resolved.javaType();
            String getter = getterName(fieldName, fieldType);
            String setter = "set" + capitalize(fieldName);
            if (!methodNames.add(getter) || ("class".equals(options.declarationKind()) && !methodNames.add(setter))) {
                throw new IllegalArgumentException("Generated accessor names collide with Java Object or another prop in "
                        + component.exportName() + ": " + prop.name());
            }

            imports.addAll(resolved.imports());
            if (resolved.enumType() != null) {
                JavaTypeModel previous = nestedTypes.putIfAbsent(resolved.enumType().name(), resolved.enumType());
                if (previous != null && !previous.equals(resolved.enumType())) {
                    throw new IllegalArgumentException("Different string unions map to the same nested enum "
                            + resolved.enumType().name() + " in " + component.exportName() + "; provide an explicit type mapping.");
                }
            }
            if ("class".equals(options.declarationKind())) {
                fields.add(new JavaFieldModel("private", fieldType, fieldName, null));
                methods.add(new JavaMethodModel("public", fieldType, getter, List.of(), List.of(), List.of("return this." + fieldName + ";")));
                methods.add(new JavaMethodModel("public", "void", setter, List.of(new JavaParameterModel(fieldType, fieldName)),
                        List.of(), List.of("this." + fieldName + " = " + fieldName + ";")));
            } else {
                methods.add(new JavaMethodModel("public", fieldType, getter, List.of(), List.of(), List.of()));
            }
        }

        var constructors = "class".equals(options.declarationKind())
                ? List.of(new io.joshuasalcedo.swaswa.generator.model.JavaConstructorModel("public", options.typeName(), List.of(), List.of()))
                : List.<io.joshuasalcedo.swaswa.generator.model.JavaConstructorModel>of();
        JavaTypeModel type = new JavaTypeModel(options.declarationKind(), "public", options.typeName(),
                "Generated Java model for TypeScript component " + component.exportName() + ".",
                options.extendsType(), List.of(), List.of(), fields, constructors, methods,
                nestedTypes.values().stream().toList());
        List<String> stableImports = imports.stream().filter(value -> !value.isBlank()).sorted().toList();
        String sourceComment = "// Generated from " + component.sourceFile() + " by the generic TypeScript-to-Java model translator.";
        return new JavaClassModel(sourceComment, options.packageName(), stableImports, type);
    }

    private static ResolvedType resolveType(TypeScriptComponentModel component, TypeScriptPropModel prop,
            TypeScriptJavaTranslationOptions options) {
        String sourceType = normalize(prop.type());
        String explicit = options.propTypeMappings().get(prop.name());
        if (explicit == null) explicit = options.typeMappings().get(sourceType);
        if (explicit != null) return mapped(explicit);
        List<String> union = splitUnion(sourceType).stream().filter(part -> !part.equals("undefined") && !part.equals("null")).toList();
        if (union.isEmpty()) throw unsupported(component, prop, sourceType);
        if (union.size() > 1 && union.stream().allMatch(TypeScriptJavaModelTranslator::isStringLiteral)) {
            String enumName = capitalize(javaIdentifier(prop.name()));
            List<String> values = union.stream().map(TypeScriptJavaModelTranslator::unquote).toList();
            JavaTypeModel enumType = stringEnum(enumName, values);
            return new ResolvedType(enumName, List.of(), enumType);
        }
        if (union.size() > 1 && Set.of("true", "false").containsAll(union)) {
            return new ResolvedType("boolean", List.of(), null);
        }
        if (union.size() > 1) throw unsupported(component, prop, sourceType);
        String value = union.getFirst();
        return switch (value) {
            case "string", "String" -> new ResolvedType("String", List.of(), null);
            case "number", "Number" -> new ResolvedType("double", List.of(), null);
            case "boolean", "Boolean", "true", "false" -> new ResolvedType("boolean", List.of(), null);
            case "bigint" -> new ResolvedType("BigInteger", List.of("java.math.BigInteger"), null);
            default -> isStringLiteral(value) ? new ResolvedType("String", List.of(), null)
                    : value.matches("-?[0-9]+(?:\\.[0-9]+)?") ? new ResolvedType("double", List.of(), null)
                    : resolveCollectionOrFail(component, prop, options, value);
        };
    }

    private static ResolvedType resolveCollectionOrFail(TypeScriptComponentModel component, TypeScriptPropModel prop,
            TypeScriptJavaTranslationOptions options, String value) {
        String elementType = null;
        if (value.endsWith("[]")) elementType = value.substring(0, value.length() - 2).trim();
        else if (value.startsWith("Array<") && value.endsWith(">")) elementType = value.substring(6, value.length() - 1).trim();
        else if (value.startsWith("ReadonlyArray<") && value.endsWith(">")) elementType = value.substring(14, value.length() - 1).trim();
        if (elementType == null) throw unsupported(component, prop, value);
        TypeScriptPropModel item = new TypeScriptPropModel(prop.name(), elementType, false, null);
        ResolvedType element = resolveType(component, item, options);
        if (element.enumType() != null) throw unsupported(component, prop, value + " (collections of generated inline unions need a named TS type mapping)");
        var imports = new ArrayList<>(element.imports());
        imports.add("java.util.List");
        return new ResolvedType("List<" + boxed(element.javaType()) + ">", imports, null);
    }

    private static ResolvedType mapped(String javaType) {
        if (!JAVA_TYPE.matcher(javaType).matches()) throw new IllegalArgumentException("Invalid Java type mapping: " + javaType);
        int genericStart = javaType.indexOf('<');
        String rawType = genericStart < 0 ? javaType : javaType.substring(0, genericStart);
        String importName = rawType.contains(".") && !rawType.startsWith("java.lang.") ? rawType : null;
        String simpleType = rawType.substring(rawType.lastIndexOf('.') + 1) + (genericStart < 0 ? "" : javaType.substring(genericStart));
        return new ResolvedType(simpleType, importName == null ? List.of() : List.of(importName), null);
    }

    private static JavaTypeModel stringEnum(String name, List<String> values) {
        Map<String, Integer> occurrences = new HashMap<>();
        List<JavaEnumConstantModel> constants = values.stream().map(value -> {
            String constant = enumConstant(value);
            int count = occurrences.merge(constant, 1, Integer::sum);
            return new JavaEnumConstantModel(count == 1 ? constant : constant + "_" + count, List.of(quote(value)));
        }).toList();
        return new JavaTypeModel("enum", "public static", name, "Values translated from the TypeScript string union.", null,
                List.of(), constants, List.of(new JavaFieldModel("private final", "String", "value", null)),
                List.of(new io.joshuasalcedo.swaswa.generator.model.JavaConstructorModel("", name,
                        List.of(new JavaParameterModel("String", "value")), List.of("this.value = value;"))),
                List.of(new JavaMethodModel("public", "String", "value", List.of(), List.of(), List.of("return value;"))), List.of());
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }

    private static String enumConstant(String value) {
        String result = value.replaceAll("([a-z0-9])([A-Z])", "$1_$2").replaceAll("[^A-Za-z0-9]+", "_")
                .replaceAll("^_+|_+$", "").toUpperCase(Locale.ROOT);
        if (result.isEmpty()) result = "EMPTY";
        if (Character.isDigit(result.charAt(0))) result = "_" + result;
        return result;
    }

    private static List<String> splitUnion(String type) {
        var parts = new ArrayList<String>();
        int depth = 0;
        char quote = 0;
        boolean escaped = false;
        int start = 0;
        for (int index = 0; index < type.length(); index++) {
            char current = type.charAt(index);
            if (quote != 0) {
                if (escaped) escaped = false;
                else if (current == '\\') escaped = true;
                else if (current == quote) quote = 0;
                continue;
            }
            if (current == '\'' || current == '"' || current == '`') { quote = current; continue; }
            if (current == '<' || current == '(' || current == '[' || current == '{') depth++;
            if (current == '>' || current == ')' || current == ']' || current == '}') depth--;
            if (current == '|' && depth == 0) {
                parts.add(type.substring(start, index).trim());
                start = index + 1;
            }
        }
        parts.add(type.substring(start).trim());
        return parts;
    }

    private static String normalize(String type) { return type == null ? "" : type.trim(); }
    private static boolean isStringLiteral(String value) { return value.length() >= 2 && "\"'`".indexOf(value.charAt(0)) >= 0 && value.charAt(0) == value.charAt(value.length() - 1); }
    private static String unquote(String value) { return value.substring(1, value.length() - 1); }
    private static String javaIdentifier(String value) {
        String result = value.replaceAll("[^A-Za-z0-9_$]", "_");
        if (result.isEmpty() || !Character.isJavaIdentifierStart(result.charAt(0))) result = "_" + result;
        return JAVA_KEYWORDS.contains(result) ? result + "_" : result;
    }
    private static String capitalize(String value) { return value.isEmpty() ? value : Character.toUpperCase(value.charAt(0)) + value.substring(1); }
    private static String getterName(String field, String type) {
        return "boolean".equals(type) ? "is" + capitalize(field) : "get" + capitalize(field);
    }
    private static String boxed(String type) {
        return switch (type) { case "boolean" -> "Boolean"; case "byte" -> "Byte"; case "short" -> "Short";
            case "int" -> "Integer"; case "long" -> "Long"; case "float" -> "Float"; case "double" -> "Double"; case "char" -> "Character";
            default -> type; };
    }
    private static IllegalArgumentException unsupported(TypeScriptComponentModel component, TypeScriptPropModel prop, String type) {
        return new IllegalArgumentException("Cannot safely translate TypeScript prop " + component.exportName() + "." + prop.name()
                + " of type '" + type + "'; add an explicit type mapping or a dedicated consumer adapter.");
    }

    private record ResolvedType(String javaType, List<String> imports, JavaTypeModel enumType) {}
}
