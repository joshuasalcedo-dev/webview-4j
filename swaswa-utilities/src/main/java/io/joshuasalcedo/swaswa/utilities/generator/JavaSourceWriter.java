package io.joshuasalcedo.swaswa.utilities.generator;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import java.util.regex.Pattern;

/** Shared, deterministic output helper for Java source generators. */
public final class JavaSourceWriter {
    private static final Pattern PACKAGE = Pattern.compile("[a-zA-Z_$][\\w$]*(\\.[a-zA-Z_$][\\w$]*)*");
    private static final Pattern TYPE = Pattern.compile("[A-Z_$][\\w$]*");

    private JavaSourceWriter() {}

    /** Writes a generated compilation unit only when its content changed; returns true if it wrote the file. */
    public static boolean write(Path sourceRoot, String packageName, String typeName, String source) throws IOException {
        Objects.requireNonNull(sourceRoot, "sourceRoot");
        Objects.requireNonNull(source, "source");
        if (packageName == null || !PACKAGE.matcher(packageName).matches()) throw new IllegalArgumentException("invalid Java package: " + packageName);
        if (typeName == null || !TYPE.matcher(typeName).matches()) throw new IllegalArgumentException("invalid Java type name: " + typeName);
        Path output = sourceRoot.resolve(packageName.replace('.', '/')).resolve(typeName + ".java");
        if (Files.isRegularFile(output) && Files.readString(output).equals(source)) return false;
        Files.createDirectories(output.getParent());
        Path temporary = Files.createTempFile(output.getParent(), typeName + "___", ".java.tmp");
        try {
            Files.writeString(temporary, source, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, output, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temporary, output, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
        return true;
    }
}
