package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

public record CssStylesheetModel(List<CssRuleModel> rules) {
    public CssStylesheetModel { rules = List.copyOf(rules); }
}
