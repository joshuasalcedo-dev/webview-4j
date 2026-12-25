package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** Deterministic, language-neutral result returned by the TypeScript Compiler API sidecar. */
public record TypeScriptAnalysisModel(int schemaVersion, String typescriptVersion, String tsconfig,
        List<TypeScriptComponentModel> components, List<TypeScriptDiagnosticModel> diagnostics) {
    public TypeScriptAnalysisModel {
        components = List.copyOf(components);
        diagnostics = List.copyOf(diagnostics);
    }
}
