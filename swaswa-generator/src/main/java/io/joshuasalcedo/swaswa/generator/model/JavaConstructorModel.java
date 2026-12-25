package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

public record JavaConstructorModel(String modifiers, String name, List<JavaParameterModel> parameters, List<String> body) {
    public JavaConstructorModel { parameters = List.copyOf(parameters); body = List.copyOf(body); }
}
