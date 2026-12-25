package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

public record JavaEnumConstantModel(String name, List<String> arguments) {
    public JavaEnumConstantModel { arguments = List.copyOf(arguments); }
}
