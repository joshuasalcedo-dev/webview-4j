package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

public record JavaMethodModel(String modifiers, String returnType, String name, List<JavaParameterModel> parameters, List<String> annotations, List<String> body) {
    public JavaMethodModel { parameters = List.copyOf(parameters); annotations = List.copyOf(annotations); body = List.copyOf(body); }
}
