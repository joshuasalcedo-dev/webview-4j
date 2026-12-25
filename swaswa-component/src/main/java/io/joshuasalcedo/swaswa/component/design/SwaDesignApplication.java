package io.joshuasalcedo.swaswa.component.design;

import io.joshuasalcedo.swaswa.app.SwaApplication;
import io.joshuasalcedo.swaswa.ffi.Theme;
import io.joshuasalcedo.swaswa.html.PageScript;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Optional theme-aware application base. The core {@link SwaApplication} remains design-system independent; extend
 * this class when the app uses the Swa component presets and wants root tokens plus live style/mode changes.
 */
public abstract class SwaDesignApplication extends SwaApplication {
    private static final PageScript COLOR_MODE_SCRIPT = new PageScript("swaswa.component.color-mode", """
            (() => {
              const root = document.body;
              const media = window.matchMedia('(prefers-color-scheme: dark)');
              const sync = () => {
                const mode = root.getAttribute('data-color-mode') || 'system';
                root.classList.toggle('dark', mode === 'dark' || (mode === 'system' && media.matches));
              };
              new MutationObserver(sync).observe(root, { attributes: true, attributeFilter: ['data-color-mode'] });
              media.addEventListener('change', sync);
              sync();
            })();
            """);

    private DesignSpec designSpec = DesignSpec.DEFAULT;
    private Set<String> appliedTokens = Set.of();

    @Override
    protected final void beforeBuild() {
        applyDesignSpec();
    }

    @Override
    protected final List<PageScript> kindScripts() {
        return List.of(COLOR_MODE_SCRIPT);
    }

    public final synchronized DesignSpec getDesignSpec() {
        return designSpec;
    }

    /** Sets both choices, preserving the requested Native style even after resolving it for the current platform. */
    public final synchronized SwaDesignApplication setDesignSpec(DesignSpec spec) {
        designSpec = Objects.requireNonNull(spec, "spec");
        setTheme(theme(spec.colorMode()));
        applyDesignSpec();
        return this;
    }

    /** Changes style and preserves the selected color mode. */
    public final SwaDesignApplication setDesignStyle(DesignStyle style) {
        return setDesignSpec(getDesignSpec().withStyle(style));
    }

    /** Changes color mode and preserves the requested style. */
    public final SwaDesignApplication setColorMode(ColorMode mode) {
        return setDesignSpec(getDesignSpec().withColorMode(mode));
    }

    private synchronized void applyDesignSpec() {
        setAttribute("data-design-style", cssName(designSpec.style()));
        setAttribute("data-resolved-design-style", cssName(designSpec.resolvedStyle()));
        setAttribute("data-color-mode", designSpec.colorMode().name().toLowerCase(java.util.Locale.ROOT));
        Map<String, String> tokens = designSpec.cssTokens().values();
        for (String token : appliedTokens) if (!tokens.containsKey(token)) getStyle().set(token, null);
        tokens.forEach((name, value) -> getStyle().set(name, value));
        appliedTokens = Set.copyOf(tokens.keySet());
    }

    private static String cssName(DesignStyle style) {
        return style.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-');
    }

    private static Theme theme(ColorMode mode) {
        return switch (mode) {
            case SYSTEM -> Theme.SYSTEM;
            case LIGHT -> Theme.LIGHT;
            case DARK -> Theme.DARK;
        };
    }
}
