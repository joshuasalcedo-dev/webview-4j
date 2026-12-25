package io.joshuasalcedo.swaswa.css.foundation;

import java.nio.file.Path;

/** A CSS file could not be read or does not exist. */
public class CssFileException extends IllegalArgumentException {
    private final Path path;
    public CssFileException(Path path, String message) { super(path + ": " + message); this.path = path; }
    public CssFileException(Path path, String message, Throwable cause) { super(path + ": " + message, cause); this.path = path; }
    public Path path() { return path; }
}
