package io.joshuasalcedo.swaswa.html;

import io.joshuasalcedo.swaswa.css.CssClass;
import io.joshuasalcedo.swaswa.css.StyleSheet;
import io.joshuasalcedo.swaswa.ffi.Theme;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Typed static page model and the HTML serialization boundary. */
public final class HtmlDocument {
    private final HtmlElement<?> body;
    private String title;
    private String lang = "en";
    private Theme theme = Theme.SYSTEM;
    private final List<MetaTag> metadata = new ArrayList<>();
    private final List<StyleSheet> styleSheets = new ArrayList<>();

    public HtmlDocument(HtmlElement<?> body) { this.body = Objects.requireNonNull(body, "body"); }
    public HtmlDocument title(String value) { title = Objects.requireNonNull(value, "title"); return this; }
    public HtmlDocument lang(String value) { lang = Objects.requireNonNull(value, "lang"); return this; }
    public HtmlDocument theme(Theme value) { theme = Objects.requireNonNull(value, "theme"); return this; }
    public HtmlDocument metadata(MetaTag value) { metadata.add(Objects.requireNonNull(value, "value")); return this; }
    public HtmlDocument styleSheet(StyleSheet value) { styleSheets.add(Objects.requireNonNull(value, "value")); return this; }

    /** Renders typed page data; markup serialization and escaping stay at this boundary. */
    public String render() {
        StringBuilder out = new StringBuilder("<!doctype html>\n<html lang=\"").append(escape(lang))
                .append("\" style=\"color-scheme: ").append(scheme(theme)).append("\">\n<head>");
        write(new MetaTag(new MetaName("charset"), "utf-8"), out);
        write(new MetaTag(new MetaName("viewport"), "width=device-width, initial-scale=1"), out);
        out.append("<title>").append(escape(title == null ? "" : title)).append("</title>");
        for (MetaTag tag : metadata) write(tag, out);

        Set<StyleSheet> written = Collections.newSetFromMap(new IdentityHashMap<>());
        for (StyleSheet sheet : styleSheets) write(sheet, written, out);
        Map<String, CssClass> used = new LinkedHashMap<>();
        collect(body, used);
        List<CssClass> ordered = new ArrayList<>(used.values());
        ordered.sort(java.util.Comparator.comparingLong(CssClass::order));
        StringBuilder rules = new StringBuilder();
        for (CssClass cssClass : ordered) {
            String css = cssClass.css();
            if (css == null) continue;
            if (cssClass.base() != null) write(cssClass.base(), written, out);
            rules.append(css).append('\n');
        }
        if (!rules.isEmpty()) out.append("<style>").append(rules).append("</style>");
        return out.append("</head>\n").append(body.toHtml()).append("\n</html>\n").toString();
    }

    private static void write(StyleSheet sheet, Set<StyleSheet> written, StringBuilder out) {
        if (!written.add(sheet)) return;
        for (StyleSheet required : sheet.requires()) write(required, written, out);
        out.append("<style>").append(sheet.toCss()).append("</style>");
    }

    private static void write(MetaTag tag, StringBuilder out) {
        out.append("<meta name=\"").append(escape(tag.name().value())).append("\" content=\"")
                .append(escape(tag.content())).append("\">");
    }

    private static void collect(Node node, Map<String, CssClass> used) {
        if (!(node instanceof HtmlElement<?> element)) return;
        for (CssClass cssClass : element.getTypedCssClasses()) used.putIfAbsent(cssClass.className(), cssClass);
        for (Node child : element.getComponents()) collect(child, used);
    }

    private static String scheme(Theme theme) {
        return switch (theme) { case LIGHT -> "light"; case DARK -> "dark"; case SYSTEM -> "light dark"; };
    }

    private static String escape(String text) { return Node.escape(text); }
}
