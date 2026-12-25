package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** Import information associated with a component's source file. */
public record TypeScriptImportModel(String moduleSpecifier, String defaultImport, String namespaceImport,
        List<String> namedImports) {
    public TypeScriptImportModel { namedImports = List.copyOf(namedImports); }
}
