package io.joshuasalcedo.swaswa.generator;

import io.joshuasalcedo.swaswa.generator.model.TypeScriptComponentModel;
import io.joshuasalcedo.swaswa.generator.model.TypeScriptJavaTranslationOptions;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Typed, declarative mapping rules supplied by the consuming module. The DSL expresses Java API choices that cannot
 * safely be inferred from TypeScript syntax, while the analyzer and source translator remain component agnostic.
 */
public final class TypeScriptJavaMappingDsl {
    private final String basePackage;
    private final String classPrefix;
    private final String defaultExtendsType;
    private final List<String> defaultImports;
    private final Map<String, String> typeMappings;
    private final Map<String, String> propTypeMappings;
    private final Map<ComponentKey, ComponentRule> componentRules;
    private final String declarationKind;
    private final List<String> includedProps;

    private TypeScriptJavaMappingDsl(Builder builder) {
        basePackage = builder.basePackage;
        classPrefix = builder.classPrefix;
        defaultExtendsType = builder.defaultExtendsType;
        defaultImports = List.copyOf(builder.defaultImports);
        typeMappings = Map.copyOf(builder.typeMappings);
        propTypeMappings = Map.copyOf(builder.propTypeMappings);
        componentRules = Map.copyOf(builder.componentRules);
        declarationKind = builder.declarationKind;
        includedProps = List.copyOf(builder.includedProps);
    }

    public static Builder builder(String basePackage) { return new Builder(basePackage); }

    /** Resolves the shared defaults and any exact source/export rule into typed translator options. */
    public TypeScriptJavaTranslationOptions optionsFor(TypeScriptComponentModel component) {
        Objects.requireNonNull(component, "component");
        ComponentRule rule = componentRules.get(new ComponentKey(normalizePath(component.sourceFile()), component.exportName()));
        if (rule == null) rule = componentRules.get(new ComponentKey("*", component.exportName()));
        String typeName = rule != null && rule.typeName != null ? rule.typeName : classPrefix + component.exportName();
        String packageName = rule != null && rule.packageName != null ? rule.packageName : basePackage;
        String extendsType = rule != null && rule.extendsType != null ? rule.extendsType : defaultExtendsType;
        var imports = new LinkedHashSet<>(defaultImports);
        var typeOverrides = new LinkedHashMap<>(typeMappings);
        var propOverrides = new LinkedHashMap<>(propTypeMappings);
        var dependencies = new LinkedHashSet<String>();
        String kind = declarationKind;
        var selectedProps = new LinkedHashSet<>(includedProps);
        if (rule != null) {
            imports.addAll(rule.imports);
            typeOverrides.putAll(rule.typeMappings);
            propOverrides.putAll(rule.propTypeMappings);
            dependencies.addAll(rule.dependencies);
            if (rule.declarationKind != null) kind = rule.declarationKind;
            if (!rule.includedProps.isEmpty()) selectedProps.addAll(rule.includedProps);
        }
        return new TypeScriptJavaTranslationOptions(packageName, typeName, extendsType, List.copyOf(imports),
                typeOverrides, propOverrides, List.copyOf(dependencies), kind, List.copyOf(selectedProps));
    }

    public static final class Builder {
        private final String basePackage;
        private String classPrefix = "";
        private String defaultExtendsType;
        private String declarationKind = "class";
        private final LinkedHashSet<String> defaultImports = new LinkedHashSet<>();
        private final Map<String, String> typeMappings = new LinkedHashMap<>();
        private final Map<String, String> propTypeMappings = new LinkedHashMap<>();
        private final LinkedHashSet<String> includedProps = new LinkedHashSet<>();
        private final Map<ComponentKey, ComponentRule> componentRules = new LinkedHashMap<>();

        private Builder(String basePackage) {
            this.basePackage = requireText(basePackage, "basePackage");
        }

        public Builder classPrefix(String value) { classPrefix = Objects.requireNonNull(value, "classPrefix"); return this; }
        public Builder extendsType(String value) { defaultExtendsType = requireText(value, "extendsType"); return this; }
        public Builder importType(String value) { defaultImports.add(requireText(value, "importType")); return this; }
        public Builder mapType(String typescriptType, String javaType) {
            putUnique(typeMappings, typescriptType, javaType, "TypeScript type mapping"); return this;
        }
        public Builder mapProp(String propName, String javaType) {
            putUnique(propTypeMappings, propName, javaType, "prop type mapping"); return this;
        }
        public Builder declarationKind(String value) { declarationKind = validateDeclarationKind(value); return this; }
        public Builder includeProps(String... values) { addNames(includedProps, values); return this; }

        /** Adds a rule for an exact analyzed source path and exported component name. */
        public ComponentBuilder component(String sourceFile, String exportName) {
            ComponentKey key = new ComponentKey(normalizePath(requireText(sourceFile, "sourceFile")), requireText(exportName, "exportName"));
            return new ComponentBuilder(this, key);
        }

        /** Adds an export-name rule that applies only when that name is unique in the analyzed project. */
        public ComponentBuilder component(String exportName) {
            return new ComponentBuilder(this, new ComponentKey("*", requireText(exportName, "exportName")));
        }

        public TypeScriptJavaMappingDsl build() { return new TypeScriptJavaMappingDsl(this); }

        private void register(ComponentKey key, ComponentRule rule) {
            if (componentRules.putIfAbsent(key, rule) != null) throw new IllegalArgumentException("Duplicate component mapping: " + key);
        }
    }

    public static final class ComponentBuilder {
        private final Builder owner;
        private final ComponentKey key;
        private String packageName;
        private String typeName;
        private String extendsType;
        private String declarationKind;
        private final LinkedHashSet<String> imports = new LinkedHashSet<>();
        private final Map<String, String> typeMappings = new LinkedHashMap<>();
        private final Map<String, String> propTypeMappings = new LinkedHashMap<>();
        private final LinkedHashSet<String> includedProps = new LinkedHashSet<>();
        private final LinkedHashSet<String> dependencies = new LinkedHashSet<>();
        private boolean registered;

        private ComponentBuilder(Builder owner, ComponentKey key) { this.owner = owner; this.key = key; }
        public ComponentBuilder packageName(String value) { packageName = requireText(value, "packageName"); return this; }
        public ComponentBuilder typeName(String value) { typeName = requireText(value, "typeName"); return this; }
        public ComponentBuilder extendsType(String value) { extendsType = requireText(value, "extendsType"); return this; }
        public ComponentBuilder importType(String value) { imports.add(requireText(value, "importType")); return this; }
        public ComponentBuilder mapType(String typescriptType, String javaType) {
            putUnique(typeMappings, typescriptType, javaType, "component TypeScript type mapping"); return this;
        }
        public ComponentBuilder mapProp(String propName, String javaType) {
            putUnique(propTypeMappings, propName, javaType, "component prop type mapping"); return this;
        }
        public ComponentBuilder declarationKind(String value) { declarationKind = validateDeclarationKind(value); return this; }
        public ComponentBuilder includeProps(String... values) { addNames(includedProps, values); return this; }
        public ComponentBuilder dependsOn(String qualifiedJavaType) {
            dependencies.add(requireText(qualifiedJavaType, "qualifiedJavaType")); return this;
        }
        public Builder done() {
            if (registered) throw new IllegalStateException("Component mapping was already registered: " + key);
            owner.register(key, new ComponentRule(packageName, typeName, extendsType, List.copyOf(imports),
                    Map.copyOf(typeMappings), Map.copyOf(propTypeMappings), List.copyOf(dependencies),
                    declarationKind, List.copyOf(includedProps)));
            registered = true;
            return owner;
        }
    }

    private static void putUnique(Map<String, String> mappings, String source, String target, String label) {
        String key = requireText(source, label + " source");
        String value = requireText(target, label + " target");
        String previous = mappings.putIfAbsent(key, value);
        if (previous != null && !previous.equals(value)) throw new IllegalArgumentException(label + " for " + key + " was already set to " + previous);
    }

    private static String requireText(String value, String label) {
        Objects.requireNonNull(value, label);
        if (value.isBlank()) throw new IllegalArgumentException(label + " must not be blank");
        return value;
    }

    private static String normalizePath(String value) { return value.replace('\\', '/'); }
    private static String validateDeclarationKind(String value) {
        if (!List.of("class", "interface").contains(value)) throw new IllegalArgumentException("Unsupported Java declaration kind: " + value);
        return value;
    }
    private static void addNames(LinkedHashSet<String> target, String... values) {
        for (String value : values) target.add(requireText(value, "propName"));
    }

    private record ComponentKey(String sourceFile, String exportName) {}
    private record ComponentRule(String packageName, String typeName, String extendsType, List<String> imports,
            Map<String, String> typeMappings, Map<String, String> propTypeMappings, List<String> dependencies,
            String declarationKind, List<String> includedProps) {}
}
