package io.joshuasalcedo.swaswa.tailwind;

import io.joshuasalcedo.swaswa.css.foundation.CssFile;
import java.util.Arrays;
import java.util.Objects;

/** Adapts typed Tailwind utilities to the shared CSS asset and composition contract. */
public final class TailwindCssFile implements CssFile {
    private final String name;
    private final String source;

    private TailwindCssFile(String name, String source) { this.name = name; this.source = source; }

    public static TailwindCssFile of(Utility... utilities) {
        Objects.requireNonNull(utilities, "utilities");
        String rules = Arrays.stream(utilities).map(Objects::requireNonNull).map(Utility::css).distinct()
                .collect(java.util.stream.Collectors.joining("\n"));
        String base = Tailwind.base().toCss();
        return new TailwindCssFile("tailwind-utilities.css", base + "\n" + rules);
    }

    @Override public String name() { return name; }
    @Override public String source() { return source; }
}
