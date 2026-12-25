package io.joshuasalcedo.swaswa.generator;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.joshuasalcedo.swaswa.generator.model.TypeScriptAnalysisModel;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Runs the optional TypeScript Compiler API sidecar and returns its typed analysis model. */
public final class TypeScriptAnalyzer {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Duration TIMEOUT = Duration.ofMinutes(2);

    private final Path sidecarDirectory;
    private final String nodeExecutable;

    public TypeScriptAnalyzer(Path sidecarDirectory) {
        this(sidecarDirectory, System.getProperty("swaswa.generator.node", "node"));
    }

    public TypeScriptAnalyzer(Path sidecarDirectory, String nodeExecutable) {
        this.sidecarDirectory = sidecarDirectory.toAbsolutePath().normalize();
        this.nodeExecutable = nodeExecutable;
    }

    /** Analyzes all supported source files included by the TypeScript project configuration. */
    public TypeScriptAnalysisModel analyze(Path tsconfig) throws IOException, InterruptedException {
        return analyze(tsconfig, List.of());
    }

    /** Analyzes the specified TypeScript project, optionally restricting emitted component records to source files. */
    public TypeScriptAnalysisModel analyze(Path tsconfig, List<Path> sourceFiles) throws IOException, InterruptedException {
        Path script = sidecarDirectory.resolve("analyze.ts");
        if (!script.toFile().isFile()) throw new IOException("TypeScript analyzer sidecar not found: " + script);
        var request = Map.of(
                "tsconfig", tsconfig.toAbsolutePath().normalize().toString(),
                "sourceFiles", sourceFiles.stream().map(path -> path.toAbsolutePath().normalize().toString()).toList());
        var process = new ProcessBuilder(nodeExecutable, "--experimental-strip-types", script.toString())
                .directory(sidecarDirectory.toFile()).start();
        var stdout = CompletableFuture.supplyAsync(() -> read(process.getInputStream()));
        var stderr = CompletableFuture.supplyAsync(() -> read(process.getErrorStream()));
        try (var input = process.getOutputStream()) {
            JSON.writeValue(input, request);
        }
        if (!process.waitFor(TIMEOUT.toMillis(), TimeUnit.MILLISECONDS)) {
            process.destroyForcibly();
            throw new IOException("TypeScript analyzer sidecar exceeded " + TIMEOUT);
        }
        String output = stdout.join();
        String error = stderr.join();
        if (process.exitValue() != 0) {
            throw new IOException("TypeScript analyzer sidecar exited with " + process.exitValue() + ": " + error.strip());
        }
        try {
            return JSON.readValue(output, TypeScriptAnalysisModel.class);
        } catch (RuntimeException exception) {
            throw new IOException("TypeScript analyzer returned invalid JSON: " + error.strip(), exception);
        }
    }

    private static String read(java.io.InputStream input) {
        try (input) {
            return new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }
}
