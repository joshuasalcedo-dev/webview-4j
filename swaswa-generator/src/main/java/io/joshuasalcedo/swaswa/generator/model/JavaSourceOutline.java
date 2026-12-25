package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** Structural subset read from Java source. Bodies, comments, annotations, and formatting are not round-tripped. */
public record JavaSourceOutline(String packageName, List<String> imports, String typeName, boolean publicType,
                                List<String> fields, List<String> constructors, List<String> methods,
                                List<String> nestedTypes) {
    public JavaSourceOutline {
        imports = List.copyOf(imports);
        fields = List.copyOf(fields);
        constructors = List.copyOf(constructors);
        methods = List.copyOf(methods);
        nestedTypes = List.copyOf(nestedTypes);
    }
}
