package io.joshuasalcedo.swaswa.css.foundation;

/** A minimal global stylesheet entry point. Tailwind directives are consumed by the configured Tailwind build. */
public final class GlobalCssFile implements CssFile {
    private final String tokens;

    public GlobalCssFile() { this(""); }

    public GlobalCssFile(String designTokens) { this.tokens = designTokens == null ? "" : designTokens; }

    public GlobalCssFile(CssTokens designTokens) { this.tokens = java.util.Objects.requireNonNull(designTokens, "designTokens").css(); }

    @Override public String name() { return "global.css"; }

    @Override public String source() {
        return "@import 'tailwindcss';\n@theme {\n  --radius: 0.5rem;\n}\n" + tokens;
    }
}
