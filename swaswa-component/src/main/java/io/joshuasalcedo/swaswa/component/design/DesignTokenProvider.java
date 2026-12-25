package io.joshuasalcedo.swaswa.component.design;

/** Service provider implemented by a feature or component library to supply its design presets. */
public interface DesignTokenProvider {
    /** Whether this provider supplies the concrete, already-resolved style. */
    boolean supports(DesignStyle resolvedStyle);

    /** Returns the token values for a concrete preset. */
    DesignTokens tokens(DesignStyle resolvedStyle);
}

