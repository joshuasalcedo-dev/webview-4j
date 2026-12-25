package io.joshuasalcedo.swaswa.javascript;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;

/** Generates a small Java resource handle and copies the source beside it; generated output is stable and repeatable. */
public final class JavaScriptGenerator {
    private JavaScriptGenerator() {}

    /** Maven entry point: source directory, generated Java source directory, output resource directory. */
    public static void main(String[] args) throws IOException {
        if (args.length < 3) throw new IllegalArgumentException("usage: JavaScriptGenerator <src/main/resources/scripts> <generated-sources> <classes> [transpiled-scripts]");
        Path java = Path.of(args[1]), resources = Path.of(args[2]);
        List<Path> inputs = new java.util.ArrayList<>();
        inputs.add(Path.of(args[0]));
        if (args.length > 3) inputs.add(Path.of(args[3]));
        for (Path input : inputs) {
            if (!Files.isDirectory(input)) continue;
            try (var files = Files.walk(input)) {
                for (Path file : files.filter(Files::isRegularFile).filter(p -> p.toString().endsWith(".js")).sorted().toList())
                    generate(file, java, resources, "io.joshuasalcedo.swaswa.javascript");
            }
        }
    }

    /**
     * Generate a Java resource handle for a browser-executable JS asset. TypeScript is rejected until the module has
     * a configured transpilation pipeline.
     * @return generated Java source path
     */
    public static Path generate(Path input, Path javaSources, Path resources, String packageName) {
        Objects.requireNonNull(input); Objects.requireNonNull(javaSources); Objects.requireNonNull(resources);
        if (!JavaScriptFile.from(input).browserExecutable()) throw new IllegalArgumentException("TypeScript must be transpiled before Java generation: " + input);
        String base = input.getFileName().toString().replaceFirst("(?i)\\.(mjs|cjs|js)$", "");
        String type = typeName(base) + "Script";
        if (!type.matches("[A-Za-z_$][A-Za-z0-9_$]*")) throw new IllegalArgumentException("asset name cannot form a Java type: " + base);
        String resourceName = "scripts/" + input.getFileName();
        Path resource = resources.resolve(packageName.replace('.', '/')).resolve(resourceName);
        Path java = javaSources.resolve(packageName.replace('.', '/')).resolve(type + ".java");
        try {
            Files.createDirectories(resource.getParent()); Files.createDirectories(java.getParent());
            writeIfChanged(resource, Files.readAllBytes(input));
            String source = "package " + packageName + ";\n\n"
                    + "/** Generated script resource handle. Override behavior by composing {@link #withSource(String)}. */\n"
                    + "public final class " + type + " {\n"
                    + "  private " + type + "() {}\n"
                    + "  public static String resourceName() { return \"/" + packageName.replace('.', '/') + "/" + resourceName + "\"; }\n"
                    + "  public static io.joshuasalcedo.swaswa.javascript.JavaScriptFile asset() { return io.joshuasalcedo.swaswa.javascript.JavaScriptFile.resource(" + type + ".class, resourceName()); }\n"
                    + "  public static io.joshuasalcedo.swaswa.javascript.JavaScriptFile withSource(String source) { return io.joshuasalcedo.swaswa.javascript.JavaScriptFile.inline(\"custom.js\", source); }\n"
                    + "}\n";
            writeIfChanged(java, source.getBytes(StandardCharsets.UTF_8));
            return java;
        } catch (IOException e) { throw new IllegalStateException("could not generate Java script handle for " + input, e); }
    }

    private static void writeIfChanged(Path path, byte[] bytes) throws IOException {
        if (!Files.exists(path) || !java.util.Arrays.equals(Files.readAllBytes(path), bytes)) Files.write(path, bytes);
    }

    private static String typeName(String base) {
        StringBuilder type = new StringBuilder();
        for (String part : base.split("[^A-Za-z0-9_$]+")) {
            if (part.isEmpty()) continue;
            type.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return type.toString();
    }
}
