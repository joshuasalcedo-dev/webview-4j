package io.joshuasalcedo.swaswa.component.chat;

import io.joshuasalcedo.swaswa.css.foundation.CssFile;
import io.joshuasalcedo.swaswa.css.foundation.CssRuntime;
import io.joshuasalcedo.swaswa.ffi.View;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** Java stylesheet handle for the existing composer-toolbar.css React feature asset. */
public final class ComposerToolBarCssFile {
    private ComposerToolBarCssFile() {}

    /** The exact feature stylesheet packaged from the component's source tree. */
    public static CssFile base() {
        return CssFile.resource(ComposerToolBarCssFile.class, "/io/joshuasalcedo/swaswa/component/chat/styles/composer-toolbar.css");
    }

    /** Install or update the toolbar stylesheet in a live view through the foundation CSS adapter. */
    public static CompletableFuture<Void> install(View view) { return CssRuntime.install(view, base()); }

    /** A caller-owned customization composed after the base rules; generated component wrappers need not be edited. */
    public static CssFile withCustomization(CssFile customization) {
        Objects.requireNonNull(customization, "customization");
        return CssFile.compose("composer-toolbar.custom.css", base(), customization);
    }

    /** Typed common sizing overrides, appended after the base stylesheet. */
    public record Style(int buttonWidthPx, int buttonHeightPx, int gapPx) {
        public Style {
            if (buttonWidthPx < 1 || buttonHeightPx < 1 || gapPx < 0) throw new IllegalArgumentException("composer toolbar dimensions must be positive (gap may be zero)");
        }
        public CssFile cssFile() {
            return withCustomization(CssFile.of("composer-toolbar-overrides.css",
                    ".nt-ctool { width: " + buttonWidthPx + "px; height: " + buttonHeightPx + "px; gap: " + gapPx + "px; }"));
        }
    }
}
