package io.joshuasalcedo.swaswa.component.design;

import io.joshuasalcedo.swaswa.component.design.DesignStyle;
import io.joshuasalcedo.swaswa.component.design.DesignTokenProvider;
import io.joshuasalcedo.swaswa.component.design.DesignTokens;
import java.util.Map;

/** The shadcn feature maps its three visual presets onto core's shared root-token contract. */
public final class SwaDesignTokens implements DesignTokenProvider {
    private static final Map<String, String> WEB_LIGHT = tokens(
            "#ffffff", "#171717", "#171717", "#ffffff", "#f5f5f5", "#737373", "#e5e5e5", "#a3a3a3", "10px");
    private static final Map<String, String> WEB_DARK = tokens(
            "#171717", "#fafafa", "#e5e5e5", "#262626", "#262626", "#a3a3a3", "#ffffff1a", "#737373", "10px");
    private static final Map<String, String> MS_LIGHT = tokens(
            "#f5f5f5", "#242424", "#0078d4", "#ffffff", "#fafafa", "#616161", "#d1d1d1", "#0078d4", "6px");
    private static final Map<String, String> MS_DARK = tokens(
            "#202020", "#ffffff", "#60cdff", "#2b2b2b", "#333333", "#adadad", "#ffffff24", "#60cdff", "6px");
    private static final Map<String, String> MAC_LIGHT = tokens(
            "#f5f5f7", "#1d1d1f", "#0a84ff", "#ffffff", "#ebebed", "#6e6e73", "#d2d2d7", "#0a84ff", "12px");
    private static final Map<String, String> MAC_DARK = tokens(
            "#1c1c1e", "#f5f5f7", "#409cff", "#2c2c2e", "#3a3a3c", "#aeaeb2", "#ffffff24", "#409cff", "12px");

    @Override
    public boolean supports(DesignStyle style) {
        return style == DesignStyle.MICROSOFT || style == DesignStyle.MAC_IOS || style == DesignStyle.WEB_SHADCN;
    }

    @Override
    public DesignTokens tokens(DesignStyle style) {
        return switch (style) {
            case MICROSOFT -> new DesignTokens(MS_LIGHT, MS_DARK);
            case MAC_IOS -> new DesignTokens(MAC_LIGHT, MAC_DARK);
            case WEB_SHADCN -> new DesignTokens(WEB_LIGHT, WEB_DARK);
            case NATIVE -> throw new IllegalArgumentException("resolve Native before requesting preset tokens");
        };
    }

    private static Map<String, String> tokens(String background, String foreground, String primary,
                                               String card, String muted, String mutedForeground,
                                               String border, String ring, String radius) {
        return Map.ofEntries(
                Map.entry("--background", background), Map.entry("--foreground", foreground),
                Map.entry("--primary", primary), Map.entry("--primary-foreground", "#ffffff"),
                Map.entry("--card", card), Map.entry("--card-foreground", foreground),
                Map.entry("--popover", card), Map.entry("--popover-foreground", foreground),
                Map.entry("--secondary", muted), Map.entry("--secondary-foreground", foreground),
                Map.entry("--muted", muted), Map.entry("--muted-foreground", mutedForeground),
                Map.entry("--accent", muted), Map.entry("--accent-foreground", foreground),
                Map.entry("--border", border), Map.entry("--input", border),
                Map.entry("--ring", ring), Map.entry("--radius", radius),
                Map.entry("--sidebar", card), Map.entry("--sidebar-foreground", foreground),
                Map.entry("--sidebar-border", border), Map.entry("--sidebar-accent", muted),
                Map.entry("--sidebar-accent-foreground", foreground));
    }
}


