package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;
import java.util.Objects;

/** One generated type and the fully qualified prerequisites that must be rendered before it. */
public record JavaSourceUnit(JavaClassModel source, List<String> dependencies) {
    public JavaSourceUnit {
        Objects.requireNonNull(source, "source");
        dependencies = List.copyOf(dependencies);
    }

    public String qualifiedName() { return source.packageName() + "." + source.type().name(); }
}
