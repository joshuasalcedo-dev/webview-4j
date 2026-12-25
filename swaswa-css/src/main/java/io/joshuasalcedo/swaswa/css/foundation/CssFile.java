package io.joshuasalcedo.swaswa.css.foundation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** A composable stylesheet source. Framework-owned values can be exposed as tokens; custom CSS remains supported. */
public interface CssFile {
    /** The stylesheet's stable name, suitable for diagnostics and generated resources. */
    String name();

    /** CSS source for this stylesheet. */
    String source();

    static CssFile of(String name, String source) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(source, "source");
        return new Inline(name, source);
    }

    /** Validate and read a CSS file from disk. */
    static CssFile from(Path path) {
        Objects.requireNonNull(path, "path");
        if (!path.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".css"))
            throw new UnsupportedCssFileException(path, "expected a .css extension");
        if (!Files.isRegularFile(path)) throw new CssFileException(path, "file does not exist or is not a regular file");
        if (!Files.isReadable(path)) throw new CssFileException(path, "file is not readable");
        try { return new Inline(path.getFileName().toString(), Files.readString(path, StandardCharsets.UTF_8)); }
        catch (IOException e) { throw new CssFileException(path, "could not read CSS", e); }
    }

    static CssFile from(java.io.File file) { return from(Objects.requireNonNull(file, "file").toPath()); }

    /** Read a UTF-8 CSS classpath resource relative to an owner class. */
    static CssFile resource(Class<?> owner, String resource) {
        Objects.requireNonNull(owner, "owner"); Objects.requireNonNull(resource, "resource");
        if (!resource.toLowerCase(java.util.Locale.ROOT).endsWith(".css")) throw new IllegalArgumentException("expected a .css resource: " + resource);
        try (var in = owner.getResourceAsStream(resource)) {
            if (in == null) throw new IllegalArgumentException("CSS classpath resource not found: " + resource);
            return of(resource, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) { throw new IllegalArgumentException("could not read CSS classpath resource: " + resource, e); }
    }

    /** Compose CSS sources in order; tokens and rules are preserved as source, so custom CSS can round-trip. */
    static CssFile compose(String name, CssFile... files) {
        List<CssFile> parts = List.of(files);
        return of(name, parts.stream().map(CssFile::source).collect(java.util.stream.Collectors.joining("\n")));
    }

    record Inline(String name, String source) implements CssFile {
        public Inline { Objects.requireNonNull(name); Objects.requireNonNull(source); }
    }
}
