package io.joshuasalcedo.swaswa.component.design;

import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import io.joshuasalcedo.swaswa.css.foundation.CssTokens;

/** Immutable application-wide visual configuration. Requested style and color mode can be changed independently. */
public record DesignSpec(DesignStyle style, ColorMode colorMode) {
    public static final DesignSpec DEFAULT = new DesignSpec(DesignStyle.NATIVE, ColorMode.SYSTEM);

    public DesignSpec {
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(colorMode, "colorMode");
    }

    public DesignSpec withStyle(DesignStyle style) {
        return new DesignSpec(style, colorMode);
    }

    public DesignSpec withColorMode(ColorMode colorMode) {
        return new DesignSpec(style, colorMode);
    }

    /** Resolves Native to Microsoft on Windows, Mac/iOS on macOS, and Web (shadcn) elsewhere. */
    public DesignStyle resolvedStyle() {
        return resolve(style, System.getProperty("os.name", ""));
    }

    /** Resolves the requested style against an OS name; public to make platform policy easy to inspect. */
    public static DesignStyle resolve(DesignStyle requested, String osName) {
        Objects.requireNonNull(requested, "requested");
        Objects.requireNonNull(osName, "osName");
        if (requested != DesignStyle.NATIVE) return requested;
        String os = osName.toLowerCase(java.util.Locale.ROOT);
        if (os.contains("mac") || os.contains("ios") || os.contains("darwin")) return DesignStyle.MAC_IOS;
        if (os.startsWith("windows") || os.contains("win32")) return DesignStyle.MICROSOFT;
        return DesignStyle.WEB_SHADCN;
    }

    /** Resolved root tokens. A built-in fallback lets core work without any optional design feature. */
    public Map<String, String> tokens() {
        DesignStyle resolved = resolvedStyle();
        for (DesignTokenProvider provider : ServiceLoader.load(DesignTokenProvider.class)) {
            if (provider.supports(resolved)) return provider.tokens(resolved).forMode(colorMode);
        }
        return fallback(resolved).forMode(colorMode);
    }

    /** The active preset and mode expressed using the shared CSS foundation token contract. */
    public CssTokens cssTokens() {
        CssTokens values = CssTokens.empty();
        for (Map.Entry<String, String> token : tokens().entrySet()) values = values.with(token.getKey(), token.getValue());
        return values;
    }

    private static DesignTokens fallback(DesignStyle style) {
        String radius = style == DesignStyle.MAC_IOS ? "12px" : style == DesignStyle.MICROSOFT ? "6px" : "10px";
        String accent = style == DesignStyle.MICROSOFT ? "#0078d4" : style == DesignStyle.MAC_IOS ? "#0a84ff" : "#171717";
        return new DesignTokens(
                Map.of("--background", "#ffffff", "--foreground", "#171717", "--primary", accent, "--radius", radius),
                Map.of("--background", "#171717", "--foreground", "#fafafa", "--primary", "#60a5fa", "--radius", radius));
    }
}

