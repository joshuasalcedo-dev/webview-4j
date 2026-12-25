package io.joshuasalcedo.swaswa.generator.model;

import java.util.List;

/** JSX tag and statically recoverable class values used beneath an exported component. */
public record TypeScriptJsxElementModel(String tagName, List<String> classValues) {
    public TypeScriptJsxElementModel { classValues = List.copyOf(classValues); }
}
