package io.joshuasalcedo.swaswa.component.design;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import io.joshuasalcedo.swaswa.css.foundation.CssToken;

/** Root CSS variables supplied by a design preset, with independent light and dark palettes. */
public record DesignTokens(Map<String, String> light, Map<String, String> dark) {
    public DesignTokens {
        light = validated(light);
        dark = validated(dark);
        if (light.isEmpty() || dark.isEmpty()) throw new IllegalArgumentException("each color palette must contain tokens");
    }

    /** Resolves a palette; System uses CSS light-dark() so the platform preference remains live. */
    public Map<String, String> forMode(ColorMode mode) {
        Objects.requireNonNull(mode, "mode");
        if (mode == ColorMode.LIGHT) return light;
        if (mode == ColorMode.DARK) return dark;
        Map<String, String> system = new LinkedHashMap<>();
        light.forEach((name, value) -> {
            String darkValue = dark.get(name);
            system.put(name, darkValue == null ? value : "light-dark(" + value + ", " + darkValue + ")");
        });
        return Collections.unmodifiableMap(system);
    }

    private static Map<String, String> validated(Map<String, String> source) {
        Objects.requireNonNull(source, "tokens");
        Map<String, String> result = new LinkedHashMap<>();
        source.forEach((name, value) -> {
            Objects.requireNonNull(value, "token value");
            CssToken token = new CssToken(name, value.strip());
            result.put(token.name(), token.value());
        });
        return Collections.unmodifiableMap(result);
    }
}

