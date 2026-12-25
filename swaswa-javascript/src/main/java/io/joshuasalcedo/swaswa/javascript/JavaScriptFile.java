package io.joshuasalcedo.swaswa.javascript;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** A typed reference to a JavaScript-family source asset. TypeScript extensions are references only; no transpilation is implied. */
public record JavaScriptFile(Path path, String source) {
    private static final Set<String> EXTENSIONS = Set.of(".js", ".mjs", ".cjs", ".ts", ".mts", ".cts");

    public JavaScriptFile { Objects.requireNonNull(path); Objects.requireNonNull(source); }

    public static JavaScriptFile from(Path path) {
        Objects.requireNonNull(path, "path");
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        if (dot < 0 || !EXTENSIONS.contains(name.substring(dot))) throw new UnsupportedJavaScriptFileException(path);
        if (!Files.isRegularFile(path)) throw new JavaScriptFileException(path, "file does not exist or is not a regular file");
        if (!Files.isReadable(path)) throw new JavaScriptFileException(path, "file is not readable");
        try { return new JavaScriptFile(path.toAbsolutePath().normalize(), Files.readString(path, StandardCharsets.UTF_8)); }
        catch (IOException e) { throw new JavaScriptFileException(path, "could not read source", e); }
    }

    public static JavaScriptFile from(java.io.File file) { return from(Objects.requireNonNull(file, "file").toPath()); }
    public static JavaScriptFile inline(String name, String source) {
        Objects.requireNonNull(name); Objects.requireNonNull(source);
        if (!name.toLowerCase(Locale.ROOT).endsWith(".js")) throw new IllegalArgumentException("inline executable scripts must use .js: " + name);
        return new JavaScriptFile(Path.of("inline", name), source);
    }
    public static JavaScriptFile resource(Class<?> owner, String resource) {
        Objects.requireNonNull(owner); Objects.requireNonNull(resource);
        String lower = resource.toLowerCase(Locale.ROOT);
        if (!(lower.endsWith(".js") || lower.endsWith(".mjs") || lower.endsWith(".cjs")))
            throw new UnsupportedJavaScriptFileException(Path.of(resource));
        try (var in = owner.getResourceAsStream(resource)) {
            if (in == null) throw new JavaScriptFileException(Path.of(resource), "classpath resource not found");
            return new JavaScriptFile(Path.of("classpath", resource), new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) { throw new JavaScriptFileException(Path.of(resource), "could not read classpath resource", e); }
    }
    public boolean browserExecutable() { return !path.getFileName().toString().matches("(?i).*\\.(ts|mts|cts)$"); }
    public String fileName() { return path.getFileName().toString(); }
}
