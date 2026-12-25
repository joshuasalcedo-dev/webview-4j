package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** A deterministic plan for producing related Java source files. */
public record JavaSourcePlan(List<JavaSourceUnit> units, List<String> externalDependencies) {
    public JavaSourcePlan(List<JavaSourceUnit> units) { this(units, List.of()); }

    public JavaSourcePlan {
        units = List.copyOf(units);
        externalDependencies = externalDependencies == null ? List.of() : List.copyOf(externalDependencies);
    }
}
