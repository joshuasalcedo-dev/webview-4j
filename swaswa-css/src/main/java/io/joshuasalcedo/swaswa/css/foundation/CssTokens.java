package io.joshuasalcedo.swaswa.css.foundation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Ordered reusable design tokens, emitted as a root rule and usable by any CSS preset. */
public final class CssTokens {
    private final Map<String, String> values;

    private CssTokens(Map<String, String> values) { this.values = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(values)); }

    public static CssTokens empty() { return new CssTokens(Map.of()); }

    public CssTokens with(CssToken token) {
        Objects.requireNonNull(token, "token");
        Map<String, String> updated = new LinkedHashMap<>(values);
        updated.put(token.name(), token.value());
        return new CssTokens(updated);
    }

    public CssTokens with(String name, String value) { return with(new CssToken(name, value)); }

    public Map<String, String> values() { return values; }

    public String css() {
        if (values.isEmpty()) return "";
        StringBuilder css = new StringBuilder(":root, :host {\n");
        values.forEach((name, value) -> css.append("  ").append(name).append(": ").append(value).append(";\n"));
        return css.append("}\n").toString();
    }
}
