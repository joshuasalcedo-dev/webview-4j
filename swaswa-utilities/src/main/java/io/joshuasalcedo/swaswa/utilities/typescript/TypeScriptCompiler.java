package io.joshuasalcedo.swaswa.utilities.typescript;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/** Runs the configured TypeScript compiler without coupling utilities to a JavaScript or Swaswa module. */
public final class TypeScriptCompiler {
    private static final Duration DEFAULT_TIMEOUT = Duration.ofMinutes(2);
    private final String executable;
    private final Duration timeout;

    public TypeScriptCompiler(String executable, Duration timeout) {
        this.executable = Objects.requireNonNull(executable, "executable");
        this.timeout = Objects.requireNonNull(timeout, "timeout");
        if (executable.isBlank()) throw new IllegalArgumentException("TypeScript compiler executable is blank");
        if (timeout.isNegative() || timeout.isZero()) throw new IllegalArgumentException("timeout must be positive");
    }

    /** Uses {@code swaswa.typescript.compiler}, then {@code SWASWA_TSC}, then {@code tsc}. */
    public static TypeScriptCompiler configured() {
        String executable = System.getProperty("swaswa.typescript.compiler");
        if (executable == null || executable.isBlank()) executable = System.getenv("SWASWA_TSC");
        if (executable == null || executable.isBlank()) executable = "tsc";
        return new TypeScriptCompiler(executable, DEFAULT_TIMEOUT);
    }

    /** Compile all TypeScript sources below a directory to browser JavaScript under {@code outputDirectory}. */
    public List<Path> compile(Path sourceDirectory, Path outputDirectory) {
        Objects.requireNonNull(sourceDirectory); Objects.requireNonNull(outputDirectory);
        if (!Files.isDirectory(sourceDirectory)) return List.of();
        try (var walk = Files.walk(sourceDirectory)) {
            List<Path> sources = walk.filter(Files::isRegularFile)
                    .filter(p -> p.toString().matches("(?i).*\\.(ts|mts|cts)$"))
                    .sorted(Comparator.comparing(p -> sourceDirectory.relativize(p).toString()))
                    .toList();
            if (sources.isEmpty()) return List.of();
            Files.createDirectories(outputDirectory);
            List<String> command = new ArrayList<>();
            if (executable.toLowerCase(java.util.Locale.ROOT).endsWith(".cmd") || executable.toLowerCase(java.util.Locale.ROOT).endsWith(".bat")) {
                command.add(System.getenv().getOrDefault("ComSpec", "cmd.exe"));
                command.add("/c");
            }
            command.addAll(List.of(executable, "--target", "ES2022", "--module", "ES2022",
                    "--moduleResolution", "bundler", "--skipLibCheck", "--pretty", "false", "--outDir", outputDirectory.toAbsolutePath().toString()));
            sources.forEach(p -> command.add(p.toAbsolutePath().toString()));
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            byte[] log;
            try {
                if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                    process.destroyForcibly();
                    throw new IllegalStateException("TypeScript compiler timed out after " + timeout + ": " + executable);
                }
                log = process.getInputStream().readAllBytes();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("interrupted while running TypeScript compiler", e);
            }
            String output = new String(log, java.nio.charset.StandardCharsets.UTF_8);
            if (process.exitValue() != 0) throw new IllegalStateException("TypeScript compilation failed (" + executable + "):\n" + output);
            List<Path> emitted = new ArrayList<>();
            for (Path source : sources) {
                String file = source.getFileName().toString().replaceFirst("(?i)\\.(ts|mts|cts)$", ".js");
                Path js = outputDirectory.resolve(sourceDirectory.relativize(source)).resolveSibling(file);
                if (!Files.isRegularFile(js)) throw new IllegalStateException("TypeScript compiler did not emit expected JavaScript: " + js + (output.isBlank() ? "" : "\n" + output));
                emitted.add(js);
            }
            return List.copyOf(emitted);
        } catch (IOException e) {
            throw new IllegalStateException("could not run TypeScript compiler '" + executable + "' (install TypeScript or configure swaswa.typescript.compiler / SWASWA_TSC)", e);
        }
    }

    /** Maven/CLI entry point: source directory, output directory. */
    public static void main(String[] args) {
        if (args.length != 2) throw new IllegalArgumentException("usage: TypeScriptCompiler <source-directory> <output-directory>");
        List<Path> emitted = configured().compile(Path.of(args[0]), Path.of(args[1]));
        System.out.println("TypeScript emitted " + emitted.size() + " browser JavaScript file(s)");
    }
}
