package io.joshuasalcedo.swaswa.javascript;
import java.nio.file.Path;
public final class UnsupportedJavaScriptFileException extends JavaScriptFileException {
    public UnsupportedJavaScriptFileException(Path path) { super(path, "unsupported JavaScript source extension"); }
}
