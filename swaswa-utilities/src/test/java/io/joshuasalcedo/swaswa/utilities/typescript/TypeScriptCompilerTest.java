package io.joshuasalcedo.swaswa.utilities.typescript;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptCompilerTest {
    @TempDir Path temp;

    @Test void emptySourceDirectoryDoesNotNeedAnInstalledCompiler() throws Exception {
        Path sources = Files.createDirectory(temp.resolve("empty"));
        assertTrue(new TypeScriptCompiler("missing-tsc", Duration.ofSeconds(1))
                .compile(sources, temp.resolve("out")).isEmpty());
    }

    @Test void reportsMissingCompilerWhenTypescriptInputsExist() throws Exception {
        Path sources = Files.createDirectory(temp.resolve("sources"));
        Files.writeString(sources.resolve("app.ts"), "const answer: number = 42;");
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> new TypeScriptCompiler(temp.resolve("no-tsc.exe").toString(), Duration.ofSeconds(1))
                        .compile(sources, temp.resolve("out")));
        assertTrue(failure.getMessage().contains("could not run TypeScript compiler"));
        assertTrue(failure.getMessage().contains("install TypeScript"));
    }
}
