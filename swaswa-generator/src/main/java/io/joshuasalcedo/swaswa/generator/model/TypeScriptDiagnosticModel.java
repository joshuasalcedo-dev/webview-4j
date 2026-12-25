package io.joshuasalcedo.swaswa.generator.model;

/** A TypeScript compiler diagnostic relevant to the analyzed project. */
public record TypeScriptDiagnosticModel(int code, String category, String message, String sourceFile, Integer line) {}
