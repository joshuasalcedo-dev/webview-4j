package io.joshuasalcedo.swaswa.html;

import java.util.Objects;
import java.util.regex.Pattern;

/** A validated {@code <meta name>} key, including application-defined names. */
public record MetaName(String value) {
    private static final Pattern VALID = Pattern.compile("[A-Za-z][A-Za-z0-9._:-]*");

    public static final MetaName AUTHOR = new MetaName("author");
    public static final MetaName DESCRIPTION = new MetaName("description");
    public static final MetaName THEME_COLOR = new MetaName("theme-color");

    public MetaName {
        Objects.requireNonNull(value, "value");
        if (!VALID.matcher(value).matches()) throw new IllegalArgumentException("not a metadata name: " + value);
    }

    public static MetaName of(String value) { return new MetaName(value); }
}
