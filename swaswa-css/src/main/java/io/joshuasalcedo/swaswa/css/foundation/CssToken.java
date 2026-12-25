package io.joshuasalcedo.swaswa.css.foundation;

import java.util.Objects;

/** A validated CSS custom property and its value. */
public record CssToken(String name, String value) {
    public CssToken {
        Objects.requireNonNull(name, "name"); Objects.requireNonNull(value, "value");
        if (!name.matches("--[A-Za-z_][A-Za-z0-9_-]*")) throw new IllegalArgumentException("invalid CSS token name: " + name);
        if (value.isBlank() || value.indexOf(';') >= 0 || value.indexOf('{') >= 0 || value.indexOf('}') >= 0)
            throw new IllegalArgumentException("invalid CSS token value for " + name);
    }
}
