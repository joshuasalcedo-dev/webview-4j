package io.joshuasalcedo.swaswa.html.foundation;

import io.joshuasalcedo.swaswa.ffi.View;
import io.joshuasalcedo.swaswa.javascript.JavaScriptFile;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/** HTML-to-WebView adapter using the existing public {@link View#loadHtml(String)} operation. */
public final class HtmlRuntime {
    private HtmlRuntime() {}

    @FunctionalInterface public interface Loader { CompletableFuture<Void> load(String document); }

    public static CompletableFuture<Void> load(View view, HtmlFile html) {
        Objects.requireNonNull(view); Objects.requireNonNull(html);
        return load(view::loadHtml, html);
    }

    /** Adapter seam for testing static rendering/loading without starting a native WebView. */
    public static CompletableFuture<Void> load(Loader loader, HtmlFile html) {
        Objects.requireNonNull(loader); Objects.requireNonNull(html);
        return loader.load(render(html));
    }

    /** A self-contained document: discovered styles, then scripts, are embedded before {@code </head>}. */
    public static String render(HtmlFile html) {
        Objects.requireNonNull(html, "html");
        StringBuilder assets = new StringBuilder();
        html.stylesheets().forEach(css -> assets.append("<style data-swaswa-css=\"")
                .append(escapeAttribute(css.name())).append("\">\n")
                .append(css.source().replaceAll("(?i)</style", "<\\\\/style"))
                .append("\n</style>\n"));
        for (JavaScriptFile js : html.scripts()) {
            if (!js.browserExecutable()) throw new IllegalArgumentException("TypeScript must be compiled before HTML rendering: " + js.fileName());
            assets.append("<script data-swaswa-script=\"").append(escapeAttribute(js.fileName())).append("\">\n")
                    .append(js.source().replaceAll("(?i)</script", "<\\\\/script"))
                    .append("\n</script>\n");
        }
        String source = html.markup();
        int headEnd = source.toLowerCase(java.util.Locale.ROOT).indexOf("</head>");
        if (headEnd >= 0) return source.substring(0, headEnd) + assets + source.substring(headEnd);
        return assets + source;
    }

    private static String escapeAttribute(String value) { return value.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;"); }
}
