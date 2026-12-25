package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** Supported statement forms: const, let, expression, return, and function declarations. */
public record JavaScriptStatementModel(String kind, String name, String expression, List<String> parameters,
                                       List<JavaScriptStatementModel> body) {
    public JavaScriptStatementModel { parameters = List.copyOf(parameters); body = List.copyOf(body); }
}
