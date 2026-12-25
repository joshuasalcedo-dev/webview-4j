package io.joshuasalcedo.swaswa.css.foundation;

import java.nio.file.Path;

/** A CSS path has an unsupported extension. */
public final class UnsupportedCssFileException extends CssFileException {
    public UnsupportedCssFileException(Path path, String message) { super(path, message); }
}
