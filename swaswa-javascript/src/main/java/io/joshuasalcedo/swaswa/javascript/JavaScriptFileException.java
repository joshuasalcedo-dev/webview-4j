package io.joshuasalcedo.swaswa.javascript;
import java.nio.file.Path;
public class JavaScriptFileException extends IllegalArgumentException {
    private final Path path;
    public JavaScriptFileException(Path path, String message) { super(path + ": " + message); this.path = path; }
    public JavaScriptFileException(Path path, String message, Throwable cause) { super(path + ": " + message, cause); this.path = path; }
    public Path path() { return path; }
}
