package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

public record CssRuleModel(String selector, List<CssDeclarationModel> declarations) {
    public CssRuleModel { declarations = List.copyOf(declarations); }
}
