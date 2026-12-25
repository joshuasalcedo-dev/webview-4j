package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** Exported TS/TSX component declaration and the source-level structure relevant to code generation. */
public record TypeScriptComponentModel(String sourceFile, String exportName, List<TypeScriptPropModel> props,
        List<TypeScriptImportModel> imports, List<TypeScriptJsxElementModel> jsxElements, List<String> classValues) {
    public TypeScriptComponentModel {
        props = List.copyOf(props);
        imports = List.copyOf(imports);
        jsxElements = List.copyOf(jsxElements);
        classValues = List.copyOf(classValues);
    }
}
