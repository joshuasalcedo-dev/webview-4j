package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;
import java.util.Objects;

/** Java compilation unit model rendered by the reusable Java source template. */
public record JavaClassModel(String headerComment, String packageName, List<String> imports, JavaTypeModel type) {
    public JavaClassModel {
        Objects.requireNonNull(packageName);
        Objects.requireNonNull(type);
        imports = List.copyOf(imports);
    }
}
