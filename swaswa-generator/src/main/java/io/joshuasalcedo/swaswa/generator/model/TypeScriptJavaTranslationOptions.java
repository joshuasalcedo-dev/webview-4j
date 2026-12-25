package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Consumer-owned Java naming, inheritance, imports, and explicit TypeScript type mappings. */
public record TypeScriptJavaTranslationOptions(String packageName, String typeName, String extendsType,
        List<String> imports, Map<String, String> typeMappings, Map<String, String> propTypeMappings,
        List<String> dependencies, String declarationKind, List<String> includedProps) {
    public TypeScriptJavaTranslationOptions {
        Objects.requireNonNull(packageName, "packageName");
        Objects.requireNonNull(typeName, "typeName");
        imports = List.copyOf(imports);
        typeMappings = Map.copyOf(typeMappings);
        propTypeMappings = Map.copyOf(propTypeMappings);
        dependencies = List.copyOf(dependencies);
        declarationKind = declarationKind == null ? "class" : declarationKind;
        includedProps = List.copyOf(includedProps);
    }

    public TypeScriptJavaTranslationOptions(String packageName, String typeName, String extendsType,
            List<String> imports, Map<String, String> typeMappings) {
        this(packageName, typeName, extendsType, imports, typeMappings, Map.of(), List.of(), "class", List.of());
    }

    public TypeScriptJavaTranslationOptions(String packageName, String typeName, String extendsType,
            List<String> imports, Map<String, String> typeMappings, List<String> dependencies) {
        this(packageName, typeName, extendsType, imports, typeMappings, Map.of(), dependencies, "class", List.of());
    }

    public TypeScriptJavaTranslationOptions(String packageName, String typeName) {
        this(packageName, typeName, null, List.of(), Map.of(), Map.of(), List.of(), "class", List.of());
    }
}
