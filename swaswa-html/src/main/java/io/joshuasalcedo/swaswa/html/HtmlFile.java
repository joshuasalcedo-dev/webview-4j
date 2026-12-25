package io.joshuasalcedo.swaswa.html.foundation;

import io.joshuasalcedo.swaswa.css.foundation.CssFile;
import io.joshuasalcedo.swaswa.javascript.JavaScriptFile;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

/** Source-preserving HTML file with linked local CSS and JavaScript assets discovered as typed file objects. */
public record HtmlFile(Path path, String source, List<CssFile> stylesheets, List<JavaScriptFile> scripts) {
    public HtmlFile { Objects.requireNonNull(path); Objects.requireNonNull(source); stylesheets = List.copyOf(stylesheets); scripts = List.copyOf(scripts); }

    public static HtmlFile from(Path file) {
        Objects.requireNonNull(file, "file");
        if (!file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".html") && !file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".htm"))
            throw new HtmlFileException(file, "expected .html or .htm extension");
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) throw new HtmlFileException(file, "file is missing, not regular, or unreadable");
        try {
            Path absolute = file.toAbsolutePath().normalize();
            String source = Files.readString(absolute, StandardCharsets.UTF_8);
            Document document = Jsoup.parse(source, absolute.toUri().toString());
            List<Path> css = document.select("link[rel~=(?i)stylesheet][href]").eachAttr("href").stream().map(ref -> resolve(absolute, ref)).distinct().toList();
            List<Path> js = document.select("script[src]").eachAttr("src").stream().map(ref -> resolve(absolute, ref)).distinct().toList();
            List<CssFile> stylesheets = new ArrayList<>(css.stream().map(CssFile::from).toList());
            document.select("style").forEach(style -> stylesheets.add(CssFile.of("inline-style-" + stylesheets.size() + ".css", style.data())));
            List<JavaScriptFile> scripts = new ArrayList<>(js.stream().map(JavaScriptFile::from).toList());
            document.select("script:not([src])").forEach(script -> scripts.add(JavaScriptFile.inline("inline-script-" + scripts.size() + ".js", script.data())));
            return new HtmlFile(absolute, source, stylesheets, scripts);
        } catch (IOException e) { throw new HtmlFileException(file, "could not parse/read HTML", e); }
    }

    /** Load an HTML classpath resource and resolve sibling assets through the same class loader. */
    public static HtmlFile resource(Class<?> owner, String resource) {
        Objects.requireNonNull(owner, "owner"); Objects.requireNonNull(resource, "resource");
        String name = resource.startsWith("/") ? resource.substring(1) : resource;
        if (!name.toLowerCase(Locale.ROOT).endsWith(".html") && !name.toLowerCase(Locale.ROOT).endsWith(".htm"))
            throw new HtmlFileException(Path.of(name), "expected .html or .htm classpath resource");
        try (var stream = owner.getClassLoader().getResourceAsStream(name)) {
            if (stream == null) throw new HtmlFileException(Path.of(name), "HTML classpath resource not found");
            String source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            Path virtual = Path.of("classpath", name);
            Document document = Jsoup.parse(source);
            List<CssFile> css = new ArrayList<>();
            for (String ref : document.select("link[rel~=(?i)stylesheet][href]").eachAttr("href").stream().distinct().toList()) {
                String resolved = resourceSibling(name, ref);
                try (var asset = owner.getClassLoader().getResourceAsStream(resolved)) {
                    if (asset == null) throw new HtmlFileException(virtual, "CSS classpath asset not found: " + ref);
                    css.add(CssFile.of(Path.of(resolved).getFileName().toString(), new String(asset.readAllBytes(), StandardCharsets.UTF_8)));
                }
            }
            document.select("style").forEach(style -> css.add(CssFile.of("inline-style-" + css.size() + ".css", style.data())));
            List<JavaScriptFile> js = new ArrayList<>();
            for (String ref : document.select("script[src]").eachAttr("src").stream().distinct().toList()) {
                String resolved = resourceSibling(name, ref);
                try (var asset = owner.getClassLoader().getResourceAsStream(resolved)) {
                    if (asset == null) throw new HtmlFileException(virtual, "JavaScript classpath asset not found: " + ref);
                    js.add(JavaScriptFile.inline(Path.of(resolved).getFileName().toString(), new String(asset.readAllBytes(), StandardCharsets.UTF_8)));
                }
            }
            document.select("script:not([src])").forEach(script -> js.add(JavaScriptFile.inline("inline-script-" + js.size() + ".js", script.data())));
            return new HtmlFile(virtual, source, css, js);
        } catch (IOException e) { throw new HtmlFileException(Path.of(name), "could not read classpath HTML resource", e); }
    }

    private static String resourceSibling(String htmlResource, String reference) {
        java.net.URI uri;
        try { uri = java.net.URI.create(reference); } catch (IllegalArgumentException e) { throw new HtmlFileException(Path.of(htmlResource), "invalid asset reference: " + reference, e); }
        if (uri.isAbsolute() || uri.getQuery() != null || uri.getFragment() != null || uri.getPath() == null)
            throw new HtmlFileException(Path.of(htmlResource), "only relative classpath asset paths are supported: " + reference);
        Path parent = Path.of(htmlResource).getParent();
        Path resolved = (parent == null ? Path.of(uri.getPath()) : parent.resolve(uri.getPath())).normalize();
        if (resolved.startsWith("..")) throw new HtmlFileException(Path.of(htmlResource), "asset escapes classpath root: " + reference);
        return resolved.toString().replace('\\', '/');
    }

    private static Path resolve(Path html, String ref) {
        java.net.URI uri;
        try { uri = java.net.URI.create(ref); } catch (IllegalArgumentException e) { throw new HtmlFileException(html, "invalid asset reference: " + ref, e); }
        if (uri.isAbsolute() || uri.getQuery() != null || uri.getFragment() != null) throw new HtmlFileException(html, "only local relative asset paths are supported: " + ref);
        return html.getParent().resolve(uri.getPath()).normalize();
    }

    /** The exact UTF-8 source read from disk, retaining custom tags and attributes. */
    public String markup() { return source; }
}
