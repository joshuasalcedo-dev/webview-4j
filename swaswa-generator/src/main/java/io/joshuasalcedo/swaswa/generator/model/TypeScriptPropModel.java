package io.joshuasalcedo.swaswa.generator.model;

/** A resolved TypeScript component prop. */
public record TypeScriptPropModel(String name, String type, boolean optional, String defaultValue) {}
