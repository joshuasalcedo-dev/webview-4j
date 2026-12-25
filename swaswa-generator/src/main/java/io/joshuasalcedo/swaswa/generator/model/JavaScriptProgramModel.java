package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

public record JavaScriptProgramModel(List<JavaScriptStatementModel> statements) {
    public JavaScriptProgramModel { statements = List.copyOf(statements); }
}
