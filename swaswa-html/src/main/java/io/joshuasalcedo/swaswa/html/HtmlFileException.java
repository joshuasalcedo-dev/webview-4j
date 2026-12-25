package io.joshuasalcedo.swaswa.html.foundation;
import java.nio.file.Path;
public final class HtmlFileException extends IllegalArgumentException {
    public HtmlFileException(Path path, String message) { super(path + ": " + message); }
    public HtmlFileException(Path path, String message, Throwable cause) { super(path + ": " + message, cause); }
}
