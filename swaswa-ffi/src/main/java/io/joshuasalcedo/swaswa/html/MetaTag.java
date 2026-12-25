package io.joshuasalcedo.swaswa.html;

import java.util.Objects;

/** Typed page metadata; values are escaped by the HTML renderer. */
public record MetaTag(MetaName name, String content) {
    public MetaTag {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(content, "content");
    }
}
